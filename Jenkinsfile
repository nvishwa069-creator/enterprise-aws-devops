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

        stage('Build and Test') {
            steps {
                dir('application') {
                    sh '/usr/bin/mvn clean verify'
                }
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

        stage('Docker Build') {
            steps {
                sh 'docker build -t $DOCKER_IMAGE application'
            }
        }

        stage('Docker Deploy') {
            steps {
                sh '''
                    docker rm -f $CONTAINER_NAME 2>/dev/null || true
                    docker run -d \
                      --name $CONTAINER_NAME \
                      --restart unless-stopped \
                      -p 8082:8081 \
                      $DOCKER_IMAGE
                    sleep 10
                    curl --fail http://localhost:8082/api/employees
                '''
            }
        }
    }

    post {
        success {
            echo 'SUCCESS: Build, tests, SonarQube Quality Gate and Docker deployment passed!'
        }
        failure {
            echo 'FAILED: Check the Jenkins Console Output.'
        }
    }
}
