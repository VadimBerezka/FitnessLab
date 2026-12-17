pipeline {
    agent any
    parameters {
        choice(name: 'APP_ENV', choices: ['dev', 'test'], description: 'Select application environment')
    }
    environment {
        MAVEN_HOME = 'C:\\Apps\\apache-maven-3.9.16'
    }
    stages {
        stage('Checkout and project info') {
            steps {
                bat 'call "%MAVEN_HOME%\\bin\\mvn.cmd" -version'
                bat 'call "%MAVEN_HOME%\\bin\\mvn.cmd" help:evaluate -Dexpression=project.groupId -q -DforceStdout'
                bat 'call "%MAVEN_HOME%\\bin\\mvn.cmd" help:evaluate -Dexpression=project.artifactId -q -DforceStdout'
            }
        }
        stage('Build') { steps { bat 'call "%MAVEN_HOME%\\bin\\mvn.cmd" clean compile' } }
        stage('Static Analysis') { steps { bat 'call "%MAVEN_HOME%\\bin\\mvn.cmd" checkstyle:check' } }
        stage('Tests') { steps { bat 'call "%MAVEN_HOME%\\bin\\mvn.cmd" test' } }
        stage('Package') { steps { bat 'call "%MAVEN_HOME%\\bin\\mvn.cmd" package -DskipTests' } }
        stage('Validate selected config and secret') {
            steps {
                withCredentials([string(credentialsId: 'fitness-test-secret', variable: 'FITNESS_ADMIN_SECRET')]) {
                    bat 'call "%MAVEN_HOME%\\bin\\mvn.cmd" -q exec:java -Dexec.mainClass=com.fitness.config.ConfigCheck -Dexec.args="config/%APP_ENV%.properties"'
                }
            }
        }
        stage('Reject invalid config as expected') {
            steps {
                bat 'call "%MAVEN_HOME%\\bin\\mvn.cmd" -q exec:java -Dexec.mainClass=com.fitness.config.ConfigCheck -Dexec.args="config/invalid.properties --expect-invalid"'
            }
        }
        stage('Show selected environment behavior') {
            steps {
                bat 'java -jar target/fitness-lab-1.0-SNAPSHOT.jar config/%APP_ENV%.properties --once'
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
