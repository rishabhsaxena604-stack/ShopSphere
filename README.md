# ShopSphere | Cloud-Native E-Commerce Microservices Platform

**Enterprise-Inspired Architecture · Distributed Systems · Java Full Stack · Event-Driven Microservices**

ShopSphere is a production-oriented, full-stack e-commerce portfolio platform designed to demonstrate modern software engineering practices, distributed system architecture, asynchronous event processing, secure API development, database optimization and cloud-native deployment readiness.

The platform comprises eight independently deployable services, a responsive customer storefront, a role-based administration portal and a Kafka-powered distributed checkout workflow.

Built to address real-world engineering challenges, ShopSphere demonstrates how modern e-commerce systems manage distributed transactions, concurrent inventory reservations, authentication, fault tolerance and data consistency across service boundaries.

---

## 1. Project Highlights

| Engineering Area | Implementation |
|---|---|
| Architecture | 8 independently deployable microservices |
| Backend | Java 21, Spring Boot 3.4.5 |
| Frontend | React 18, TypeScript, Tailwind CSS |
| Event-Driven Architecture | Apache Kafka |
| Distributed Transactions | Saga Orchestration |
| Event Reliability | Transactional Outbox and Event Deduplication |
| Security | JWT, Spring Security, RBAC |
| Database | PostgreSQL 16, Database-per-Service Pattern |
| Performance | Redis Caching and Rate Limiting |
| Resilience | Resilience4j |
| Infrastructure | Docker, Kubernetes, AWS Deployment Configuration |
| CI/CD | Jenkins, Maven |
| Observability | Prometheus, Grafana |
| Testing | JUnit 5, Mockito, Testcontainers |
| API Documentation | Swagger / OpenAPI 3 |

---

## 2. Engineering Achievements

- Designed and implemented eight independently deployable services with clearly defined business responsibilities and isolated data ownership.
- Developed a Kafka-based checkout Saga to coordinate distributed transactions across Order, Inventory, Payment and Notification services.
- Implemented transactional outbox, idempotent event processing and compensating transactions to improve distributed workflow reliability.
- Designed concurrency-safe inventory reservation mechanisms to reduce overselling risks during simultaneous checkout requests.
- Implemented JWT-based authentication, refresh token rotation and role-based authorization for customer and administrative operations.
- Achieved a measured **10.36% reduction in p95 product search latency** using Redis caching in local benchmark experiments.
- Achieved **1.14× confirmed-order processing throughput** in native local benchmark trials.
- Developed responsive customer and administrative interfaces using React, TypeScript and Tailwind CSS.
- Prepared Docker Compose, Kubernetes, Jenkins and AWS deployment configurations for cloud-native deployment workflows.
- Validated all eight services and end-to-end checkout workflows using native PostgreSQL, Redis and Kafka processes.

---

## 3. System Architecture

ShopSphere follows a domain-oriented microservices architecture with synchronous REST communication for request-response operations and asynchronous Kafka messaging for distributed business workflows.

```mermaid
flowchart LR
    UI[React Storefront and Admin Portal] --> GW[API Gateway]

    GW --> A[Authentication Service]
    GW --> P[Product Catalog Service]
    GW --> C[Cart Service]
    GW --> O[Order Service]
    GW --> I[Inventory Service]
    GW --> Y[Payment Service]
    GW --> N[Notification Service]

    O -->|REST Quote| P

    P --> R[(Redis)]
    GW --> R

    O <--> K[(Apache Kafka)]
    I <--> K
    Y <--> K
    N <--> K

    A --> ADB[(Auth DB)]
    P --> PDB[(Catalog DB)]
    C --> CDB[(Cart DB)]
    O --> ODB[(Order DB)]
    I --> IDB[(Inventory DB)]
    Y --> YDB[(Payment DB)]
    N --> NDB[(Notification DB)]
```

### Architectural Principles

- Separation of business responsibilities
- Independent service deployment
- Database-per-service ownership
- Event-driven communication
- Eventual consistency
- Stateless API authentication
- Fault-tolerant workflow design
- Idempotent transaction processing
- Infrastructure portability
- Observability and maintainability

