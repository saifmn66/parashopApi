
#!/bin/bash

# ParaShop - Start all Spring Boot microservices

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LOG_DIR="$ROOT_DIR/logs"

mkdir -p "$LOG_DIR"

SERVICES=(
    "config-service"
    "discovery-service"
    "gateway-service"
    "customer-service"
    "product-service"
    "inventory-service"
    "notification-service"
    "rental-service"
)

PIDS=()

cleanup() {
    echo ""
    echo "Stopping all microservices..."

    for PID in "${PIDS[@]}"; do
        kill "$PID" 2>/dev/null
    done

    echo "All services stopped."
    exit 0
}

trap cleanup INT TERM

start_service() {
    local SERVICE="$1"
    local SERVICE_DIR="$ROOT_DIR/$SERVICE"

    if [ ! -d "$SERVICE_DIR" ]; then
        echo "WARNING: $SERVICE directory not found. Skipping."
        return 1
    fi

    echo ""
    echo "Starting $SERVICE..."

    (
        cd "$SERVICE_DIR" || exit 1

        if [ -x "./mvnw" ]; then
            exec ./mvnw spring-boot:run
        elif [ -f "pom.xml" ]; then
            exec mvn spring-boot:run
        else
            echo "No Maven project found in $SERVICE"
            exit 1
        fi
    ) > "$LOG_DIR/$SERVICE.log" 2>&1 &

    PIDS+=($!)

    echo "$SERVICE launched (PID: ${PIDS[-1]})"
}

wait_for_service() {
    local NAME="$1"
    local URL="$2"
    local MAX_ATTEMPTS=60

    echo "Waiting for $NAME..."

    for ((i=1; i<=MAX_ATTEMPTS; i++)); do
        if curl -fsS "$URL" >/dev/null 2>&1; then
            echo "$NAME is ready!"
            return 0
        fi

        sleep 2
    done

    echo "WARNING: $NAME did not become ready."
    echo "Check: $LOG_DIR/$NAME.log"
    return 1
}

echo "======================================"
echo "       PARASHOP MICROSERVICES"
echo "======================================"

# 1. Config Server
start_service "config-service"
wait_for_service "config-service" "http://localhost:8888/actuator/health" || exit 1

# 2. Eureka Server
start_service "discovery-service"
wait_for_service "discovery-service" "http://localhost:8761/actuator/health" || exit 1

# 3. Gateway
start_service "gateway-service"

# 4. Customer Service
start_service "customer-service"

# 5. Product Service
start_service "product-service"

# 6. Inventory Service
start_service "inventory-service"

# 7. Notification Service
start_service "notification-service"

# 8. Rental Service
start_service "rental-service"

echo ""
echo "======================================"
echo "All services launched!"
echo "Logs directory: $LOG_DIR"
echo "Press CTRL+C to stop."
echo "======================================"

wait
