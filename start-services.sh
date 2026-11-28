#!/bin/bash

# Base directory
BASE_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LOG_DIR="$BASE_DIR/logs"
mkdir -p "$LOG_DIR"

echo "================================================="
echo "   Starting UrbanGlide Microservices Suite       "
echo "================================================="

# Check PostgreSQL connection
if ! PGPASSWORD=root /opt/homebrew/opt/postgresql@18/bin/psql -h localhost -p 5433 -U postgres -d urbanglidesystem -c "SELECT 1;" > /dev/null 2>&1; then
    echo "⚠️  Warning: PostgreSQL not responding on port 5433 for database 'urbanglidesystem'."
    echo "Attempting to create database 'urbanglidesystem' if missing..."
    PGPASSWORD=root /opt/homebrew/opt/postgresql@18/bin/psql -h localhost -p 5433 -U postgres -c "CREATE DATABASE urbanglidesystem;" > /dev/null 2>&1 || true
fi

# Function to start a service if not already running on port
start_service() {
    local name=$1
    local dir=$2
    local port=$3
    local log="$LOG_DIR/$name.log"

    if lsof -i :$port -sTCP:LISTEN > /dev/null 2>&1; then
        echo "✅ [$name] is already running on port $port."
    else
        echo "🚀 Starting [$name] on port $port..."
        cd "$BASE_DIR/$dir" || exit 1
        nohup ./mvnw spring-boot:run > "$log" 2>&1 &
        echo "   PID: $! (Logs: logs/$name.log)"
    fi
}

# 1. Eureka Server (Must start first)
start_service "eureka-server" "eureka-server" 8761

echo "Waiting for Eureka Server to become available..."
for i in {1..30}; do
    if curl -s http://localhost:8761/eureka/apps > /dev/null 2>&1; then
        echo "✅ Eureka Server is ready!"
        break
    fi
    sleep 1
done

# 2. Start all other microservices
start_service "api-gateway" "api-gateway" 8080
start_service "auth-service" "auth-service" 8081
start_service "driver-service" "driver-service" 8082
start_service "ride-service" "ride-service" 8083
start_service "payment-service" "payment-service" 8084

# 3. Start Penalty & Reward Sidecar (companion to Ride Service)
if lsof -i :8093 -sTCP:LISTEN > /dev/null 2>&1; then
    echo "✅ [penalty-sidecar] is already running on port 8093."
else
    echo "🚀 Starting [penalty-sidecar] on port 8093..."
    nohup python3 "$BASE_DIR/ride-service/penalty-sidecar/server.py" > "$LOG_DIR/penalty-sidecar.log" 2>&1 &
    echo "   PID: $! (Logs: logs/penalty-sidecar.log)"
fi

echo "================================================="
echo "All services initiated. Check status with ./status.sh"
echo "Eureka Dashboard: http://localhost:8761"
echo "API Gateway:     http://localhost:8080"
echo "================================================="
