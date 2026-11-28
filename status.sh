#!/bin/bash

echo "================================================="
echo "   UrbanGlide Microservices Status               "
echo "================================================="

PORTS=(8761 8080 8081 8082 8083 8093 8084)
NAMES=("Eureka-Server" "API-Gateway" "Auth-Service" "Driver-Service" "Ride-Service" "Penalty-Sidecar" "Payment-Service")

for i in "${!PORTS[@]}"; do
    port="${PORTS[$i]}"
    name="${NAMES[$i]}"
    pid=$(lsof -t -i :"$port" -sTCP:LISTEN 2>/dev/null)
    if [ -n "$pid" ]; then
        echo -e "🟢 \033[1;32m$name\033[0m: RUNNING on port $port (PID: $pid)"
    else
        echo -e "🔴 \033[1;31m$name\033[0m: STOPPED (port $port)"
    fi
done

echo ""
echo "--- Eureka Discovery Registrations ---"
APPS=$(curl -s -H "Accept: application/json" http://localhost:8761/eureka/apps 2>/dev/null)
if [ -n "$APPS" ]; then
    echo "$APPS" | grep -o '"name":"[^"]*"' | tr '[:lower:]' '[:upper:]' | sort -u || echo "No apps found."
else
    echo "Eureka Server unreachable."
fi
echo "================================================="
