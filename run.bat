@echo off
REM ============================================
REM Accounts Receivable System - Run API Script
REM ============================================

echo Setting up environment...
set JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.9.10-hotspot
set PATH=C:\Gradle\gradle-8.12\bin;%PATH%

echo.
echo Checking Java version...
java -version

echo.
echo ============================================
echo   Starting AR System API Server
echo   http://localhost:8080
echo ============================================
echo.

gradle runApi --console=plain

pause
