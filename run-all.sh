
#!/bin/bash

# paraShop - Start all Spring Boot microservices

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LOG_DIR="$ROOT_DIR/logs"

mkdir -p "$LOG_DIR"

# Services in startup order
SERVICES=(
    "config-service"
    "discovery-service"
    "gateway-service"
    "customer-service"
    "product-service"
    "inventory-service"
    "notification-service"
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

echo "======================================"
echo "       PARASHOP MICROSERVICES"
echo "======================================"

for SERVICE in "${SERVICES[@]}"; do

    SERVICE_DIR="$ROOT_DIR/$SERVICE"

    if [ ! -d "$SERVICE_DIR" ]; then
        echo "WARNING: $SERVICE directory not found. Skipping."
        continue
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

    echo "$SERVICE started (PID: ${PIDS[-1]})"

    # Give infrastructure services time to initialize
    sleep 2

done

echo ""
echo "======================================"
echo "All services have been launched!"
echo "Logs directory: $LOG_DIR"
echo "Press CTRL+C to stop."
echo "======================================"

wait
