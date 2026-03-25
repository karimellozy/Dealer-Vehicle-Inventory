# Dealer & Vehicle Inventory Module

Multi-tenant modular monolith inventory module built with Spring Boot 3.2, JPA, and H2.

## Architecture

```
com.inventory
├── controller/          REST controllers (Dealer, Vehicle, Admin)
├── service/             Business logic layer
├── repository/          Spring Data JPA repositories
├── domain/
│   ├── entity/          JPA entities (Dealer, Vehicle)
│   └── enums/           SubscriptionType, VehicleStatus, Role
├── dto/                 Request/response DTOs with Bean Validation
├── config/              Application configuration
└── infrastructure/
    ├── tenant/          TenantContext (ThreadLocal) + TenantFilter (servlet filter)
    └── exception/       Custom exceptions + GlobalExceptionHandler
```

## Running

```bash
./mvnw.cmd spring-boot:run      # Windows
./mvnw spring-boot:run           # Linux/macOS
```

The application starts on **http://localhost:8080**.  
H2 console: http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:mem:inventorydb`)

## Multi-Tenancy

Every request **must** include the `X-Tenant-Id` header. Omitting it returns `400 Bad Request`.

An optional `X-Role` header controls authorization:
- `USER` (default) — standard tenant-scoped access
- `GLOBAL_ADMIN` — required for admin endpoints

All data operations are automatically scoped to the caller's tenant. Attempting to access
a resource belonging to a different tenant returns `403 Forbidden`.

## API Endpoints

### Dealers

| Method | Path             | Description                  |
|--------|------------------|------------------------------|
| POST   | `/dealers`       | Create a dealer              |
| GET    | `/dealers/{id}`  | Get dealer by ID             |
| GET    | `/dealers`       | List dealers (paginated)     |
| PATCH  | `/dealers/{id}`  | Partial update               |
| DELETE | `/dealers/{id}`  | Delete a dealer              |

### Vehicles

| Method | Path              | Description                              |
|--------|-------------------|------------------------------------------|
| POST   | `/vehicles`       | Create a vehicle                         |
| GET    | `/vehicles/{id}`  | Get vehicle by ID                        |
| GET    | `/vehicles`       | List vehicles (filtered, paginated)      |
| PATCH  | `/vehicles/{id}`  | Partial update                           |
| DELETE | `/vehicles/{id}`  | Delete a vehicle                         |

**Vehicle query filters** (all optional):  
`model`, `status`, `priceMin`, `priceMax`, `subscription`

`GET /vehicles?subscription=PREMIUM` returns vehicles whose dealer has `subscriptionType=PREMIUM`,
scoped to the caller's tenant.

### Admin

| Method | Path                              | Description                          |
|--------|-----------------------------------|--------------------------------------|
| GET    | `/admin/dealers/countBySubscription` | Count dealers grouped by subscription |

**Requires** `X-Role: GLOBAL_ADMIN`.

> **Note:** The count is **overall (cross-tenant)**, not per-tenant. It aggregates
> all dealers across every tenant in the system.

### Pagination & Sorting

All list endpoints support Spring Data pagination parameters:
- `page` — zero-based page index (default: 0)
- `size` — page size (default: 20)
- `sort` — e.g. `sort=name,asc` or `sort=price,desc`

## Example Requests

```bash
# Create a dealer
curl -X POST http://localhost:8080/dealers \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{"name":"Acme Motors","email":"acme@example.com","subscriptionType":"PREMIUM"}'

# List vehicles for PREMIUM dealers only
curl http://localhost:8080/vehicles?subscription=PREMIUM \
  -H "X-Tenant-Id: tenant-1"

# Admin count (requires GLOBAL_ADMIN)
curl http://localhost:8080/admin/dealers/countBySubscription \
  -H "X-Tenant-Id: tenant-1" \
  -H "X-Role: GLOBAL_ADMIN"

# Missing tenant header → 400
curl http://localhost:8080/dealers
```
