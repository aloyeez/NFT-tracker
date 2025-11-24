package com.example.nfttracker.controller;

import com.example.nfttracker.dto.PagedResponseDTO;
import com.example.nfttracker.dto.SyncStatusDTO;
import com.example.nfttracker.dto.TransferDTO;
import com.example.nfttracker.dto.TransferFilterDTO;
import com.example.nfttracker.entity.NFTTransfer;
import com.example.nfttracker.entity.SyncStatus;
import com.example.nfttracker.repository.NFTTransferRepository;
import com.example.nfttracker.service.BlockchainSyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigInteger;
import java.util.List;

@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
@Slf4j
public class NFTTransferController {

    private final NFTTransferRepository nftTransferRepository;
    private final BlockchainSyncService blockchainSyncService;

    @GetMapping
    public ResponseEntity<PagedResponseDTO<TransferDTO>> getTransfers(
            @RequestParam(required = false) String tokenId,
            @RequestParam(required = false) String address,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "blockTimestamp") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDirection
    ) {
        TransferFilterDTO filter = TransferFilterDTO.builder()
                .tokenId(tokenId)
                .address(address)
                .page(page)
                .size(size)
                .sortBy(sortBy)
                .sortDirection(sortDirection)
                .build();

        Sort sort = Sort.by(
                filter.getSortOrder().equalsIgnoreCase("asc") ? Sort.Direction.ASC : Sort.Direction.DESC,
                filter.getSortField()
        );

        Pageable pageable = PageRequest.of(filter.getPageNumber(), filter.getPageSize(), sort);

        Page<NFTTransfer> transfers;

        if (tokenId != null && address != null) {
            // Filter by both token ID and address
            BigInteger tokenIdBigInt = new BigInteger(tokenId);
            transfers = nftTransferRepository.findByFilters(tokenIdBigInt, address, null, null, pageable);
        } else if (tokenId != null) {
            // Filter by token ID only
            BigInteger tokenIdBigInt = new BigInteger(tokenId);
            transfers = nftTransferRepository.findByTokenId(tokenIdBigInt, pageable);
        } else if (address != null) {
            // Filter by address only
            transfers = nftTransferRepository.findByAddress(address, pageable);
        } else {
            // No filters, return all
            transfers = nftTransferRepository.findAll(pageable);
        }

        Page<TransferDTO> dtoPage = transfers.map(TransferDTO::fromEntity);
        return ResponseEntity.ok(PagedResponseDTO.fromPage(dtoPage));
    }

    @GetMapping("/{transactionHash}")
    public ResponseEntity<TransferDTO> getTransferByHash(@PathVariable String transactionHash) {
        return nftTransferRepository.findByTransactionHash(transactionHash)
                .map(TransferDTO::fromEntity)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/token/{tokenId}")
    public ResponseEntity<List<TransferDTO>> getTransfersByTokenId(@PathVariable String tokenId) {
        BigInteger tokenIdBigInt = new BigInteger(tokenId);
        List<TransferDTO> transfers = nftTransferRepository
                .findByTokenIdOrderByBlockTimestampDesc(tokenIdBigInt)
                .stream()
                .map(TransferDTO::fromEntity)
                .toList();
        return ResponseEntity.ok(transfers);
    }

    @GetMapping("/address/{address}")
    public ResponseEntity<List<TransferDTO>> getTransfersByAddress(@PathVariable String address) {
        List<TransferDTO> transfers = nftTransferRepository
                .findByAddress(address)
                .stream()
                .map(TransferDTO::fromEntity)
                .toList();
        return ResponseEntity.ok(transfers);
    }

    @GetMapping("/sync/status")
    public ResponseEntity<SyncStatusDTO> getSyncStatus() {
        SyncStatus syncStatus = blockchainSyncService.getCurrentSyncStatus();
        if (syncStatus == null) {
            return ResponseEntity.notFound().build();
        }

        SyncStatusDTO dto = SyncStatusDTO.fromEntity(
                syncStatus,
                blockchainSyncService.isHistoricalSyncComplete()
        );
        return ResponseEntity.ok(dto);
    }
}
