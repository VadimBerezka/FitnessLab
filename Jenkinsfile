pipeline {
    agent any
    parameters {
        choice(name: 'APP_ENV', choices: ['dev', 'test'], description: 'Конфигурация приложения')
    }
    stages {
        stage('Checkout and project info') {
            steps {
                bat 'mvn -version'
                bat 'mvn help:evaluate -Dexpression=project.groupId -q -DforceStdout'
                bat 'mvn help:evaluate -Dexpression=project.artifactId -q -DforceStdout'
            }
        }
        stage('Build') { steps { bat 'mvn clean compile' } }
        stage('Static Analysis') { steps { bat 'mvn checkstyle:check' } }
        stage('Tests') { steps { bat 'mvn test' } }
        stage('Package') { steps { bat 'mvn package -DskipTests' } }
        stage('Validate selected config and secret') {
            steps {
                withCredentials([string(credentialsId: 'fitness-test-secret', variable: 'FITNESS_ADMIN_SECRET')]) {
                    bat 'mvn -q exec:java -Dexec.mainClass=com.fitness.config.ConfigCheck -Dexec.args="config/%APP_ENV%.properties"'
                }
            }
        }
    }
    post {
        always {
            junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml'
            archiveArtifacts allowEmptyArchive: true, artifacts: 'target/*.jar'
        }
    }
}
