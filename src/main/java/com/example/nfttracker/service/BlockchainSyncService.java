package com.example.nfttracker.service;

import com.example.nfttracker.entity.NFTTransfer;
import com.example.nfttracker.entity.SyncStatus;
import com.example.nfttracker.repository.NFTTransferRepository;
import com.example.nfttracker.repository.SyncStatusRepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.web3j.abi.EventEncoder;
import org.web3j.abi.TypeReference;
import org.web3j.abi.datatypes.Address;
import org.web3j.abi.datatypes.Event;
import org.web3j.abi.datatypes.generated.Uint256;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.core.DefaultBlockParameter;
import org.web3j.protocol.core.DefaultBlockParameterName;
import org.web3j.protocol.core.methods.request.EthFilter;
import org.web3j.protocol.core.methods.response.EthBlock;
import org.web3j.protocol.core.methods.response.Log;

import java.math.BigInteger;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
@Slf4j
@RequiredArgsConstructor
public class BlockchainSyncService {

    private final Web3j web3j;
    private final NFTTransferRepository nftTransferRepository;
    private final SyncStatusRepository syncStatusRepository;

    @Value("${web3j.contract.address}")
    private String contractAddress;

    @Value("${web3j.contract.deployment-block}")
    private Long deploymentBlock;

    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    private final AtomicBoolean historicalSyncComplete = new AtomicBoolean(false);

    // ERC-721 Transfer event: Transfer(address indexed from, address indexed to, uint256 indexed tokenId)
    private static final Event TRANSFER_EVENT = new Event("Transfer",
            Arrays.asList(
                    new TypeReference<Address>(true) {},
                    new TypeReference<Address>(true) {},
                    new TypeReference<Uint256>(true) {}
            ));

    private static final String TRANSFER_EVENT_HASH = EventEncoder.encode(TRANSFER_EVENT);
    private static final long BATCH_SIZE = 10000; // Process 10k blocks at a time
    private static final long POLL_INTERVAL_MS = 12000; // Poll every 12 seconds (Ethereum block time)

    @PostConstruct
    public void startSync() {
        log.info("Starting NFT Transfer Tracker for contract: {}", contractAddress);
        isRunning.set(true);
        executorService.submit(this::runSyncLoop);
    }

