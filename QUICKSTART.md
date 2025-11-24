# Quick Start Guide

## Prerequisites Check

Before starting, ensure you have:

1. **Java 21** installed
   ```bash
   java -version
   # Should show version 21.x.x
   ```

2. **PostgreSQL** running
   ```bash
   # Start PostgreSQL service (varies by OS)
   # Linux: sudo systemctl start postgresql
   # macOS: brew services start postgresql
   # Windows: Start from Services app
   ```

3. **Database created**
   ```bash
   # Create database
   psql -U postgres -c "CREATE DATABASE nft_tracker;"
   ```

## Running the Application

### Step 1: Update Database Credentials (if needed)

Edit `src/main/resources/application.properties`:
```properties
spring.datasource.username=YOUR_USERNAME
spring.datasource.password=YOUR_PASSWORD
```

### Step 2: Build the Project

```bash
./mvnw clean install
```

### Step 3: Run the Application

```bash
./mvnw spring-boot:run
```

The application will:
- Start on port 8080
- Run Flyway migrations to create database tables
- Begin syncing NFT transfer events from block 13172222
- Log progress to console

## Testing the API

Once the application is running, test the endpoints:

### 1. Check Sync Status
```bash
curl http://localhost:8080/api/transfers/sync/status
```

### 2. Get Recent Transfers
```bash
curl "http://localhost:8080/api/transfers?page=0&size=10"
```

### 3. Get Transfers for Specific Token
```bash
curl http://localhost:8080/api/transfers/token/1234
```

### 4. Get Transfers by Address
```bash
curl http://localhost:8080/api/transfers/address/0x742d35Cc6634C0532925a3b844Bc9e7595f0bEb
```

## What Happens on Startup?

1. **Database Schema Creation** (Flyway)
   - Creates `nft_transfers` table
   - Creates `sync_status` table
   - Creates indexes for performance

2. **Historical Sync Starts**
   - Fetches all Transfer events from block 13172222 to current
   - Processes in batches of 10,000 blocks
   - Stores each transfer in database
   - Logs progress every batch

3. **Real-time Monitoring Begins**
   - After historical sync completes
   - Polls for new blocks every 12 seconds
   - Automatically processes new transfers

## Monitoring Progress

Watch the console logs for:
- `Starting historical sync from block X to Y`
- `Processing blocks X to Y (N total)`
- `Found M transfer events in blocks X to Y`
- `Historical sync completed at block Y`
- `Starting real-time monitoring...`

## Troubleshooting

### Connection Refused
- Ensure PostgreSQL is running
- Verify database credentials in application.properties

### Slow Sync
- Historical sync may take time depending on contract activity
- Check sync status via API: `/api/transfers/sync/status`
- Monitor logs for progress

### Rate Limiting
- If you hit Alchemy rate limits, consider upgrading your plan
- Reduce batch size in `BlockchainSyncService.java` (line 57)

## Project Structure

```
src/main/java/com/example/nfttracker/
├── config/          - Web3j configuration
├── controller/      - REST API endpoints
├── dto/            - Data transfer objects
├── entity/         - JPA entities
├── exception/      - Exception handling
├── repository/     - Data access layer
└── service/        - Business logic (blockchain sync)
```

## Next Steps

- Monitor sync progress via logs or API
- Query transfer history using REST endpoints
- Customize batch size or polling interval if needed
- Add authentication/security if deploying to production

For detailed API documentation, see [README.md](README.md)
