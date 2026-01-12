# Portfolio Project Plan: XRP Ledger Transaction Scanner

## Overview

Build an **XRPL Transaction Scanner** - a Spring Boot application that monitors, indexes, and analyzes XRP Ledger transactions. This project demonstrates the exact skills Ripple values while being achievable for a Spring Boot beginner.

## Why This Project Works for Ripple

| Ripple Values | How This Project Demonstrates It |
|---------------|----------------------------------|
| Java + Spring Boot | Core framework for the entire application |
| Blockchain/XRPL knowledge | Direct integration with XRP Ledger via xrpl4j |
| Large-scale transactional systems | Event-driven architecture, async processing |
| Distributed systems patterns | Message queues, caching, circuit breakers |
| API design | RESTful endpoints with proper pagination, filtering |
| Security-first thinking | Key management, audit logging, input validation |
| Cloud-native | Docker, health checks, observability |

---

## Project Architecture

```
                              ┌─────────────────────────────────────────────┐
                              │              Kubernetes Cluster              │
                              │  ┌─────────────────────────────────────┐    │
┌─────────────────┐           │  │         Scanner Service (HPA)       │    │
│   XRPL Network  │──────────▶│  │  ┌─────────┐  ┌─────────┐          │    │
│   (Testnet)     │           │  │  │ REST API│  │gRPC API │          │    │
└─────────────────┘           │  │  └────┬────┘  └────┬────┘          │    │
                              │  │       │            │                │    │
                              │  │       ▼            ▼                │    │
    ┌─────────────┐           │  │  ┌─────────────────────┐           │    │
    │  Clients    │◀──────────│  │  │  WebSocket Server   │           │    │
    │  (Web/Apps) │           │  │  │  (Real-time feed)   │           │    │
    └─────────────┘           │  │  └──────────┬──────────┘           │    │
                              │  │             │                       │    │
                              │  └─────────────┼───────────────────────┘    │
                              │                │                             │
                              │                ▼                             │
                              │  ┌─────────────────────────────────────┐    │
                              │  │            Kafka Cluster             │    │
                              │  │  ┌─────────┐ ┌─────────┐ ┌────────┐ │    │
                              │  │  │Analytics│ │ Alerts  │ │Archive │ │    │
                              │  │  │Consumer │ │Consumer │ │Consumer│ │    │
                              │  │  └─────────┘ └─────────┘ └────────┘ │    │
                              │  └─────────────────────────────────────┘    │
                              │                                              │
                              │  ┌──────────────┐  ┌──────────────┐         │
                              │  │  PostgreSQL  │  │    Redis     │         │
                              │  │  (Primary)   │  │   (Cache)    │         │
                              │  └──────────────┘  └──────────────┘         │
                              │                                              │
                              │  ┌─────────────────────────────────────┐    │
                              │  │       Observability Stack           │    │
                              │  │  Prometheus │ Grafana │ Jaeger      │    │
                              │  └─────────────────────────────────────┘    │
                              └─────────────────────────────────────────────┘
```

---

## Core Features (3-4 weeks scope)

### 1. XRPL Integration Layer
- [ ] Connect to XRP Ledger Testnet using xrpl4j
- [ ] Subscribe to ledger stream for real-time transactions
- [ ] Fetch historical transactions for specific accounts
- [ ] Handle reconnection and error recovery

### 2. Transaction Processing Pipeline
- [ ] Parse and normalize different transaction types (Payment, TrustSet, OfferCreate, etc.)
- [ ] Extract relevant metadata (fees, timestamps, amounts, currencies)
- [ ] Implement idempotent processing (critical for financial systems)
- [ ] Async processing with Spring's @Async or virtual threads

### 3. Data Persistence
- [ ] PostgreSQL schema for transactions, accounts, ledgers
- [ ] Spring Data JPA repositories with custom queries
- [ ] Database indexing for performant lookups
- [ ] Flyway migrations for schema versioning

