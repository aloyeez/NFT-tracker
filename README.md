# NFT Activity Tracker

A Spring Boot backend service that tracks NFT transfer events from the Ethereum blockchain and provides a REST API to query transfer history.

## Features

- **Blockchain Integration**: Connects to Ethereum mainnet via Web3j and Alchemy RPC
- **Historical & Real-time Sync**: Pulls all historical Transfer events from contract deployment and continuously monitors new transfers
- **PostgreSQL Storage**: Stores all transfer events in a PostgreSQL database with optimized indexes
- **RESTful API**: Provides endpoints with advanced filtering, pagination, and sorting
- **Database Migrations**: Uses Flyway for version-controlled schema management

## NFT Contract Details

- **Contract**: Lil Pudgys (ERC-721)
- **Address**: `0x524cAB2ec69124574082676e6F654a18df49A048`
- **Deployment Block**: 13172222
- **Network**: Ethereum Mainnet

## Prerequisites

- Java 21
- PostgreSQL 14+
- Maven 3.6+

## Setup

### 1. Database Setup

Create a PostgreSQL database:

```bash
createdb nft_tracker
```

Or via SQL:

```sql
CREATE DATABASE nft_tracker;
```

### 2. Configuration

Update `src/main/resources/application.properties` if needed:

```properties
# Update database credentials if different
spring.datasource.username=postgres
spring.datasource.password=postgres
```

The RPC URL and contract address are already configured.

### 3. Build & Run

```bash
# Build the project
./mvnw clean install

# Run the application
./mvnw spring-boot:run
```

The application will:
1. Create database tables via Flyway migration
2. Start historical sync from block 13172222
3. Begin real-time monitoring after historical sync completes
4. Expose REST API on port 8080

## API Endpoints

### Get All Transfers (with pagination and filters)

```bash
GET /api/transfers?page=0&size=20&sortBy=blockTimestamp&sortDirection=desc
```

**Query Parameters**:
- `tokenId` (optional): Filter by specific token ID
- `address` (optional): Filter by sender or receiver address
- `page` (optional, default: 0): Page number
- `size` (optional, default: 20, max: 100): Items per page
- `sortBy` (optional, default: blockTimestamp): Field to sort by
- `sortDirection` (optional, default: desc): Sort direction (asc/desc)

**Example**:
```bash
curl "http://localhost:8080/api/transfers?tokenId=1234&page=0&size=10"
```

**Response**:
```json
{
  "content": [
    {
      "id": 1,
      "tokenId": "1234",
      "fromAddress": "0x0000000000000000000000000000000000000000",
      "toAddress": "0x742d35Cc6634C0532925a3b844Bc9e7595f0bEb",
      "transactionHash": "0xabc...",
      "blockNumber": "13172345",
      "blockTimestamp": "2021-09-10T12:34:56",
      "logIndex": 0
    }
  ],
  "pageNumber": 0,
  "pageSize": 10,
  "totalElements": 100,
  "totalPages": 10,
  "last": false,
  "first": true
}
```

### Get Transfer by Transaction Hash

```bash
GET /api/transfers/{transactionHash}
```

**Example**:
```bash
curl "http://localhost:8080/api/transfers/0xabc123..."
```

### Get Transfers by Token ID

```bash
GET /api/transfers/token/{tokenId}
```

**Example**:
```bash
curl "http://localhost:8080/api/transfers/token/1234"
```

Returns all transfers for a specific token, ordered by timestamp (descending).

### Get Transfers by Address

```bash
GET /api/transfers/address/{address}
```

**Example**:
```bash
curl "http://localhost:8080/api/transfers/address/0x742d35Cc6634C0532925a3b844Bc9e7595f0bEb"
```

Returns all transfers where the address is either sender or receiver.

### Get Sync Status

```bash
GET /api/transfers/sync/status
```

**Example**:
```bash
curl "http://localhost:8080/api/transfers/sync/status"
```

**Response**:
```json
{
  "lastSyncedBlock": "18500000",
  "lastSyncTimestamp": "2024-01-15T10:30:00",
  "syncType": "REALTIME",
  "historicalSyncComplete": true
}
```

## Database Schema

### nft_transfers

| Column | Type | Description |
|--------|------|-------------|
| id | BIGSERIAL | Primary key |
| token_id | BIGINT | NFT token ID |
| from_address | VARCHAR(42) | Sender address |
| to_address | VARCHAR(42) | Receiver address |
| transaction_hash | VARCHAR(66) | Transaction hash (unique) |
| block_number | BIGINT | Block number |
| block_timestamp | TIMESTAMP | Block timestamp |
| log_index | INTEGER | Event log index |
| created_at | TIMESTAMP | Record creation time |

**Indexes**: token_id, from_address, to_address, block_number, block_timestamp

### sync_status

| Column | Type | Description |
|--------|------|-------------|
| id | SERIAL | Primary key |
| last_synced_block | BIGINT | Last processed block |
| last_sync_timestamp | TIMESTAMP | Last sync time |
| sync_type | VARCHAR(20) | HISTORICAL or REALTIME |

## Architecture

```
┌─────────────────┐
│  Spring Boot    │
│   Application   │
└────────┬────────┘
         │
    ┌────┴─────┬──────────┬──────────┐
    │          │          │          │
┌───▼───┐  ┌──▼──┐   ┌───▼────┐ ┌──▼──────┐
│Web3j  │  │ JPA │   │ REST   │ │ Flyway  │
│Config │  │Repos│   │  API   │ │Migration│
└───┬───┘  └──┬──┘   └───┬────┘ └─────────┘
    │         │          │
┌───▼─────────▼──────────▼─────┐
│  BlockchainSyncService       │
│  - Historical sync           │
│  - Real-time monitoring      │
└──────────┬───────────────────┘
           │
      ┌────▼─────┐
      │PostgreSQL│
      └──────────┘
```

## Logging

Logs are written to console. Key events:
- Service startup and shutdown
- Sync progress (blocks processed)
- Transfer events discovered
- Errors and warnings

## Performance Considerations

- **Batch Processing**: Historical sync processes 10,000 blocks at a time
- **Database Indexes**: Optimized for common query patterns
- **Polling Interval**: Real-time sync polls every 12 seconds (Ethereum block time)
- **Connection Pooling**: Spring Boot's default HikariCP configuration

## Troubleshooting

### Database Connection Errors

Ensure PostgreSQL is running and credentials are correct:
```bash
psql -U postgres -d nft_tracker
```

### RPC Rate Limiting

If you hit Alchemy rate limits, the sync will log errors. Consider:
- Upgrading Alchemy plan
- Reducing batch size in `BlockchainSyncService.java`

### Historical Sync Taking Too Long

Historical sync from block 13172222 to current will take time depending on:
- Number of Transfer events
- RPC response time
- Network speed

Monitor progress via logs or `/api/transfers/sync/status` endpoint.

## License

MIT
