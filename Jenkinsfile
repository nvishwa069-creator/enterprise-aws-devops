pipeline {
    agent any

    environment {
        SONAR_PROJECT_KEY = 'enterprise-employee-api'
        DOCKER_IMAGE = 'employee-api:1.0.0'
        CONTAINER_NAME = 'enterprise-employee-api'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build and Test All Services') {
            steps {
                sh '''
                    set -e
                    for service in application services/user-service services/product-service services/order-service; do
                        echo "========== BUILDING $service =========="
                        cd "$WORKSPACE/$service"
                        /usr/bin/mvn clean verify
                    done
                '''
            }
        }

        stage('SonarQube Analysis') {
            steps {
                withSonarQubeEnv('SonarQube-Server') {
                    dir('application') {
                        sh '''
                            /usr/bin/mvn org.sonarsource.scanner.maven:sonar-maven-plugin:5.5.0.6356:sonar \
                            -Dsonar.projectKey=$SONAR_PROJECT_KEY \
                            -Dsonar.projectName=Enterprise-Employee-API
                        '''
                    }
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Docker Build and Deploy') {
            steps {
                sh '''
                    set -e
                    docker build -t $DOCKER_IMAGE application
                    docker compose up -d --build user-service product-service order-service
                    docker rm -f $CONTAINER_NAME 2>/dev/null || true
                    docker run -d --name $CONTAINER_NAME --restart unless-stopped -p 8082:8081 $DOCKER_IMAGE
                    echo "Waiting for all four services to become healthy..."
                    for port in 8082 8083 8084 8085; do
                        healthy=0
                        for attempt in $(seq 1 30); do
                            if curl --silent --fail http://localhost:$port/actuator/health | grep -q '"status":"UP"'; then
                                echo "Port $port is HEALTHY"
                                healthy=1
                                break
                            fi
                            echo "Waiting for port $port (attempt $attempt/30)..."
                            sleep 3
                        done
                        if [ "$healthy" -ne 1 ]; then
                            echo "ERROR: Port $port did not become healthy"
                            exit 1
                        fi
                    done
                    echo "========== API TESTS =========="
                    curl --fail http://localhost:8082/api/employees
                    curl --fail http://localhost:8083/api/users
                    curl --fail http://localhost:8084/api/products
                    curl --fail http://localhost:8085/api/orders
                '''
            }
        }

        stage('Trivy Security Scan') {
            steps {
                sh '''
                    set -e
                    for image in employee-api:1.0.0 enterprise-aws-devops-pipeline-user-service:latest enterprise-aws-devops-pipeline-product-service:latest enterprise-aws-devops-pipeline-order-service:latest; do
                        echo "========== TRIVY REPORT: $image =========="
                        trivy image --scanners vuln --severity HIGH,CRITICAL --exit-code 0 "$image"
                    done
                '''
            }
        }

    }

    post {
        success {
            echo 'SUCCESS: All four services built, tested, analyzed and deployed!'
        }
        failure {
            echo 'FAILED: Check the Jenkins Console Output.'
        }
    }
}