### 4. Caching Layer
- [ ] Redis integration for frequently accessed data
- [ ] Cache account balances and recent transactions
- [ ] Cache invalidation strategies

### 5. REST API
- [ ] GET /api/v1/transactions - List transactions with filters
- [ ] GET /api/v1/transactions/{hash} - Single transaction details
- [ ] GET /api/v1/accounts/{address} - Account info and history
- [ ] GET /api/v1/accounts/{address}/balance - Current balance
- [ ] GET /api/v1/ledgers/{index} - Ledger information
- [ ] Pagination, sorting, filtering support
- [ ] OpenAPI/Swagger documentation

### 6. Enterprise Patterns
- [ ] Circuit breaker for XRPL connection (Resilience4j)
- [ ] Rate limiting for API endpoints
- [ ] Structured logging (JSON format)
- [ ] Health checks and metrics (Actuator + Micrometer)
- [ ] Correlation IDs for request tracing

### 7. Testing & Quality
- [ ] Unit tests for business logic
- [ ] Integration tests with Testcontainers
- [ ] API tests with MockMvc
- [ ] Test coverage > 70%

### 8. Deployment & Operations
- [ ] Dockerfile with multi-stage build
- [ ] docker-compose.yml for local development
- [ ] Environment-based configuration
- [ ] README with setup instructions

---

## Technology Stack

| Category | Technology | Rationale |
|----------|------------|-----------|
| **Framework** | Spring Boot 3.3 | Ripple's primary Java framework |
| **Build Tool** | Gradle (Kotlin DSL) | Modern, flexible builds |
| **Database** | PostgreSQL 16 | Production-grade RDBMS |
| **Cache** | Redis 7 | Industry standard caching |
| **XRPL Client** | xrpl4j | Official Java library |
| **Messaging** | Apache Kafka | Event-driven architecture |
| **RPC** | gRPC + protobuf | High-performance service communication |
| **Real-time** | Spring WebSocket + STOMP | Live transaction streaming |
| **Resilience** | Resilience4j | Circuit breaker, retry patterns |
| **Rate Limiting** | bucket4j | Token bucket rate limiting |
| **Security** | Spring Security + OAuth2 | JWT authentication, RBAC |
| **API Docs** | SpringDoc OpenAPI | Auto-generated Swagger UI |
| **Testing** | JUnit 5 + Testcontainers | Modern testing stack |
| **Metrics** | Micrometer + Prometheus | Time-series metrics |
| **Tracing** | OpenTelemetry + Jaeger | Distributed tracing |
| **Dashboards** | Grafana | Visualization and alerting |
| **Container** | Docker (multi-stage) | Optimized images |
| **Orchestration** | Kubernetes + Helm | Production deployment |
| **CI/CD** | GitHub Actions | Automated pipelines |
| **Security Scan** | Trivy | Container vulnerability scanning |

---

## Project Structure

