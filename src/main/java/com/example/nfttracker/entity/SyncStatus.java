package com.example.nfttracker.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigInteger;
import java.time.LocalDateTime;

@Entity
@Table(name = "sync_status")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "last_synced_block", nullable = false)
    private BigInteger lastSyncedBlock;

    @Column(name = "last_sync_timestamp")
    private LocalDateTime lastSyncTimestamp;

    @Enumerated(EnumType.STRING)
    @Column(name = "sync_type", nullable = false, unique = true, length = 20)
    private SyncType syncType;

    public enum SyncType {
        HISTORICAL,
        REALTIME
    }

    @PreUpdate
    protected void onUpdate() {
        lastSyncTimestamp = LocalDateTime.now();
    }
}