Detailed documentation:

- [System Architecture, ER Diagram and Sequence Diagrams](docs/ARCHITECTURE.md)
- [REST API Documentation](docs/API.md)
- [AWS Deployment Architecture](docs/AWS_DEPLOYMENT.md)

---

## 4. Microservices Overview

| Microservice | Core Responsibilities |
|---|---|
| API Gateway | Centralized routing, CORS, correlation IDs and Redis-backed rate limiting |
| Authentication & User Service | Registration, authentication, JWT, refresh token rotation, roles and address management |
| Product Catalog Service | Product management, search, filtering, pagination, reviews and Redis caching |
| Inventory Service | Concurrent stock reservations, compensation, stock management and inventory alerts |
| Cart & Wishlist Service | Persistent shopping carts, wishlist management and quantity updates |
| Order Service | Authoritative pricing, idempotent checkout, Saga coordination, order lifecycle and analytics |
| Payment Service | Deterministic sandbox payment processing, success and failure simulation |
| Notification Service | Persistent event-driven order notifications |

Each business service maintains ownership of its respective database, reducing direct data coupling between domains.

---

## 5. Distributed Checkout & Saga Pattern

One of the primary engineering challenges addressed by ShopSphere is maintaining consistency across multiple independently operating services without relying on a single distributed ACID transaction.

The checkout workflow uses Kafka-based Saga orchestration with compensating transactions.

```mermaid
sequenceDiagram
    participant Customer
    participant Order
    participant Kafka
    participant Inventory
    participant Payment
    participant Notification

    Customer->>Order: Submit checkout
    Order->>Kafka: Publish reservation request
    Kafka->>Inventory: Reserve inventory
    Inventory->>Kafka: Reservation result
    Kafka->>Order: Process reservation result

    alt Inventory reserved
        Order->>Kafka: Request payment
        Kafka->>Payment: Process sandbox payment
        Payment->>Kafka: Payment result
        Kafka->>Order: Process payment result

        alt Payment successful
            Order->>Kafka: Order confirmed
            Kafka->>Notification: Create notification
        else Payment failed
            Order->>Kafka: Request inventory release
            Kafka->>Inventory: Release reserved stock
            Order->>Order: Cancel order
        end
    else Inventory unavailable
        Order->>Order: Cancel order
    end
```

### Distributed System Reliability

**Transactional Outbox Pattern**

Persists business changes and outgoing event records within a local database transaction, reducing the risk of inconsistent database updates and event publication.

**Idempotent Event Processing**

Deduplicates previously processed events to protect business operations from duplicate execution under Kafka's at-least-once delivery model.

**Compensating Transactions**

Releases reserved inventory when sandbox payment processing fails, restoring stock consistency across service boundaries.

**Concurrency Control**

Protects inventory reservation operations against conflicting concurrent updates.

**Idempotent Checkout**

Uses request fingerprints and idempotency keys to prevent duplicate order creation and reject conflicting requests.

---

## 6. Technology Stack

### Backend Engineering

- Java 21
- Spring Boot 3.4.5
- Spring Cloud 2024.0.1
- Spring Security
- Spring Data JPA
- Hibernate ORM
- JdbcTemplate
- RESTful APIs
- Maven
- Resilience4j

### Frontend Engineering

- React 18
- TypeScript
- Tailwind CSS 3
- Responsive UI
- Customer storefront
- Administrative dashboard

### Data & Messaging

- PostgreSQL 16
- Redis 7
- Apache Kafka 3.9
- Flyway Database Migrations
- Database-per-Service Pattern
- Transactional Outbox Pattern

### DevOps & Cloud Infrastructure

- Docker
- Docker Compose
- Kubernetes
- Jenkins CI/CD
- AWS EKS
- AWS RDS
- AWS MSK
- AWS ElastiCache
- AWS ECR
- AWS S3
- AWS Application Load Balancer

AWS services represent the documented target deployment architecture rather than a verified live cloud environment.

