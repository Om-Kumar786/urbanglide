#!/bin/bash

echo "================================================="
echo "   Stopping UrbanGlide Microservices Suite       "
echo "================================================="

PORTS=(8080 8081 8082 8083 8093 8084 8761)
NAMES=("API-Gateway" "Auth-Service" "Driver-Service" "Ride-Service" "Penalty-Sidecar" "Payment-Service" "Eureka-Server")

for i in "${!PORTS[@]}"; do
    port="${PORTS[$i]}"
    name="${NAMES[$i]}"
    pid=$(lsof -t -i :"$port" -sTCP:LISTEN 2>/dev/null)
    if [ -n "$pid" ]; then
        echo "🛑 Stopping $name (port $port, PID $pid)..."
        kill -15 "$pid" 2>/dev/null || kill -9 "$pid" 2>/dev/null
    else
        echo "⚪ $name on port $port is not running."
    fi
done

echo "================================================="
echo "All microservices stopped."
echo "================================================="
