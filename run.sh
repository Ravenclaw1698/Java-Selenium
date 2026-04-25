#!/bin/bash
echo "╔══════════════════════════════════════╗"
echo "║     SLMS Course Auto-Adder Bot       ║"
echo "╚══════════════════════════════════════╝"

# Check Java
if ! command -v java &> /dev/null; then
    echo "[ERROR] Java not found. Install Java 17+."
    exit 1
fi

# Build if needed
if [ ! -f "target/slms-bot-1.0.0.jar" ]; then
    echo "[INFO] Building project..."
    mvn package -q || { echo "[ERROR] Build failed."; exit 1; }
    echo "[INFO] Build successful!"
fi

echo "[INFO] Launching GUI..."
java -jar target/slms-bot-1.0.0.jar
