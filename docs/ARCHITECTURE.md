# Architecture and implementation plan
ShopSphere is a Java 21 multi-module Maven repository. Each runtime owns its data and is independently packaged. A shared infrastructure library handles security and event contracts, not cross-service persistence. All amounts are INR decimal values. The React client uses same-origin /api calls through Nginx and Spring Cloud Gateway.

## Phases
1. Service boundaries, database migrations and API/event contract.
2. Authentication, read catalog and cart.
3. Transactional checkout, inventory, payments and notification saga.
4. Customer and admin UI.
5. Container manifests, observability and scripts.
6. Verify source, build, stack smoke tests and benchmarks. Only claim evidence actually observed.

## Context diagram
```mermaid
flowchart LR
  Browser[React storefront and admin] --> Nginx --> GW[Spring Cloud Gateway]
  GW --> Auth
  GW --> Catalog
  GW --> Inventory
  GW --> Cart
  GW --> Order
  GW --> Payment
  GW --> Notification
  Catalog --> Redis
  GW --> Redis
  Order -->|REST quote| Catalog
  Order <--> Kafka
  Inventory <--> Kafka
  Payment <--> Kafka
  Notification <--> Kafka
  Auth --> AuthDB[(Auth DB)]
  Catalog --> CatalogDB[(Catalog DB)]
  Inventory --> InventoryDB[(Inventory DB)]
  Cart --> CartDB[(Cart DB)]
  Order --> OrderDB[(Order DB)]
  Payment --> PayDB[(Payment DB)]
  Notification --> NotifyDB[(Notification DB)]
  Prometheus --> Grafana
```

## Checkout sequence
```mermaid
sequenceDiagram
  participant C as Customer
  participant O as Order
  participant P as Catalog
  participant K as Kafka
  participant I as Inventory
  participant Pay as Payment
  participant N as Notification
  C->>O: POST /orders + Idempotency-Key
  O->>P: Get current product price
  P-->>O: Quote
  O->>O: Transaction: order + lines + outbox
  O-->>C: PENDING order ID
  O->>K: OrderCreated
  K->>I: OrderCreated
  I->>I: Lock sorted stock rows and reserve
  alt insufficient stock
    I->>K: InventoryReservationFailed
    K->>O: Cancel
  else reserved
    I->>K: InventoryReserved
    K->>O: PAYMENT_PENDING
    K->>Pay: InventoryReserved
    alt sandbox success
      Pay->>K: PaymentCompleted
      K->>O: CONFIRMED
      O->>K: OrderConfirmed
    else sandbox fail
      Pay->>K: PaymentFailed
      K->>O: CANCELLED
      O->>K: OrderCancelled
      K->>I: Release reservation once
    end
  end
  O->>K: NotificationRequested
  K->>N: Persist in-app notification
  C->>O: Poll GET /orders/id
```

## Database relationships
```mermaid
erDiagram
  USERS ||--o{ ADDRESSES : owns
  USERS ||--o{ REFRESH_TOKENS : owns
  PRODUCTS ||--o{ REVIEWS : receives
  STOCK ||--o{ RESERVATIONS : reserves
  ORDERS ||--|{ ORDER_LINES : contains
  USERS {
    uuid id PK
    string email UK
    string password_hash
    string role
  }
  PRODUCTS {
    uuid id PK
    string category
    decimal price
    boolean active
  }
  ORDERS {
    uuid id PK
    uuid user_id
    string idempotency_key
    string status
    decimal total
  }
  ORDER_LINES {
    uuid order_id PK
    uuid product_id PK
    int quantity
    decimal price
  }
  STOCK {
    uuid product_id PK
    int available
  }
  RESERVATIONS {
    uuid order_id PK
    uuid product_id PK
    int quantity
    boolean released
  }
```
Cart and wishlist have composite user/product keys; payment uses order ID as key; notification has its own UUID. These IDs cross service boundaries as values, never cross-database foreign keys. Each domain DB also has outbox and processed_event tables.

## Consistency
At-least-once delivery: transactional outbox + receipt claim in the same transaction as the consumer state change. A crash after publish before updating outbox can create duplicates; a receipt keyed by event UUID deduplicates them. Kafka key is order UUID so records for an order share a partition. Inventory locks in stable UUID order to prevent lock-order deadlocks. A failed payment cancels and releases stock. No distributed XA transaction. DLT recovery requires an operator to inspect, correct and replay, preserving the event UUID. A stuck saga must be reconciled manually; a production timeout/reconciliation process is a future enhancement.

## Security trust boundaries
Only gateway and frontend are externally exposed in local Compose. The resource servers validate the signature, issuer, expiry and roles. Customers access their own rows by verified JWT subject. Admin paths require ADMIN. Nginx serves same-origin traffic; gateway applies rate limits using the connection address, with an explicit configured CORS origin. Shared HS256 signing key simplifies the demo; production should use asymmetric key rotation and managed identity. Browser tokens are sessionStorage, vulnerable to XSS; secure HttpOnly refresh cookies are preferred in production. No card data is requested, stored or transmitted.
