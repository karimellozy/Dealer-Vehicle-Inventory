# Manual API Tests – Inventory Module

This guide contains curl commands to manually test all APIs. The application must be running on `http://localhost:8080`.

## Setup

Every request **requires** the `X-Tenant-Id` header (mandatory). Use `X-Role: GLOBAL_ADMIN` for admin endpoints.

```bash
# Define variables for reuse
TENANT_1="tenant-1"
TENANT_2="tenant-2"
BASE_URL="http://localhost:8080"
```

---

## 1. Dealer Endpoints

### 1.1 Create a Dealer

**POST** `/dealers`

```bash
# Create a PREMIUM dealer in tenant-1
curl -X POST http://localhost:8080/dealers \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{
    "name": "Acme Motors",
    "email": "acme@example.com",
    "subscriptionType": "PREMIUM"
  }'

# Expected response (201 Created):
# {
#   "id": "550e8400-e29b-41d4-a716-446655440000",
#   "name": "Acme Motors",
#   "email": "acme@example.com",
#   "subscriptionType": "PREMIUM"
# }
```

Create more dealers for testing:

```bash
# Create a STANDARD dealer
curl -X POST http://localhost:8080/dealers \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{"name": "Standard Auto", "email": "standard@example.com", "subscriptionType": "STANDARD"}'

# Create a BASIC dealer in tenant-2 (different tenant)
curl -X POST http://localhost:8080/dealers \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-2" \
  -d '{"name": "Basic Cars", "email": "basic@example.com", "subscriptionType": "BASIC"}'
```

### 1.2 Get Dealer by ID

**GET** `/dealers/{id}`

```bash
# Get dealer (replace {id} with actual dealer ID from create response)
curl -X GET http://localhost:8080/dealers/550e8400-e29b-41d4-a716-446655440000 \
  -H "X-Tenant-Id: tenant-1"

# Expected: 200 OK with dealer data
```

**Error case – Cross-tenant access:**

```bash
# Try to access tenant-1 dealer from tenant-2 → should get 403
curl -X GET http://localhost:8080/dealers/550e8400-e29b-41d4-a716-446655440000 \
  -H "X-Tenant-Id: tenant-2"

# Expected: 403 Forbidden
```

### 1.3 List Dealers (Paginated)

**GET** `/dealers`

```bash
# List all dealers for tenant-1 (default: page=0, size=20)
curl -X GET http://localhost:8080/dealers \
  -H "X-Tenant-Id: tenant-1"

# Expected: 200 OK with paginated list
# {
#   "content": [...],
#   "pageable": {...},
#   "totalElements": 2,
#   "totalPages": 1
# }
```

**With pagination:**

```bash
# Get page 0 with size 5
curl -X GET "http://localhost:8080/dealers?page=0&size=5" \
  -H "X-Tenant-Id: tenant-1"

# Sort by name ascending
curl -X GET "http://localhost:8080/dealers?sort=name,asc" \
  -H "X-Tenant-Id: tenant-1"

# Sort by subscription type descending
curl -X GET "http://localhost:8080/dealers?sort=subscriptionType,desc" \
  -H "X-Tenant-Id: tenant-1"
```

**Verify tenant isolation:**

```bash
# List dealers for tenant-1 → should see 2+ dealers
curl -X GET http://localhost:8080/dealers \
  -H "X-Tenant-Id: tenant-1"

# List dealers for tenant-2 → should see only 1 (Basic Cars)
curl -X GET http://localhost:8080/dealers \
  -H "X-Tenant-Id: tenant-2"
```

### 1.4 Update Dealer (PATCH)

**PATCH** `/dealers/{id}`

```bash
# Partial update - change subscription type only
curl -X PATCH http://localhost:8080/dealers/550e8400-e29b-41d4-a716-446655440000 \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{"subscriptionType": "BASIC"}'

# Expected: 200 OK with updated dealer

# Update name only
curl -X PATCH http://localhost:8080/dealers/550e8400-e29b-41d4-a716-446655440000 \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{"name": "Updated Acme Motors"}'
```

### 1.5 Delete Dealer

**DELETE** `/dealers/{id}`

