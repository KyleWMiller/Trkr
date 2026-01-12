# XRPL Transaction Scanner

A production-grade Spring Boot application that monitors, indexes, and analyzes XRP Ledger transactions. Built as a portfolio piece demonstrating enterprise Java patterns and blockchain integration.

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-green)
![License](https://img.shields.io/badge/License-MIT-blue)

## Features

- **Real-time XRPL Integration**: Connect to XRP Ledger mainnet/testnet via xrpl4j
- **Multi-Protocol APIs**: REST, gRPC, and WebSocket interfaces
- **Event-Driven Architecture**: Kafka-based message processing with multiple consumers
- **Enterprise Patterns**: Circuit breakers, rate limiting, caching, structured logging
- **Full Observability**: Prometheus metrics, Grafana dashboards, distributed tracing
- **Production-Ready**: Kubernetes deployment, CI/CD pipelines, security best practices

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                    Kubernetes Cluster                        │
│  ┌─────────────────────────────────────────────────────┐    │
│  │              Scanner Service (HPA)                   │    │
│  │  ┌───────────┐  ┌───────────┐  ┌─────────────────┐ │    │
│  │  │ REST API  │  │ gRPC API  │  │ WebSocket Server│ │    │
│  │  └─────┬─────┘  └─────┬─────┘  └────────┬────────┘ │    │
│  │        │              │                  │          │    │
│  │        └──────────────┼──────────────────┘          │    │
│  └───────────────────────┼─────────────────────────────┘    │
│                          ▼                                   │
│  ┌─────────────────────────────────────────────────────┐    │
│  │                 Kafka Cluster                        │    │
│  │  ┌──────────┐ ┌───────────┐ ┌──────────────────┐   │    │
│  │  │Analytics │ │  Alerts   │ │     Archive      │   │    │
│  │  │Consumer  │ │ Consumer  │ │    Consumer      │   │    │
│  │  └──────────┘ └───────────┘ └──────────────────┘   │    │
│  └─────────────────────────────────────────────────────┘    │
│                                                              │
│  ┌────────────────┐  ┌────────────────┐                     │
│  │   PostgreSQL   │  │     Redis      │                     │
│  └────────────────┘  └────────────────┘                     │
│                                                              │
│  ┌─────────────────────────────────────────────────────┐    │
│  │           Observability Stack                        │    │
│  │     Prometheus  │  Grafana  │  Jaeger               │    │
│  └─────────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────────┘
```

## Tech Stack

| Category | Technology |
|----------|------------|
| Framework | Spring Boot 3.3 |
| Database | PostgreSQL 16 |
| Cache | Redis 7 |
| Messaging | Apache Kafka |
| RPC | gRPC + Protobuf |
| Real-time | Spring WebSocket + STOMP |
| Resilience | Resilience4j |
| Metrics | Micrometer + Prometheus |
| Tracing | OpenTelemetry + Jaeger |
| Container | Docker |
| Orchestration | Kubernetes + Helm |
| CI/CD | GitHub Actions |

## Quick Start

### Prerequisites

- Java 21+
- Docker & Docker Compose
- Gradle 8.10+

### Local Development

1. **Clone the repository**
   ```bash
   git clone https://github.com/yourusername/jspring-scanner.git
   cd jspring-scanner
   ```

2. **Start infrastructure services**
   ```bash
   docker compose up -d
   ```

3. **Run the application**
   ```bash
   ./gradlew bootRun
   ```

4. **Access the APIs**
   - REST API: http://localhost:8080/api/v1/transactions
   - Swagger UI: http://localhost:8080/swagger-ui.html
   - gRPC: localhost:9090
   - WebSocket: ws://localhost:8080/ws

### Running Tests

```bash
# Unit tests
./gradlew test --tests "*Unit*"

# Integration tests
./gradlew test --tests "*Integration*"

# Full test suite with coverage
./gradlew test jacocoTestReport
```

### Docker Deployment

```bash
# Build and run with Docker
docker-compose up --build

# Or build the image manually
docker build -t xrpl-scanner .
docker run -p 8080:8080 -p 9090:9090 xrpl-scanner
```

## API Reference

### REST Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/v1/transactions` | List transactions (paginated) |
| GET | `/api/v1/transactions/{hash}` | Get transaction by hash |
| GET | `/api/v1/transactions/search` | Search with filters |
| GET | `/api/v1/accounts/{address}` | Get account info |
| GET | `/api/v1/accounts/{address}/balance` | Get account balance |
| GET | `/api/v1/ledgers/{index}` | Get ledger by index |
| GET | `/api/v1/ledgers/latest` | Get latest ledger |

### WebSocket Topics

| Topic | Description |
|-------|-------------|
| `/topic/transactions` | All new transactions |
| `/topic/account/{address}` | Transactions for specific account |
| `/topic/type/{type}` | Transactions of specific type |
| `/topic/alerts` | Alert notifications |

### gRPC Services

```protobuf
service TransactionService {
    rpc GetTransaction(GetTransactionRequest) returns (TransactionResponse);
    rpc ListTransactions(ListTransactionsRequest) returns (ListTransactionsResponse);
    rpc StreamTransactions(StreamTransactionsRequest) returns (stream TransactionResponse);
}

service AccountService {
    rpc GetAccount(GetAccountRequest) returns (AccountResponse);
    rpc GetBalance(GetBalanceRequest) returns (BalanceResponse);
}

service LedgerService {
    rpc GetLedger(GetLedgerRequest) returns (LedgerResponse);
    rpc GetLatestLedger(GetLatestLedgerRequest) returns (LedgerResponse);
}
```

## Configuration

Key configuration options in `application.yml`:

```yaml
xrpl:
  network:
    url: wss://s.altnet.rippletest.net:51233  # Testnet
    type: TESTNET

spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/scanner
  kafka:
    bootstrap-servers: localhost:9092
  data:
    redis:
      host: localhost
      port: 6379

resilience4j:
  circuitbreaker:
    instances:
      xrplConnection:
        failure-rate-threshold: 50
        wait-duration-in-open-state: 10s
```

## Monitoring

### Prometheus Metrics

Access metrics at `/actuator/prometheus`:

- `scanner_transactions_processed_total` - Total processed transactions
- `scanner_ledgers_processed_total` - Total processed ledgers
- `scanner_processing_time_seconds` - Processing latency
- `scanner_xrpl_connected` - XRPL connection status

### Grafana Dashboard

Import the dashboard from `observability/grafana/dashboards/scanner-dashboard.json`

### Health Checks

- Liveness: `/actuator/health/liveness`
- Readiness: `/actuator/health/readiness`

## Kubernetes Deployment

```bash
# Deploy with kubectl
kubectl apply -k k8s/overlays/dev/

# Or with Helm
helm install scanner k8s/helm/scanner-chart/

# Check status
kubectl get pods -l app=xrpl-scanner
```

## Project Structure

```
jspring-scanner/
├── src/main/java/com/portfolio/scanner/
│   ├── api/           # REST, gRPC, WebSocket controllers
│   ├── config/        # Spring configuration
│   ├── domain/        # Entities and repositories
│   ├── infrastructure/# XRPL client, security, resilience
│   ├── messaging/     # Kafka producers and consumers
│   ├── metrics/       # Custom metrics
│   └── service/       # Business logic
├── src/main/proto/    # gRPC definitions
├── src/main/resources/
│   ├── db/migration/  # Flyway migrations
│   └── application.yml
├── k8s/               # Kubernetes manifests
├── observability/     # Prometheus, Grafana configs
└── .github/workflows/ # CI/CD pipelines
```

## Design Decisions

### Why Event-Driven Architecture?
- Decouples transaction processing from consumers
- Enables multiple independent processing pipelines
- Supports exactly-once delivery semantics

### Why Both REST and gRPC?
- REST for browser clients and simple integrations
- gRPC for high-performance service-to-service communication
- Shared business logic, different transport layers

### Why Circuit Breaker for XRPL Connection?
- XRPL network can be temporarily unavailable
- Prevents cascade failures
- Allows graceful degradation

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## Acknowledgments

- [XRPL Foundation](https://xrpl.org/) for the xrpl4j library
- [Spring Team](https://spring.io/) for the excellent framework
- [Ripple](https://ripple.com/) for inspiration on blockchain engineering
