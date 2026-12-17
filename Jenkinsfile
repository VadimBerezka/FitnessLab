pipeline {
    agent any
    parameters {
        choice(name: 'APP_ENV', choices: ['dev', 'test'], description: 'Select application environment')
        choice(name: 'SIMULATE_FAILURE', choices: ['false', 'true'], description: 'Set true only to verify deployment rollback')
    }
    environment {
        MAVEN_HOME = 'C:\\Apps\\apache-maven-3.9.16'
        DEPLOY_DIR = 'C:\\University\\Practice\\IPPRPO\\lab_05\\FitnessLab_Deployment'
        APP_JAR = 'fitness-lab-1.0-SNAPSHOT.jar'
    }
    stages {
        stage('Checkout and project info') {
            steps {
                bat 'call "%MAVEN_HOME%\\bin\\mvn.cmd" -version'
                bat 'java -version'
                bat 'call "%MAVEN_HOME%\\bin\\mvn.cmd" help:evaluate -Dexpression=project.groupId -q -DforceStdout'
                bat 'call "%MAVEN_HOME%\\bin\\mvn.cmd" help:evaluate -Dexpression=project.artifactId -q -DforceStdout'
            }
        }
        stage('Build') { steps { bat 'call "%MAVEN_HOME%\\bin\\mvn.cmd" clean compile' } }
        stage('Static Analysis') { steps { bat 'call "%MAVEN_HOME%\\bin\\mvn.cmd" checkstyle:check' } }
        stage('Tests') { steps { bat 'call "%MAVEN_HOME%\\bin\\mvn.cmd" test' } }
        stage('Package') { steps { bat 'call "%MAVEN_HOME%\\bin\\mvn.cmd" package -DskipTests' } }
        stage('Verify package artifact') {
            steps {
                bat '''
@echo off
if not exist "target\\%APP_JAR%" (
  echo ERROR: packaged JAR is missing: target\\%APP_JAR%
  exit /b 1
)
echo PACKAGE_ARTIFACT_OK target\\%APP_JAR%
'''
            }
        }
        stage('Backup and Deploy') {
            steps {
                bat '''
@echo off
if not exist "target\\%APP_JAR%" (echo ERROR: packaged JAR is missing & exit /b 1)
if not exist "config\\dev.properties" (echo ERROR: config\\dev.properties is missing & exit /b 1)
if not exist "config\\test.properties" (echo ERROR: config\\test.properties is missing & exit /b 1)
if not exist "config\\invalid.properties" (echo ERROR: config\\invalid.properties is missing & exit /b 1)
if not exist "%DEPLOY_DIR%" mkdir "%DEPLOY_DIR%"
if errorlevel 1 exit /b 1
if not exist "%DEPLOY_DIR%\\backup" mkdir "%DEPLOY_DIR%\\backup"
if errorlevel 1 exit /b 1
if not exist "%DEPLOY_DIR%\\config" mkdir "%DEPLOY_DIR%\\config"
if errorlevel 1 exit /b 1
if exist "%DEPLOY_DIR%\\application.jar" (
  powershell -NoProfile -Command "Copy-Item -LiteralPath $env:DEPLOY_DIR\\application.jar -Destination $env:DEPLOY_DIR\\backup\\previous-application.jar -Force -ErrorAction Stop"
  if errorlevel 1 (echo ERROR: could not back up previous JAR & exit /b 1)
  echo BACKUP_CREATED %DEPLOY_DIR%\\backup\\previous-application.jar
)
powershell -NoProfile -Command "Copy-Item -LiteralPath config\\dev.properties -Destination $env:DEPLOY_DIR\\config\\dev.properties -Force -ErrorAction Stop; Copy-Item -LiteralPath config\\test.properties -Destination $env:DEPLOY_DIR\\config\\test.properties -Force -ErrorAction Stop; Copy-Item -LiteralPath config\\invalid.properties -Destination $env:DEPLOY_DIR\\config\\invalid.properties -Force -ErrorAction Stop; Copy-Item -LiteralPath ('target\\' + $env:APP_JAR) -Destination $env:DEPLOY_DIR\\application.jar -Force -ErrorAction Stop"
if errorlevel 1 goto deployFailed
if not exist "%DEPLOY_DIR%\\application.jar" (echo ERROR: deployed JAR is missing & exit /b 1)
echo DEPLOY_OK directory=%DEPLOY_DIR% environment=%APP_ENV%
exit /b 0
:deployFailed
echo DEPLOY_FAILED; restoring the previous JAR if available
if exist "%DEPLOY_DIR%\\backup\\previous-application.jar" (
  powershell -NoProfile -Command "Copy-Item -LiteralPath $env:DEPLOY_DIR\\backup\\previous-application.jar -Destination $env:DEPLOY_DIR\\application.jar -Force -ErrorAction Stop"
  if errorlevel 1 (echo DEPLOY_ROLLBACK_FAILED & exit /b 1)
) else (
  if exist "%DEPLOY_DIR%\\application.jar" del /Q "%DEPLOY_DIR%\\application.jar"
)
exit /b 1
'''
            }
        }
        stage('Run and Verify') {
            steps {
                bat '''
@echo off
set "CONFIG_FILE=%DEPLOY_DIR%\\config\\%APP_ENV%.properties"
if /I "%SIMULATE_FAILURE%"=="true" set "CONFIG_FILE=%DEPLOY_DIR%\\config\\invalid.properties"
echo RUN_CONFIG=%CONFIG_FILE%
java -Dapp.config="%CONFIG_FILE%" -jar "%DEPLOY_DIR%\\application.jar" --once > "%DEPLOY_DIR%\\run-output.log" 2>&1
set "APP_EXIT=%ERRORLEVEL%"
type "%DEPLOY_DIR%\\run-output.log"
if not "%APP_EXIT%"=="0" goto rollback
findstr /C:"SMOKE_TEST_OK environment=%APP_ENV%" "%DEPLOY_DIR%\\run-output.log" >nul
if errorlevel 1 goto rollback
echo RUN_AND_VERIFY_OK environment=%APP_ENV%
exit /b 0
:rollback
echo RUN_AND_VERIFY_FAILED exitCode=%APP_EXIT%
if exist "%DEPLOY_DIR%\\backup\\previous-application.jar" goto restorePrevious
if exist "%DEPLOY_DIR%\\application.jar" del /Q "%DEPLOY_DIR%\\application.jar"
echo ROLLBACK_UNAVAILABLE no previous JAR existed; failed deployment removed
exit /b 1
:restorePrevious
copy /Y "%DEPLOY_DIR%\\backup\\previous-application.jar" "%DEPLOY_DIR%\\application.jar"
if errorlevel 1 (echo ROLLBACK_FAILED & exit /b 1)
echo ROLLBACK_SUCCEEDED previous JAR restored
exit /b 1
'''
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
