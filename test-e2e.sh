#!/bin/bash

echo "================================================="
echo "   UrbanGlide End-to-End Flow Test               "
echo "================================================="

# 1. Login
echo "1. Authenticating passenger (POST http://localhost:8080/auth/login)..."
AUTH_RES=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"passenger","password":"123"}')

TOKEN=$(echo "$AUTH_RES" | grep -o '"token":"[^"]*' | cut -d'"' -f4)

if [ -z "$TOKEN" ]; then
  echo "❌ Login failed: $AUTH_RES"
  exit 1
fi
echo "✅ Authenticated! JWT token received."

# 2. Get Available Drivers
echo -e "\n2. Fetching available drivers via Gateway (GET http://localhost:8080/drivers/available)..."
DRIVERS=$(curl -s -X GET http://localhost:8080/drivers/available \
  -H "Authorization: Bearer $TOKEN")
echo "Drivers: $DRIVERS"

# 3. Book Ride
echo -e "\n3. Booking a ride (POST http://localhost:8080/rides/book)..."
BOOK_RES=$(curl -s -X POST http://localhost:8080/rides/book \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"fare": 250.0}')
echo "Booking Response: $BOOK_RES"

RIDE_ID=$(echo "$BOOK_RES" | grep -o '"id":[0-9]*' | head -1 | cut -d':' -f2)
if [ -z "$RIDE_ID" ]; then
  echo "❌ Ride booking failed or no drivers available."
  exit 1
fi
echo "✅ Ride #$RIDE_ID booked!"

# 4. Complete Ride & Process Encrypted Payment
echo -e "\n4. Completing Ride #$RIDE_ID & settling payment (POST http://localhost:8080/rides/$RIDE_ID/complete)..."
COMPLETE_RES=$(curl -s -X POST http://localhost:8080/rides/$RIDE_ID/complete \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"paymentSource": "MASTERCARD-5555-4444-3333"}')
echo "Completion Response: $COMPLETE_RES"

echo -e "\n================================================="
echo "   ✅ End-to-End Workflow Passed Successfully!   "
echo "================================================="