### Testing & Observability

- JUnit 5
- Mockito
- Testcontainers
- Playwright
- Prometheus
- Grafana
- Swagger / OpenAPI 3
- k6 Benchmark Protocol

---

## 7. Security Architecture

ShopSphere implements application-level security controls across authentication, authorization and API access.

- JWT-based access tokens
- Refresh token rotation
- Spring Security integration
- Role-based access control
- Protected administrative endpoints
- Password-based authentication
- Redis-backed API rate limiting
- Request correlation IDs
- Checkout request validation
- Environment-based configuration

The payment service operates exclusively in sandbox mode. No real payment card information is collected or processed.

Production-grade TLS, asymmetric token signing, hardened secret management and formal security assessments remain future improvements.

---

## 8. Performance Engineering & Benchmark Results

Performance experiments were conducted against the native local application stack using PostgreSQL, Redis and Kafka.

| Performance Metric | Baseline | Optimized | Measured Improvement |
|---|---:|---:|---:|
| Product Search p95 Latency | 51.878 ms | 46.505 ms | **10.36% Reduction** |
| Confirmed Order Throughput | 3.941 orders/sec | 4.483 orders/sec | **1.14× Throughput** |

### Benchmark Methodology

- Product search: 300 requests per experimental arm.
- Checkout throughput: 30 confirmed orders per experimental arm.
- Measurements collected from native local runtime processes.
- Results represent controlled local experiments, not production-scale performance.

The initial optimization hypotheses of approximately 40% latency reduction and 1.5× throughput were not achieved. The repository reports actual measured results rather than projected improvements.

Raw measurements, SQL execution plans, methodology and limitations are available in:

- [Performance Verification Report](docs/VERIFICATION.md)
- [Benchmark Protocol](benchmarks/README.md)

---

## 9. Customer Storefront

The customer-facing application provides a responsive e-commerce experience backed by real Java microservices.

### Features

- Customer registration and authentication
- Product browsing and search
- Category-based filtering
- Product details and reviews
- Persistent shopping cart
- Wishlist management
- Shipping address management
- Sandbox checkout
- Order confirmation and tracking
- Order history
- In-app notifications
- Responsive desktop and mobile layouts

### Desktop Experience

![ShopSphere Desktop Storefront](docs/screenshots/desktop.png)

### Additional Screenshots

- [Mobile Storefront](docs/screenshots/mobile.png)
- [Shopping Cart](docs/screenshots/cart.png)
- [Checkout Experience](docs/screenshots/checkout.png)
- [Confirmed Order](docs/screenshots/confirmed-order.png)

---

## 10. Administrative Portal

The administrative portal provides role-protected business management functionality.

### Administrative Capabilities

- Revenue and order analytics
- Product creation and modification
- Inventory management
- Low-stock alerts
- Customer search and visibility
- Order management
- Shipping status updates

### Admin Dashboard

![ShopSphere Admin Dashboard](docs/screenshots/admin-dashboard.png)

### Inventory Management

![ShopSphere Inventory Management](docs/screenshots/admin-inventory.png)

All displayed revenue and order metrics represent sandbox, demonstration or benchmark transactions rather than actual commercial sales.

---

## 11. Cloud-Native Deployment Architecture

ShopSphere includes infrastructure configuration and deployment documentation for containerized and cloud-native environments.

```mermaid
flowchart TD
    U[Users] --> ALB[AWS Application Load Balancer]
    ALB --> EKS[Amazon EKS]

    EKS --> F[React Frontend]
    EKS --> G[API Gateway]
    G --> M[Spring Boot Microservices]

    M --> RDS[(Amazon RDS PostgreSQL)]
    M --> REDIS[(Amazon ElastiCache)]
    M <--> MSK[(Amazon MSK)]

    S3[Amazon S3 Infrastructure]
    J[Jenkins CI/CD] --> ECR[Amazon ECR]
    ECR --> EKS

    EKS --> P[Prometheus]
    P --> GR[Grafana]
```

### Infrastructure Deliverables