```
jspring-scanner/
├── src/
│   ├── main/
│   │   ├── java/com/portfolio/scanner/
│   │   │   ├── ScannerApplication.java
│   │   │   ├── config/
│   │   │   │   ├── XrplConfig.java
│   │   │   │   ├── RedisConfig.java
│   │   │   │   ├── KafkaConfig.java
│   │   │   │   ├── GrpcConfig.java
│   │   │   │   ├── WebSocketConfig.java
│   │   │   │   ├── SecurityConfig.java
│   │   │   │   └── ObservabilityConfig.java
│   │   │   ├── domain/
│   │   │   │   ├── entity/
│   │   │   │   │   ├── Transaction.java
│   │   │   │   │   ├── Account.java
│   │   │   │   │   ├── Ledger.java
│   │   │   │   │   └── TransactionEvent.java
│   │   │   │   ├── repository/
│   │   │   │   │   ├── TransactionRepository.java
│   │   │   │   │   └── AccountRepository.java
│   │   │   │   └── event/
│   │   │   │       └── TransactionCreatedEvent.java
│   │   │   ├── service/
│   │   │   │   ├── XrplConnectionService.java
│   │   │   │   ├── TransactionProcessingService.java
│   │   │   │   ├── AccountService.java
│   │   │   │   ├── CacheService.java
│   │   │   │   └── AlertService.java
│   │   │   ├── api/
│   │   │   │   ├── rest/
│   │   │   │   │   ├── TransactionController.java
│   │   │   │   │   ├── AccountController.java
│   │   │   │   │   └── LedgerController.java
│   │   │   │   ├── grpc/
│   │   │   │   │   ├── TransactionGrpcService.java
│   │   │   │   │   └── AccountGrpcService.java
│   │   │   │   ├── websocket/
│   │   │   │   │   ├── TransactionWebSocketHandler.java
│   │   │   │   │   └── SubscriptionManager.java
│   │   │   │   └── dto/
│   │   │   │       ├── TransactionResponse.java
│   │   │   │       ├── AccountResponse.java
│   │   │   │       └── ErrorResponse.java
│   │   │   ├── messaging/
│   │   │   │   ├── producer/
│   │   │   │   │   └── TransactionEventProducer.java
│   │   │   │   └── consumer/
│   │   │   │       ├── AnalyticsConsumer.java
│   │   │   │       ├── AlertConsumer.java
│   │   │   │       └── ArchiveConsumer.java
│   │   │   ├── infrastructure/
│   │   │   │   ├── xrpl/
│   │   │   │   │   ├── XrplClientWrapper.java
│   │   │   │   │   ├── LedgerSubscriber.java
│   │   │   │   │   └── TransactionParser.java
│   │   │   │   ├── resilience/
│   │   │   │   │   ├── CircuitBreakerConfig.java
│   │   │   │   │   └── RateLimiterConfig.java
│   │   │   │   └── security/
│   │   │   │       ├── JwtTokenProvider.java
│   │   │   │       └── ApiKeyAuthFilter.java
│   │   │   └── metrics/
│   │   │       ├── TransactionMetrics.java
│   │   │       └── XrplConnectionMetrics.java
│   │   ├── proto/
│   │   │   └── scanner.proto
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── application-dev.yml
│   │       ├── application-prod.yml
│   │       └── db/migration/
│   │           ├── V1__initial_schema.sql
│   │           ├── V2__add_indexes.sql
│   │           └── V3__add_events_table.sql
│   └── test/
│       ├── java/com/portfolio/scanner/
│       │   ├── unit/
│       │   ├── integration/
│       │   └── e2e/
│       └── resources/
│           └── application-test.yml
├── k8s/
│   ├── base/
│   │   ├── deployment.yaml
│   │   ├── service.yaml
│   │   ├── configmap.yaml
│   │   └── hpa.yaml
│   ├── overlays/
│   │   ├── dev/
│   │   └── prod/
│   └── helm/
│       └── scanner-chart/
├── observability/
│   ├── grafana/
│   │   └── dashboards/
│   │       └── scanner-dashboard.json
│   └── prometheus/
│       └── alerts.yml
├── .github/
│   └── workflows/
│       ├── ci.yml
│       └── cd.yml
├── docker-compose.yml
├── docker-compose.observability.yml
├── Dockerfile
├── build.gradle.kts
└── README.md
```

---

## Implementation Phases

### Phase 1: Foundation (Week 1)
1. Initialize Spring Boot project with dependencies
2. Set up PostgreSQL with Docker and Flyway migrations
3. Create domain entities and JPA repositories
4. Basic REST API endpoints (CRUD operations)
5. Unit tests for repositories

### Phase 2: XRPL Integration (Week 2)
1. Configure xrpl4j client connection to Testnet
2. Implement ledger subscription for real-time data
3. Transaction parsing and normalization
4. Async processing pipeline
5. Integration tests with XRPL

