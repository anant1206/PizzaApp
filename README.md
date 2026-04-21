# PizzaApp — Microservice Interaction Guide

## Overview

PizzaApp is built as three independent Spring Boot services that communicate over HTTP.
Each service owns its own database and can be deployed, scaled, and restarted independently.

```
 Client (browser / Postman / mobile app)
        │
        ├──── POST /api/users ──────────────────────────────────────────────────────┐
        │                                                                           ▼
        │                                                              ┌─────────────────────┐
        │                                                              │    UserService       │
        │                                                              │      :8081           │
        │                                                              │   H2 DB: userdb      │
        │                                                              └─────────────────────┘
        │                                                                           ▲
        ├──── POST /api/orders ────────────────────────────────────┐               │ Feign HTTP
        │                                                          ▼               │ GET /api/users/{id}
        │                                             ┌─────────────────────┐      │
        │                                             │    OrderService      │──────┘
        │                                             │      :8082           │
        │                                             │   H2 DB: orderdb     │
        │                                             └─────────────────────┘
        │
        │         Both services register themselves here on startup
        │
        └──── (internal) ────────────────────────────────────────────────────────►
                                                              ┌─────────────────────┐
                                                              │    EurekaServer      │
                                                              │      :8761           │
                                                              │  Service Registry    │
                                                              └─────────────────────┘
```

---

## The Three Services

### 1. EurekaServer — Port 8761

**Role:** Service registry. It is a phonebook that all other services sign into when they start up.

When UserService and OrderService boot, they both call Eureka and say:
*"I am `user-service`, reachable at 192.168.x.x:8081"*

This means OrderService never needs to hard-code UserService's IP address.
It just asks Eureka: *"Where is `user-service` right now?"* and gets a live address back.

**Dashboard:** http://localhost:8761
You can open this in a browser and see which services are currently registered and healthy.

---

### 2. UserService — Port 8081

**Role:** Owns everything about a customer — their name, email, phone number, and delivery address.

**Database:** Its own H2 in-memory database (`userdb`). No other service touches this database directly.

**REST API:**

| Method | URL | What it does |
|--------|-----|--------------|
| `GET` | `/api/users` | Return all users |
| `GET` | `/api/users/{id}` | Return one user by ID |
| `POST` | `/api/users` | Register a new user |
| `PUT` | `/api/users/{id}` | Update a user's details |
| `DELETE` | `/api/users/{id}` | Remove a user |

**Example — register a user:**
```
POST http://localhost:8081/api/users
Content-Type: application/json

{
  "name": "Mario Rossi",
  "email": "mario@pizza.com",
  "phone": "555-1234",
  "address": "Via Roma 1"
}
```
Response includes the generated `id`, e.g. `1`. This ID is what you pass to OrderService when placing an order.

---

### 3. OrderService — Port 8082

**Role:** Owns all pizza orders. It tracks what was ordered, for whom, at what price, and where it is in the delivery pipeline.

**Database:** Its own H2 in-memory database (`orderdb`). It stores orders and order line items only — it never copies user data into its own tables.

**REST API:**

| Method | URL | What it does |
|--------|-----|--------------|
| `GET` | `/api/orders/menu` | List all available pizzas and their prices |
| `POST` | `/api/orders` | Place a new order |
| `GET` | `/api/orders/{id}` | Get a single order |
| `GET` | `/api/orders/user/{userId}` | Get all orders placed by a user |
| `PATCH` | `/api/orders/{id}/status?status=CONFIRMED` | Advance an order's status |
| `DELETE` | `/api/orders/{id}` | Cancel an order |

**Example — place an order:**
```
POST http://localhost:8082/api/orders
Content-Type: application/json

{
  "userId": 1,
  "deliveryAddress": "Via Roma 1",
  "items": [
    { "pizza": "MARGHERITA", "quantity": 2 },
    { "pizza": "PEPPERONI",  "quantity": 1 }
  ]
}
```

**Available pizza IDs for the `pizza` field:**
`MARGHERITA` · `PEPPERONI` · `FOUR_CHEESE` · `VEGGIE_SUPREME` · `BBQ_CHICKEN` · `HAWAIIAN` · `MEAT_LOVERS` · `DIAVOLA`