- Docker Compose configuration
- Kubernetes deployment manifests
- Jenkins pipeline configuration
- AWS deployment documentation
- S3 CloudFormation template
- Environment-based configuration
- Monitoring configuration
- Secure deployment recommendations

**Deployment status:** The diagram represents the intended AWS target architecture. External cloud provisioning and Docker packaging have not yet been verified.

See [AWS Deployment Guide](docs/AWS_DEPLOYMENT.md).

---

## 12. CI/CD Pipeline

The repository includes a Jenkins pipeline designed to automate application build, testing and disposable environment startup.

```mermaid
flowchart LR
    A[Source Code] --> B[Maven Build]
    B --> C[Automated Tests]
    C --> D[Application Packaging]
    D --> E[Container Build]
    E --> F[Disposable Environment]
    F --> G[Application Validation]
```

### Pipeline Objectives

- Repeatable application builds
- Automated quality checks
- Consistent application packaging
- Containerized execution
- Reduced manual deployment effort
- Reproducible development environments

The pipeline configuration is included; complete container-based execution remains pending verification.

---

## 13. Monitoring & Observability

ShopSphere includes monitoring configurations designed to provide visibility into application behavior.

### Observability Components

- Spring Boot Actuator
- Prometheus metrics collection
- Grafana dashboards
- Request correlation IDs
- Service health endpoints

These components provide a foundation for monitoring application health, request behavior and service-level performance.

---

## 14. Testing Strategy

The project includes multiple testing approaches covering application logic, integration behavior and end-to-end workflows.

| Testing Layer | Technology |
|---|---|
| Unit Testing | JUnit 5 |
| Mocking | Mockito |
| Integration Testing | Testcontainers |
| API Smoke Testing | Python |
| Browser Automation | Playwright |
| Performance Experiments | Local benchmark scripts |
| Load Testing Protocol | k6 |

### Verified Business Workflows

- Customer registration and login
- JWT-protected API access
- Product browsing and search
- Shopping cart operations
- Successful sandbox checkout
- Failed sandbox checkout
- Inventory compensation
- Order confirmation
- Administrative operations

Native runtime and API smoke tests passed. Full Maven reactor verification and Docker-based integration execution remain pending.

---

## 15. Getting Started

### Prerequisites

- Java 21
- Maven 3.9+
- Docker Engine
- Docker Compose v2
- Node.js
- Recommended system memory: 12–16 GB

### Clone the Repository

```bash
git clone https://github.com/rishabhsaxena604-stack/ShopSphere.git

cd ShopSphere
```

### Start with Docker Compose

```bash
cp .env.example .env

docker compose up -d --build

docker compose ps
```

Docker Compose is the intended packaged startup method. Container packaging has not yet been fully verified.

### Application Endpoints

| Application | Endpoint |
|---|---|
| Customer Storefront | http://localhost:3000 |
| API Gateway | http://localhost:8080 |
| Prometheus | http://localhost:9090 |
| Grafana | http://localhost:3001 |

### Stop the Application

```bash
docker compose down
```

### Reset Local Data

```bash
docker compose down -v
```

Warning: resetting volumes permanently removes the associated local application data.

---

## 16. Demo Access

### Customer Access

Create a customer account directly through the registration interface.

### Administrative Access

- Email: admin@shopsphere.local
- Password: Configured through `DEMO_ADMIN_PASSWORD`

The example environment contains a demonstration password for local development only. Change it before exposing the application to any external network.

### GitHub Codespaces

The application can also be explored through a remote development environment without requiring local Docker installation.

See [GitHub Codespaces Demo Guide](docs/CODESPACES_DEMO.md).

Codespaces provides a development environment rather than permanent public application hosting.

---

## 17. Technical Documentation

