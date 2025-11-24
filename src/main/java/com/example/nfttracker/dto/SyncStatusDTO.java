package com.example.nfttracker.dto;

import com.example.nfttracker.entity.SyncStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncStatusDTO {

    private String lastSyncedBlock;
    private LocalDateTime lastSyncTimestamp;
    private String syncType;
    private boolean historicalSyncComplete;

    public static SyncStatusDTO fromEntity(SyncStatus syncStatus, boolean isHistoricalComplete) {
        return SyncStatusDTO.builder()
                .lastSyncedBlock(syncStatus.getLastSyncedBlock().toString())
                .lastSyncTimestamp(syncStatus.getLastSyncTimestamp())
                .syncType(syncStatus.getSyncType().name())
                .historicalSyncComplete(isHistoricalComplete)
                .build();
    }
}
