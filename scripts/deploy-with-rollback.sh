#!/usr/bin/env bash
set -Eeuo pipefail

images=(
  employee-api:1.0.0
  enterprise-aws-devops-pipeline-user-service:latest
  enterprise-aws-devops-pipeline-product-service:latest
  enterprise-aws-devops-pipeline-order-service:latest
)

echo "========== SAVING PREVIOUS WORKING IMAGES =========="
for image in "${images[@]}"; do
    docker image inspect "$image" >/dev/null
    docker tag "$image" "${image%:*}:rollback"
    echo "Saved: $image"
done

rollback() {
    status=$?
    trap - ERR
    echo "========== DEPLOYMENT FAILED: STARTING ROLLBACK =========="
    docker rm -f enterprise-employee-api user-service product-service order-service 2>/dev/null || true

    docker run -d --name enterprise-employee-api --restart unless-stopped -p 8082:8081 employee-api:rollback || true
    docker run -d --name user-service --restart unless-stopped -p 8083:8083 enterprise-aws-devops-pipeline-user-service:rollback || true
    docker run -d --name product-service --restart unless-stopped -p 8084:8084 enterprise-aws-devops-pipeline-product-service:rollback || true
    docker run -d --name order-service --restart unless-stopped -p 8085:8085 enterprise-aws-devops-pipeline-order-service:rollback || true

    echo "Rollback attempted. Previous image versions have been restored where possible."
    exit "$status"
}

trap rollback ERR

echo "========== BUILDING AND DEPLOYING =========="
docker build -t employee-api:1.0.0 application
docker compose up -d --build user-service product-service order-service

docker rm -f enterprise-employee-api 2>/dev/null || true
docker run -d --name enterprise-employee-api --restart unless-stopped -p 8082:8081 employee-api:1.0.0

echo "========== CHECKING SERVICE HEALTH =========="
for port in 8082 8083 8084 8085; do
    healthy=0
    for attempt in $(seq 1 30); do
        if curl --silent --fail "http://localhost:$port/actuator/health" | grep -q '"status":"UP"'; then
            echo "Port $port HEALTHY"
            healthy=1
            break
        fi
        sleep 3
    done
    if [ "$healthy" -ne 1 ]; then
        echo "Health check failed on port $port"
        false
    fi
done

echo "========== TESTING ALL APIs =========="
curl --fail http://localhost:8082/api/employees
curl --fail http://localhost:8083/api/users
curl --fail http://localhost:8084/api/products
curl --fail http://localhost:8085/api/orders

trap - ERR
echo "DEPLOYMENT SUCCESSFUL. No rollback required."