### Phase 3: Event-Driven Architecture (Week 3)
1. Kafka setup with Docker Compose
2. Transaction event producer
3. Multiple consumer implementations
4. Dead letter queue handling
5. Exactly-once delivery configuration

### Phase 4: Real-Time & gRPC (Week 4)
1. WebSocket endpoint with STOMP
2. Subscription management
3. gRPC service definitions
4. gRPC server implementation
5. Client streaming for bulk operations

### Phase 5: Enterprise Patterns (Week 5)
1. Redis caching layer
2. Circuit breaker and retry patterns (Resilience4j)
3. Rate limiting with bucket4j
4. Structured logging and correlation IDs
5. OAuth2/JWT authentication

### Phase 6: Observability (Week 6)
1. Prometheus metrics endpoint
2. Custom business metrics
3. OpenTelemetry distributed tracing
4. Grafana dashboard definitions
5. Alert rule configuration

### Phase 7: Kubernetes & CI/CD (Week 7)
1. Multi-stage Dockerfile optimization
2. Kubernetes manifests
3. Helm chart creation
4. GitHub Actions CI pipeline
5. Automated security scanning

### Phase 8: Polish & Documentation (Week 8)
1. OpenAPI/Swagger documentation
2. Architecture diagrams
3. Comprehensive README
4. Code cleanup and additional tests
5. Performance testing and tuning

---

## Verification Plan

### Local Development Testing
```bash
# Start full infrastructure stack
docker-compose up -d

# Run application
./gradlew bootRun --args='--spring.profiles.active=dev'

# Test REST API
curl http://localhost:8080/api/v1/transactions
curl http://localhost:8080/api/v1/accounts/{testnet_address}
curl http://localhost:8080/actuator/health

# Test gRPC (using grpcurl)
grpcurl -plaintext localhost:9090 scanner.TransactionService/GetTransaction

# Test WebSocket (using wscat)
wscat -c ws://localhost:8080/ws/transactions
```

### Automated Test Suite
```bash
# Unit tests
./gradlew test --tests "*Unit*"

# Integration tests (requires Docker)
./gradlew test --tests "*Integration*"

# Full test suite with coverage
./gradlew test jacocoTestReport
```

### Kafka Message Flow
```bash
# Produce test message
docker exec -it kafka kafka-console-producer --topic transactions --bootstrap-server localhost:9092

# Consume from each topic to verify consumers
docker exec -it kafka kafka-console-consumer --topic analytics --bootstrap-server localhost:9092
docker exec -it kafka kafka-console-consumer --topic alerts --bootstrap-server localhost:9092
```

### Observability Stack
```bash
# Start observability containers
docker-compose -f docker-compose.observability.yml up -d

# Prometheus: http://localhost:9090
# Grafana: http://localhost:3000 (admin/admin)
# Jaeger: http://localhost:16686
```

### Kubernetes Deployment
```bash
# Apply with kubectl
kubectl apply -k k8s/overlays/dev/

# Or with Helm
helm install scanner k8s/helm/scanner-chart/ -f k8s/helm/values-dev.yaml

# Verify pods
kubectl get pods -l app=scanner
kubectl logs -l app=scanner -f
```

### CI/CD Pipeline Verification
- Push to feature branch → CI runs tests and builds Docker image
- Merge to main → CD deploys to staging
- Check GitHub Actions tab for pipeline status

---

## Advanced Features (Included in Scope)

### 9. Event-Driven Architecture with Kafka
- [ ] Kafka producer for transaction events
- [ ] Multiple consumers for different processing needs:
  - Analytics consumer (aggregate statistics)
  - Alert consumer (suspicious activity detection)
  - Archive consumer (cold storage)
- [ ] Dead letter queue for failed messages
- [ ] Exactly-once semantics configuration

### 10. Real-Time WebSocket API
- [ ] WebSocket endpoint for live transaction streaming
- [ ] STOMP protocol with Spring WebSocket
- [ ] Subscription topics by account address
- [ ] Heartbeat and reconnection handling

