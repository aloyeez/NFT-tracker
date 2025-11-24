package com.example.nfttracker.dto;

import com.example.nfttracker.entity.NFTTransfer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigInteger;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferDTO {

    private Long id;
    private String tokenId;
    private String fromAddress;
    private String toAddress;
    private String transactionHash;
    private String blockNumber;
    private LocalDateTime blockTimestamp;
    private Integer logIndex;

    public static TransferDTO fromEntity(NFTTransfer transfer) {
        return TransferDTO.builder()
                .id(transfer.getId())
                .tokenId(transfer.getTokenId().toString())
                .fromAddress(transfer.getFromAddress())
                .toAddress(transfer.getToAddress())
                .transactionHash(transfer.getTransactionHash())
                .blockNumber(transfer.getBlockNumber().toString())
                .blockTimestamp(transfer.getBlockTimestamp())
                .logIndex(transfer.getLogIndex())
                .build();
    }
}
