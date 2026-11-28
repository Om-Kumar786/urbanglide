# UrbanGlide - Microservices Ride-Sharing Platform

A Spring Boot & Spring Cloud microservices architecture for ride-sharing with Eureka service discovery, API Gateway routing with JWT authentication, PostgreSQL persistence, and envelope-encrypted payments.

---

## 🏛 Architecture Overview

| Service | Port | Description |
|---|---|---|
| **Eureka Server** | `8761` | Netflix Eureka Service Discovery Registry |
| **API Gateway** | `8080` | Spring Cloud Gateway with JWT `AuthenticationFilter` |
| **Auth Service** | `8081` | JWT Token generation and credential validation |
| **Driver Service** | `8082` | Driver state management & location tracking (PostgreSQL) |
| **Ride Service** | `8083` | Ride booking, dispatching, and completion orchestration (PostgreSQL) |
| **Penalty Sidecar** | `8093` | Companion sidecar to Ride Service for fault penalties, next-ride customer discounts & driver bonuses |
| **Payment Service** | `8084` | 256-bit AES Envelope Encryption payment processing (PostgreSQL) |

---

## 🚀 Managing the Services

Helper scripts are provided in the `urbanglide/` directory:

### Check Status
```bash
./status.sh
```

### Start All Services
```bash
./start-services.sh
```

### Stop All Services
```bash
./stop-services.sh
```

### Run End-to-End Test
```bash
./test-e2e.sh
```

### Run with Docker Compose (Full Stack + Sidecar)
*(Stop local `./stop-services.sh` first so ports `8080`–`8084` and `8761` are free.)*
```bash
docker compose up --build -d
docker compose ps
docker compose down
```
`penalty-sidecar` uses `network_mode: "service:ride-service"` so it shares `ride-service`'s `127.0.0.1` network namespace just like a Kubernetes Pod sidecar.

---

## 📡 API Flow & Endpoints

All client requests should be routed through the **API Gateway** on port `8080`:

### 1. Authenticate (Public)
```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"passenger","password":"123"}'
```
*Returns JWT Bearer Token.*

### 2. Driver CRUD & Availability (Protected)
```bash
# Create a driver
curl -X POST http://localhost:8080/drivers \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"name":"Priya Sharma","status":"AVAILABLE","latitude":16.5123,"longitude":80.6412}'

# List all drivers / get one by ID / list available
curl -X GET http://localhost:8080/drivers -H "Authorization: Bearer <TOKEN>"
curl -X GET http://localhost:8080/drivers/1 -H "Authorization: Bearer <TOKEN>"
curl -X GET http://localhost:8080/drivers/available -H "Authorization: Bearer <TOKEN>"

# Update a driver (full update or status-only)
curl -X PUT http://localhost:8080/drivers/1 \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"name":"Priya S.","status":"BUSY","latitude":16.52,"longitude":80.65}'

curl -X PUT "http://localhost:8080/drivers/1/status?status=AVAILABLE" \
  -H "Authorization: Bearer <TOKEN>"

# Delete a driver
curl -X DELETE http://localhost:8080/drivers/1 -H "Authorization: Bearer <TOKEN>"
```

### 3. Book a Ride (Protected)
```bash
curl -X POST http://localhost:8080/rides/book \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"fare": 200.0}'
```

### 4. Complete Ride & Pay (Protected)
```bash
curl -X POST http://localhost:8080/rides/{rideId}/complete \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"paymentSource": "VISA-4242-SECRET"}'
```

### 5. Cancel Ride & Evaluate Penalties/Rewards via Sidecar (Protected)
```bash
# Driver fault -> driver penalty + customer next-ride discount (auto-applied on next /rides/book)
curl -X POST http://localhost:8080/rides/{rideId}/cancel \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"faultBy": "DRIVER", "reason": "DRIVER_CANCELLED"}'

# Customer fault -> customer penalty + driver compensation benefit
curl -X POST http://localhost:8080/rides/{rideId}/cancel \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"faultBy": "CUSTOMER", "reason": "CUSTOMER_NO_SHOW"}'

# View customer credits, driver benefits & penalty log
curl -X GET http://localhost:8080/rides/credits -H "Authorization: Bearer <TOKEN>"
curl -X GET http://localhost:8080/rides/drivers/1/benefits -H "Authorization: Bearer <TOKEN>"
curl -X GET http://localhost:8080/rides/penalties -H "Authorization: Bearer <TOKEN>"
```

---

## 🗄 Database Configuration

- **Database Engine**: PostgreSQL 18
- **Port**: `5433`
- **Database Name**: `urbanglidesystem`
- **Username**: `postgres`
- **Password**: `root`