```bash
# Delete a dealer (replace with actual ID)
curl -X DELETE http://localhost:8080/dealers/550e8400-e29b-41d4-a716-446655440000 \
  -H "X-Tenant-Id: tenant-1"

# Expected: 204 No Content

# Try to get deleted dealer → should return 404
curl -X GET http://localhost:8080/dealers/550e8400-e29b-41d4-a716-446655440000 \
  -H "X-Tenant-Id: tenant-1"

# Expected: 404 Not Found
```

---

## 2. Vehicle Endpoints

Before testing vehicles, **create dealers first** and save their IDs.

```bash
# Create dealers and capture IDs (save these for vehicle creation)
DEALER_PREMIUM=$(curl -s -X POST http://localhost:8080/dealers \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{"name": "Premium Dealer", "email": "premium@example.com", "subscriptionType": "PREMIUM"}' \
  | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)

DEALER_STANDARD=$(curl -s -X POST http://localhost:8080/dealers \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{"name": "Standard Dealer", "email": "standard@example.com", "subscriptionType": "STANDARD"}' \
  | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)

echo "Premium Dealer ID: $DEALER_PREMIUM"
echo "Standard Dealer ID: $DEALER_STANDARD"
```

### 2.1 Create a Vehicle

**POST** `/vehicles`

```bash
# Create a vehicle for the PREMIUM dealer
curl -X POST http://localhost:8080/vehicles \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{
    "dealerId": "550e8400-e29b-41d4-a716-446655440001",
    "model": "Toyota Camry 2024",
    "price": 25000.00,
    "status": "ACTIVE"
  }'

# Expected: 201 Created with vehicle data
```

Create multiple vehicles:

```bash
# Create a SOLD vehicle
curl -X POST http://localhost:8080/vehicles \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{
    "dealerId": "550e8400-e29b-41d4-a716-446655440001",
    "model": "Honda Civic 2023",
    "price": 22000.00,
    "status": "SOLD"
  }'

# Create an ARCHIVED vehicle
curl -X POST http://localhost:8080/vehicles \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{
    "dealerId": "550e8400-e29b-41d4-a716-446655440001",
    "model": "Ford Focus 2020",
    "price": 18000.00,
    "status": "ARCHIVED"
  }'

# Create vehicle for STANDARD dealer
curl -X POST http://localhost:8080/vehicles \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{
    "dealerId": "550e8400-e29b-41d4-a716-446655440002",
    "model": "Chevrolet Malibu 2023",
    "price": 21000.00,
    "status": "ACTIVE"
  }'
```

### 2.2 Get Vehicle by ID

**GET** `/vehicles/{id}`

```bash
# Get vehicle
curl -X GET http://localhost:8080/vehicles/550e8400-e29b-41d4-a716-446655440010 \
  -H "X-Tenant-Id: tenant-1"

# Expected: 200 OK with vehicle data

# Try cross-tenant access → should get 403
curl -X GET http://localhost:8080/vehicles/550e8400-e29b-41d4-a716-446655440010 \
  -H "X-Tenant-Id: tenant-2"

# Expected: 403 Forbidden
```

### 2.3 List Vehicles (Paginated & Filtered)

**GET** `/vehicles`

```bash
# List all vehicles for tenant-1
curl -X GET http://localhost:8080/vehicles \
  -H "X-Tenant-Id: tenant-1"

# Expected: 200 OK with all vehicles
```

**Filter by model:**

```bash
curl -X GET "http://localhost:8080/vehicles?model=Toyota" \
  -H "X-Tenant-Id: tenant-1"
```

**Filter by status:**

```bash
# Only ACTIVE vehicles
curl -X GET "http://localhost:8080/vehicles?status=ACTIVE" \
  -H "X-Tenant-Id: tenant-1"

# Only SOLD vehicles
curl -X GET "http://localhost:8080/vehicles?status=SOLD" \
  -H "X-Tenant-Id: tenant-1"

# Only ARCHIVED vehicles
curl -X GET "http://localhost:8080/vehicles?status=ARCHIVED" \
  -H "X-Tenant-Id: tenant-1"
```

**Filter by price range:**

```bash
# Vehicles between $20,000 and $25,000
curl -X GET "http://localhost:8080/vehicles?priceMin=20000&priceMax=25000" \
  -H "X-Tenant-Id: tenant-1"

# Vehicles cheaper than $22,000
curl -X GET "http://localhost:8080/vehicles?priceMax=22000" \
  -H "X-Tenant-Id: tenant-1"

# Vehicles more expensive than $20,000
curl -X GET "http://localhost:8080/vehicles?priceMin=20000" \
  -H "X-Tenant-Id: tenant-1"
```

