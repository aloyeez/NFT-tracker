-- Create nft_transfers table to store all NFT transfer events
CREATE TABLE nft_transfers (
    id BIGSERIAL PRIMARY KEY,
    token_id BIGINT NOT NULL,
    from_address VARCHAR(42) NOT NULL,
    to_address VARCHAR(42) NOT NULL,
    transaction_hash VARCHAR(66) NOT NULL UNIQUE,
    block_number BIGINT NOT NULL,
    block_timestamp TIMESTAMP NOT NULL,
    log_index INTEGER NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT unique_transfer UNIQUE (transaction_hash, log_index)
);

-- Create indexes for frequently queried columns
CREATE INDEX idx_nft_transfers_token_id ON nft_transfers(token_id);
CREATE INDEX idx_nft_transfers_from_address ON nft_transfers(from_address);
CREATE INDEX idx_nft_transfers_to_address ON nft_transfers(to_address);
CREATE INDEX idx_nft_transfers_block_number ON nft_transfers(block_number);
CREATE INDEX idx_nft_transfers_block_timestamp ON nft_transfers(block_timestamp);

-- Create sync_status table to track blockchain synchronization progress
CREATE TABLE sync_status (
    id SERIAL PRIMARY KEY,
    last_synced_block BIGINT NOT NULL,
    last_sync_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    sync_type VARCHAR(20) NOT NULL CHECK (sync_type IN ('HISTORICAL', 'REALTIME')),
    CONSTRAINT unique_sync_type UNIQUE (sync_type)
);

-- Insert initial sync status records
INSERT INTO sync_status (last_synced_block, sync_type) VALUES (0, 'HISTORICAL');
INSERT INTO sync_status (last_synced_block, sync_type) VALUES (0, 'REALTIME');
