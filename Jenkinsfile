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

        stage('Docker Build and Deploy with Rollback') {
            steps {
                sh 'bash scripts/deploy-with-rollback.sh'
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
