#!/bin/bash

# Start script for same-process mode
# Both players run in the same JVM

echo "=========================================="
echo "Player Communication System"
echo "Mode: SAME-PROCESS"
echo "=========================================="
echo ""

# Check if Maven is installed
if ! command -v mvn &> /dev/null; then
    echo "Error: Maven is not installed or not in PATH"
    exit 1
fi

# Clean and build project
echo "Building project..."
mvn clean package -q

if [ $? -ne 0 ]; then
    echo "Build failed!"
    exit 1
fi

echo "Build successful!"
echo ""

# Run application
echo "Starting application..."
echo ""
java -jar target/player-communication-1.0.0.jar same-process

echo ""
echo "Application finished."