    @PreDestroy
    public void stopSync() {
        log.info("Stopping NFT Transfer Tracker...");
        isRunning.set(false);
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    private void runSyncLoop() {
        try {
            // First, perform historical sync
            performHistoricalSync();
            historicalSyncComplete.set(true);
            log.info("Historical sync completed. Starting real-time monitoring...");

            // Then, continuously monitor for new blocks
            while (isRunning.get()) {
                performRealtimeSync();
                Thread.sleep(POLL_INTERVAL_MS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Sync loop interrupted", e);
        } catch (Exception e) {
            log.error("Error in sync loop", e);
        }
    }

    private void performHistoricalSync() {
        try {
            SyncStatus syncStatus = syncStatusRepository.findBySyncType(SyncStatus.SyncType.HISTORICAL)
                    .orElseThrow(() -> new RuntimeException("Historical sync status not found"));

            BigInteger startBlock = syncStatus.getLastSyncedBlock().equals(BigInteger.ZERO)
                    ? BigInteger.valueOf(deploymentBlock)
                    : syncStatus.getLastSyncedBlock().add(BigInteger.ONE);

            BigInteger currentBlock = web3j.ethBlockNumber().send().getBlockNumber();

            log.info("Starting historical sync from block {} to {}", startBlock, currentBlock);

            BigInteger processedBlock = startBlock;
            while (processedBlock.compareTo(currentBlock) <= 0 && isRunning.get()) {
                BigInteger endBlock = processedBlock.add(BigInteger.valueOf(BATCH_SIZE)).min(currentBlock);

                log.info("Processing blocks {} to {} ({} total)", processedBlock, endBlock,
                         endBlock.subtract(processedBlock).add(BigInteger.ONE));

                processBlockRange(processedBlock, endBlock);
                updateSyncStatus(SyncStatus.SyncType.HISTORICAL, endBlock);

                processedBlock = endBlock.add(BigInteger.ONE);
            }

            log.info("Historical sync completed at block {}", currentBlock);
        } catch (Exception e) {
            log.error("Error during historical sync", e);
        }
    }

    private void performRealtimeSync() {
        try {
            SyncStatus syncStatus = syncStatusRepository.findBySyncType(SyncStatus.SyncType.REALTIME)
                    .orElseThrow(() -> new RuntimeException("Realtime sync status not found"));

            BigInteger lastSynced = syncStatus.getLastSyncedBlock();
            BigInteger currentBlock = web3j.ethBlockNumber().send().getBlockNumber();

            // Initialize realtime sync if this is the first time
            if (lastSynced.equals(BigInteger.ZERO)) {
                updateSyncStatus(SyncStatus.SyncType.REALTIME, currentBlock);
                return;
            }

            if (currentBlock.compareTo(lastSynced) > 0) {
                BigInteger startBlock = lastSynced.add(BigInteger.ONE);
                log.info("Realtime sync: processing blocks {} to {}", startBlock, currentBlock);

                processBlockRange(startBlock, currentBlock);
                updateSyncStatus(SyncStatus.SyncType.REALTIME, currentBlock);
            }
        } catch (Exception e) {
            log.error("Error during realtime sync", e);
        }
    }

    private void processBlockRange(BigInteger startBlock, BigInteger endBlock) {
        try {
            EthFilter filter = new EthFilter(
                    DefaultBlockParameter.valueOf(startBlock),
                    DefaultBlockParameter.valueOf(endBlock),
                    contractAddress
            );
            filter.addSingleTopic(TRANSFER_EVENT_HASH);

            List<Log> logs = web3j.ethGetLogs(filter).send().getLogs().stream()
                    .map(logResult -> (Log) logResult.get())
                    .toList();

            log.info("Found {} transfer events in blocks {} to {}", logs.size(), startBlock, endBlock);

            for (Log eventLog : logs) {
                processTransferEvent(eventLog);
            }
        } catch (Exception e) {
            log.error("Error processing block range {} to {}", startBlock, endBlock, e);
        }
    }

    @Transactional
    protected void processTransferEvent(Log eventLog) {
        try {
            String txHash = eventLog.getTransactionHash();
            int logIndex = eventLog.getLogIndex().intValue();

            // Skip if already processed
            if (nftTransferRepository.existsByTransactionHashAndLogIndex(txHash, logIndex)) {
                return;
            }

            // Extract event data
            List<String> topics = eventLog.getTopics();
            String from = "0x" + topics.get(1).substring(26); // Remove padding
            String to = "0x" + topics.get(2).substring(26);
            BigInteger tokenId = new BigInteger(topics.get(3).substring(2), 16);

            // Get block timestamp
            BigInteger blockNumber = eventLog.getBlockNumber();
            EthBlock.Block block = web3j.ethGetBlockByNumber(
                    DefaultBlockParameter.valueOf(blockNumber), false
            ).send().getBlock();

            LocalDateTime blockTimestamp = LocalDateTime.ofInstant(
                    Instant.ofEpochSecond(block.getTimestamp().longValue()),
                    ZoneId.systemDefault()
            );

            // Save transfer
            NFTTransfer transfer = NFTTransfer.builder()
                    .tokenId(tokenId)
                    .fromAddress(from)
                    .toAddress(to)
                    .transactionHash(txHash)
                    .blockNumber(blockNumber)
                    .blockTimestamp(blockTimestamp)
                    .logIndex(logIndex)
                    .build();

            nftTransferRepository.save(transfer);
            log.debug("Saved transfer: token {} from {} to {} (tx: {})",
                     tokenId, from, to, txHash);

        } catch (Exception e) {
            log.error("Error processing transfer event: {}", eventLog, e);
        }
    }

    @Transactional
    protected void updateSyncStatus(SyncStatus.SyncType syncType, BigInteger blockNumber) {
        SyncStatus syncStatus = syncStatusRepository.findBySyncType(syncType)
                .orElseThrow(() -> new RuntimeException("Sync status not found for type: " + syncType));

        syncStatus.setLastSyncedBlock(blockNumber);
        syncStatus.setLastSyncTimestamp(LocalDateTime.now());
        syncStatusRepository.save(syncStatus);
    }

    public boolean isHistoricalSyncComplete() {
        return historicalSyncComplete.get();
    }

    public SyncStatus getCurrentSyncStatus() {
        return syncStatusRepository.findBySyncType(SyncStatus.SyncType.REALTIME)
                .orElse(syncStatusRepository.findBySyncType(SyncStatus.SyncType.HISTORICAL)
                        .orElse(null));
    }
}