### 11. gRPC Service Layer
- [ ] gRPC service definitions (.proto files)
- [ ] High-performance internal service communication
- [ ] Streaming RPCs for bulk data transfer
- [ ] Both REST and gRPC APIs for same functionality

### 12. Kubernetes Deployment
- [ ] Kubernetes manifests (Deployment, Service, ConfigMap, Secret)
- [ ] Horizontal Pod Autoscaler (HPA) configuration
- [ ] Readiness and liveness probes
- [ ] Ingress configuration
- [ ] Helm chart for templated deployment

### 13. Observability Stack
- [ ] Prometheus metrics endpoint
- [ ] Custom business metrics (transactions/sec, latency percentiles)
- [ ] Distributed tracing with OpenTelemetry
- [ ] Grafana dashboard JSON definitions
- [ ] Alert rules for critical conditions

### 14. CI/CD Pipeline
- [ ] GitHub Actions workflow
- [ ] Build and test on PR
- [ ] Docker image build and push
- [ ] Automated security scanning (Trivy)
- [ ] Deploy to staging on merge to main

### 15. Advanced Security
- [ ] OAuth2/JWT authentication
- [ ] Role-based access control (RBAC)
- [ ] API key management for service accounts
- [ ] Request signing for webhook callbacks
- [ ] Secrets management with HashiCorp Vault pattern

---

## Files to Create/Modify

| File | Purpose |
|------|---------|
| `build.gradle.kts` | Project dependencies and build config |
| `src/main/resources/application.yml` | Application configuration |
| `docker-compose.yml` | Local development infrastructure |
| `Dockerfile` | Container image definition |
| Domain entities | JPA entities for persistence |
| Repositories | Spring Data JPA interfaces |
| Services | Business logic layer |
| Controllers | REST API endpoints |
| Config classes | Spring configuration beans |
| Migration scripts | Flyway database migrations |
| Test classes | Unit and integration tests |
| `README.md` | Project documentation |

---

## Interview Talking Points

This project enables you to discuss:

1. **Why you chose this architecture** - Separation of concerns, testability, event-driven for loose coupling
2. **Trade-offs made** - Sync vs async, caching strategies, consistency models, REST vs gRPC
3. **How it would scale** - Horizontal pod autoscaling, Kafka partitioning, database read replicas
4. **Security considerations** - Never store private keys, JWT tokens, rate limiting, audit logging
5. **XRPL specifics** - Consensus mechanism (3-5 sec), transaction types, Testnet vs Mainnet
6. **Event-driven patterns** - Why Kafka, exactly-once semantics, dead letter queues
7. **Observability** - Three pillars (metrics, logs, traces), SLOs/SLIs, alerting strategies
8. **Kubernetes decisions** - Resource limits, HPA configuration, health probes
9. **Testing strategy** - Unit vs integration vs e2e, Testcontainers, test coverage goals
10. **What you'd add next** - Multi-region deployment, database sharding, service mesh

## Learning Resources

As a Spring Boot beginner, here's a suggested learning path:

1. **Week 1-2**: [Spring Boot Official Guides](https://spring.io/guides) - Start with "Building a RESTful Web Service"
2. **Week 2**: [xrpl4j Tutorial](https://xrpl.org/docs/tutorials/java/build-apps/get-started) - Official Java integration guide
3. **Week 3**: [Kafka Spring Boot](https://spring.io/projects/spring-kafka) - Event-driven messaging
4. **Week 4**: [gRPC Spring Boot Starter](https://yidongnan.github.io/grpc-spring-boot-starter/) - gRPC integration
5. **Week 5-6**: [Resilience4j Guide](https://resilience4j.readme.io/) - Circuit breakers and resilience
6. **Week 7**: [Kubernetes Basics](https://kubernetes.io/docs/tutorials/) - Container orchestration
7. **Ongoing**: [Ripple Engineering Blog](https://engineering.ripple.com/) - Understand their technical culture