**Filter by dealer subscription type:**

```bash
# Vehicles from PREMIUM subscription dealers only
curl -X GET "http://localhost:8080/vehicles?subscription=PREMIUM" \
  -H "X-Tenant-Id: tenant-1"

# Vehicles from STANDARD dealers
curl -X GET "http://localhost:8080/vehicles?subscription=STANDARD" \
  -H "X-Tenant-Id: tenant-1"

# Vehicles from BASIC dealers
curl -X GET "http://localhost:8080/vehicles?subscription=BASIC" \
  -H "X-Tenant-Id: tenant-1"
```

**Combined filters & pagination:**

```bash
# ACTIVE vehicles from PREMIUM dealers, paginated
curl -X GET "http://localhost:8080/vehicles?status=ACTIVE&subscription=PREMIUM&page=0&size=10" \
  -H "X-Tenant-Id: tenant-1"

# Expensive ACTIVE vehicles, sorted by price descending
curl -X GET "http://localhost:8080/vehicles?status=ACTIVE&priceMin=20000&sort=price,desc" \
  -H "X-Tenant-Id: tenant-1"
```

### 2.4 Update Vehicle (PATCH)

**PATCH** `/vehicles/{id}`

```bash
# Update vehicle status to SOLD
curl -X PATCH http://localhost:8080/vehicles/550e8400-e29b-41d4-a716-446655440010 \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{"status": "SOLD"}'

# Update price
curl -X PATCH http://localhost:8080/vehicles/550e8400-e29b-41d4-a716-446655440010 \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{"price": 24500.00}'

# Update model
curl -X PATCH http://localhost:8080/vehicles/550e8400-e29b-41d4-a716-446655440010 \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{"model": "Toyota Camry XLE 2024"}'
```

### 2.5 Delete Vehicle

**DELETE** `/vehicles/{id}`

```bash
# Delete a vehicle
curl -X DELETE http://localhost:8080/vehicles/550e8400-e29b-41d4-a716-446655440010 \
  -H "X-Tenant-Id: tenant-1"

# Expected: 204 No Content

# Verify it's deleted → should return 404
curl -X GET http://localhost:8080/vehicles/550e8400-e29b-41d4-a716-446655440010 \
  -H "X-Tenant-Id: tenant-1"

# Expected: 404 Not Found
```

---

## 3. Admin Endpoints

Admin endpoints require **`X-Role: GLOBAL_ADMIN`** header.

### 3.1 Count Dealers by Subscription (Cross-Tenant)

**GET** `/admin/dealers/countBySubscription`

This endpoint returns counts **across all tenants**, not per-tenant.

```bash
# Count dealers grouped by subscription type (requires GLOBAL_ADMIN role)
curl -X GET http://localhost:8080/admin/dealers/countBySubscription \
  -H "X-Tenant-Id: tenant-1" \
  -H "X-Role: GLOBAL_ADMIN"

# Expected: 200 OK with cross-tenant counts
# {
#   "PREMIUM": 3,
#   "STANDARD": 2,
#   "BASIC": 1
# }
```

**Error case – Missing GLOBAL_ADMIN role:**

```bash
# Try to access admin endpoint as regular USER → should get 403
curl -X GET http://localhost:8080/admin/dealers/countBySubscription \
  -H "X-Tenant-Id: tenant-1"

# Expected: 403 Forbidden
```

---

## 4. Error Cases & Edge Cases

### 4.1 Missing X-Tenant-Id Header

```bash
# Request without X-Tenant-Id → should return 400
curl -X GET http://localhost:8080/dealers

# Expected: 400 Bad Request
# {
#   "error": "Missing required header: X-Tenant-Id"
# }
```

### 4.2 Invalid Request Data

```bash
# Create dealer with missing required fields
curl -X POST http://localhost:8080/dealers \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{"name": "Missing Email"}'

# Expected: 400 Bad Request (validation error)

# Create vehicle with invalid subscription in filter
curl -X GET "http://localhost:8080/vehicles?subscription=INVALID" \
  -H "X-Tenant-Id: tenant-1"

# Expected: 400 Bad Request or empty result
```

### 4.3 Resource Not Found

