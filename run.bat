@echo off
title SLMS Course Auto-Adder

echo ╔══════════════════════════════════════╗
echo ║     SLMS Course Auto-Adder Bot       ║
echo ╚══════════════════════════════════════╝

:: Check Java
java -version >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Java not found. Install Java 17+ from https://adoptium.net
    pause & exit /b 1
)

:: Build if JAR doesn't exist
if not exist "target\slms-bot-1.0.0.jar" (
    echo [INFO] Building project...
    mvn package -q
    if errorlevel 1 ( echo [ERROR] Build failed. & pause & exit /b 1 )
    echo [INFO] Build successful!
)

echo [INFO] Launching GUI...
java -jar target\slms-bot-1.0.0.jar