---

## How OrderService Talks to UserService

When a client places an order, OrderService needs to verify the user actually exists
before accepting it. Here is what happens step by step:

```
Client                   OrderService              Eureka               UserService
  │                           │                      │                       │
  │  POST /api/orders         │                      │                       │
  │  { userId: 1, items: … }  │                      │                       │
  │──────────────────────────►│                      │                       │
  │                           │                      │                       │
  │                           │  Where is             │                       │
  │                           │  "user-service"?      │                       │
  │                           │─────────────────────►│                       │
  │                           │  192.168.x.x:8081    │                       │
  │                           │◄─────────────────────│                       │
  │                           │                      │                       │
  │                           │  GET /api/users/1    │                       │
  │                           │──────────────────────────────────────────────►│
  │                           │  { id:1, name:"Mario Rossi", … }             │
  │                           │◄──────────────────────────────────────────────│
  │                           │                      │                       │
  │                           │  User found. Save order to orderdb.           │
  │                           │                      │                       │
  │  201 Created              │                      │                       │
  │  { id:7, customerName:    │                      │                       │
  │    "Mario Rossi", … }     │                      │                       │
  │◄──────────────────────────│                      │                       │
```

The inter-service call uses **OpenFeign** — a declarative HTTP client.
OrderService has a single interface (`UserClient`) that looks like this:

```java
@FeignClient(name = "user-service")   // "user-service" is the Eureka-registered name
public interface UserClient {
    @GetMapping("/api/users/{id}")
    UserDTO getUserById(@PathVariable Long id);
}
```

Feign handles service discovery, connection pooling, and JSON serialisation automatically.

**What happens if UserService is down?**
A fallback class (`UserClientFallback`) returns a stub with a null name.
OrderService treats a null name as "user not found" and rejects the order with `404`.
This prevents OrderService from crashing just because UserService is temporarily unavailable.

---

## Order Lifecycle

An order moves through these statuses in sequence.
Only forward transitions are allowed (except CANCELLED, which can be triggered from any state before DELIVERED).

```
  ┌─────────┐     ┌───────────┐     ┌───────────┐     ┌──────────────────┐     ┌───────────┐
  │ PLACED  │────►│ CONFIRMED │────►│ PREPARING │────►│ OUT_FOR_DELIVERY │────►│ DELIVERED │
  └─────────┘     └───────────┘     └───────────┘     └──────────────────┘     └───────────┘
       │                │                 │                     │
       └────────────────┴─────────────────┴─────────────────────┴──────► CANCELLED
```

To advance the status:
```
PATCH http://localhost:8082/api/orders/7/status?status=CONFIRMED
PATCH http://localhost:8082/api/orders/7/status?status=PREPARING
PATCH http://localhost:8082/api/orders/7/status?status=OUT_FOR_DELIVERY
PATCH http://localhost:8082/api/orders/7/status?status=DELIVERED
```

---

## Startup Order

The services must start in this sequence because each one depends on the previous:

```
1. EurekaServer   — must be up first so others can register
2. UserService    — registers with Eureka; OrderService's Feign client needs it
3. OrderService   — registers with Eureka; resolves UserService via Eureka on first call
```

With Docker Compose this is handled automatically via `depends_on` + health checks.
When running manually, wait ~10 seconds between each startup.

---

## Quick Start

```bash
# Run the whole stack with one command
docker-compose up --build

# Or run each service manually
cd EurekaServer  && ./mvnw spring-boot:run  # wait ~10s
cd UserService   && ./mvnw spring-boot:run  # wait ~10s
cd OrderService  && ./mvnw spring-boot:run
```

```bash
# Debug the server
mvn spring-boot:run '-Dspring-boot.run.jvmArguments=-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005'
mvn spring-boot:run '-Dspring-boot.run.jvmArguments=-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5006'
```

**Useful URLs once running:**

| URL | What you see |
|-----|--------------|
| http://localhost:8761 | Eureka dashboard — all registered services |
| http://localhost:8081/api/users | All users (empty at first) |
| http://localhost:8082/api/orders/menu | Full pizza menu with prices |
| http://localhost:8081/h2-console | UserService database browser |
| http://localhost:8082/h2-console | OrderService database browser |