```bash
# Get non-existent dealer
curl -X GET http://localhost:8080/dealers/00000000-0000-0000-0000-000000000000 \
  -H "X-Tenant-Id: tenant-1"

# Expected: 404 Not Found
```

### 4.4 Tenant Isolation

```bash
# Create dealer in tenant-1
DEALER_ID=$(curl -s -X POST http://localhost:8080/dealers \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{"name": "T1 Dealer", "email": "t1@example.com", "subscriptionType": "PREMIUM"}' \
  | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)

# Try to access it from tenant-2 → should get 403
curl -X GET http://localhost:8080/dealers/$DEALER_ID \
  -H "X-Tenant-Id: tenant-2"

# Expected: 403 Forbidden (CrossTenantAccessException)

# Try to update it from tenant-2 → should get 403
curl -X PATCH http://localhost:8080/dealers/$DEALER_ID \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-2" \
  -d '{"name": "Hacked"}'

# Expected: 403 Forbidden

# Try to delete it from tenant-2 → should get 403
curl -X DELETE http://localhost:8080/dealers/$DEALER_ID \
  -H "X-Tenant-Id: tenant-2"

# Expected: 403 Forbidden
```

---

## 5. Complete Test Scenario

Run this sequence to test the entire workflow:

```bash
#!/bin/bash

echo "=== 1. Create dealers in tenant-1 ==="
PREMIUM=$(curl -s -X POST http://localhost:8080/dealers \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{"name": "Premium Motors", "email": "premium@example.com", "subscriptionType": "PREMIUM"}' \
  | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)
echo "Premium Dealer: $PREMIUM"

STANDARD=$(curl -s -X POST http://localhost:8080/dealers \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{"name": "Standard Motors", "email": "standard@example.com", "subscriptionType": "STANDARD"}' \
  | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)
echo "Standard Dealer: $STANDARD"

echo -e "\n=== 2. Create vehicles in tenant-1 ==="
VEHICLE1=$(curl -s -X POST http://localhost:8080/vehicles \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d "{\"dealerId\": \"$PREMIUM\", \"model\": \"Tesla Model 3\", \"price\": 45000, \"status\": \"ACTIVE\"}" \
  | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)
echo "Vehicle 1: $VEHICLE1"

echo -e "\n=== 3. List all dealers for tenant-1 ==="
curl -s -X GET http://localhost:8080/dealers -H "X-Tenant-Id: tenant-1" | jq .

echo -e "\n=== 4. List vehicles filtered by PREMIUM subscription ==="
curl -s -X GET "http://localhost:8080/vehicles?subscription=PREMIUM" \
  -H "X-Tenant-Id: tenant-1" | jq .

echo -e "\n=== 5. Update vehicle status to SOLD ==="
curl -s -X PATCH http://localhost:8080/vehicles/$VEHICLE1 \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -d '{"status": "SOLD"}' | jq .

echo -e "\n=== 6. Admin count by subscription (cross-tenant) ==="
curl -s -X GET http://localhost:8080/admin/dealers/countBySubscription \
  -H "X-Tenant-Id: tenant-1" \
  -H "X-Role: GLOBAL_ADMIN" | jq .

echo -e "\n=== 7. Test tenant isolation - try to access tenant-1 dealer from tenant-2 ==="
curl -s -X GET http://localhost:8080/dealers/$PREMIUM \
  -H "X-Tenant-Id: tenant-2" | jq .

echo -e "\n=== Test Complete ==="
```

---

## 6. Using the H2 Console

Verify data directly in the database:

1. Open http://localhost:8080/h2-console in browser
2. JDBC URL: `jdbc:h2:mem:inventorydb`
3. Run queries:

```sql
-- View all dealers
SELECT * FROM dealers;

-- View all vehicles
SELECT * FROM vehicles;

-- Check tenant isolation
SELECT * FROM dealers WHERE tenant_id = 'tenant-1';
SELECT * FROM dealers WHERE tenant_id = 'tenant-2';

-- Count vehicles by status
SELECT status, COUNT(*) FROM vehicles GROUP BY status;
```

---

## 7. Notes

- All timestamps use ISO 8601 format in responses
- UUIDs are generated automatically
- Pagination defaults: `page=0`, `size=20`
- H2 database resets when the application restarts (no data persistence)
- For pretty-printed JSON responses, pipe to `jq` (requires jq installation)