| Document | Description |
|---|---|
| [Architecture](docs/ARCHITECTURE.md) | System architecture, ER diagrams and sequence diagrams |
| [API Reference](docs/API.md) | REST API contracts and endpoints |
| [Verification Report](docs/VERIFICATION.md) | Runtime verification, benchmark evidence and limitations |
| [AWS Deployment](docs/AWS_DEPLOYMENT.md) | Target cloud infrastructure and deployment strategy |
| [Codespaces Demo](docs/CODESPACES_DEMO.md) | Remote development and demonstration |
| [Free Demo Deployment](docs/FREE_DEMO_DEPLOYMENT.md) | Optional low-budget hosting strategy |
| [Benchmark Protocol](benchmarks/README.md) | Reproducible performance testing methodology |
| [Image Credits](docs/IMAGE_CREDITS.md) | Attribution for illustrative product images |

---

## 18. Verification & Engineering Transparency

ShopSphere is an independently developed portfolio implementation designed to demonstrate practical software engineering capabilities.

| Component | Verification Status |
|---|---|
| Eight Java Services | Verified on native runtime |
| PostgreSQL Integration | Verified |
| Redis Integration | Verified |
| Kafka Messaging | Verified |
| End-to-End Checkout | Verified |
| Sandbox Payment Success and Failure | Verified |
| Inventory Compensation | Verified |
| Browser Workflows | Verified |
| Local Performance Benchmarks | Measured |
| Docker Compose Packaging | Pending Verification |
| Full Maven Reactor Build | Pending Verification |
| Kubernetes Deployment | Configuration Provided |
| AWS Deployment | Architecture and Documentation Provided |
| Production Security Certification | Not Performed |
| Production-Scale Load Testing | Not Performed |

The repository intentionally distinguishes implemented functionality, verified behavior, infrastructure configuration and future production-hardening requirements.

No fabricated benchmark values, production traffic claims or commercial transaction volumes are presented.

---

## 19. Future Enhancements

The following improvements represent the next stage of engineering maturity:

- Automated stuck-Saga reconciliation
- Refund and payment reconciliation workflows
- Third-party payment gateway integration
- Kafka Schema Registry
- Dead-letter event replay tooling
- Distributed tracing with OpenTelemetry
- Asymmetric JWT signing
- TLS-enabled service communication
- Hardened secret management
- Distributed cache stampede protection
- Persistent browser checkout idempotency keys
- Production-grade refresh token cookie architecture
- Automated security scanning and penetration testing
- Production-scale performance and resilience testing
- Verified Kubernetes and AWS deployment
- External logistics and email integrations

---

## 20. Engineering Competencies Demonstrated

ShopSphere demonstrates practical implementation across the following software engineering domains:

**Backend Development:** Java, Spring Boot, REST APIs, database transactions, persistence and business logic.

**Distributed Systems:** Microservices, asynchronous messaging, eventual consistency, Saga orchestration, transactional outbox and idempotency.

**Performance Engineering:** Redis caching, SQL analysis, concurrency control, latency measurement and throughput benchmarking.

**Full-Stack Development:** React, TypeScript, responsive interfaces, authentication flows and administrative applications.

**DevOps & Cloud Engineering:** Containerization configuration, Kubernetes manifests, CI/CD pipelines, AWS architecture and monitoring.

**Software Quality:** Automated testing, browser validation, technical documentation, reproducibility and transparent reporting of engineering limitations.

---

## 21. About the Developer

### Rishabh Saxena

**Full Stack Java Developer | Backend Engineering | Microservices | Distributed Systems | AI Integration**

Software engineering professional with approximately three years of experience at Tata Consultancy Services, specializing in Java full-stack development, Spring Boot, microservices, REST APIs, cloud-native technologies and modern enterprise application engineering.

ShopSphere is an independent portfolio project created to demonstrate practical engineering capabilities beyond isolated coding exercises, with particular emphasis on system design, distributed transactions, application reliability and end-to-end product development.

**Professional Profiles**

- [GitHub](https://github.com/rishabhsaxena604-stack)
- [LinkedIn](https://www.linkedin.com/in/rishabh-saxena-7b979322b/)
- [ShopSphere Repository](https://github.com/rishabhsaxena604-stack/ShopSphere)

---

**ShopSphere — Engineering a modern e-commerce platform through distributed architecture, reliable transaction processing and cloud-native design.**


