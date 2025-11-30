#!/bin/bash

# Start script for separate-process mode
# Each player runs in a separate JVM (different PID)
# This script starts both players in background

echo "=========================================="
echo "Player Communication System"
echo "Mode: SEPARATE-PROCESSES"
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

# Create logs directory
mkdir -p logs

# Kill any existing player processes
pkill -f "player-communication.*separate-process" 2>/dev/null
sleep 1

# Start Player-2 first (responder) - it needs to be listening
echo "Starting Player-2 (Responder)..."
java -jar target/player-communication-1.0.0.jar separate-process Player-2 > logs/player-2.log 2>&1 &
PLAYER2_PID=$!
echo "Player-2 started with PID: $PLAYER2_PID"

# Wait a moment for Player-2 to start listening
echo "Waiting for Player-2 to start listening..."
sleep 2

# Start Player-1 (initiator)
echo "Starting Player-1 (Initiator)..."
java -jar target/player-communication-1.0.0.jar separate-process Player-1 > logs/player-1.log 2>&1 &
PLAYER1_PID=$!
echo "Player-1 started with PID: $PLAYER1_PID"

echo ""
echo "Both players are running in separate processes."
echo "Player-1 PID: $PLAYER1_PID"
echo "Player-2 PID: $PLAYER2_PID"
echo ""
echo "Logs:"
echo "  Player-1: logs/player-1.log"
echo "  Player-2: logs/player-2.log"
echo ""
echo "To monitor logs in real-time (open in separate terminals):"
echo "  tail -f logs/player-1.log"
echo "  tail -f logs/player-2.log"
echo ""
echo "Waiting for completion..."

# Wait for both processes to complete
wait $PLAYER1_PID
PLAYER1_EXIT=$?

wait $PLAYER2_PID
PLAYER2_EXIT=$?

echo ""
echo "=========================================="
echo "Both processes completed."
echo "Player-1 exit code: $PLAYER1_EXIT"
echo "Player-2 exit code: $PLAYER2_EXIT"
echo "=========================================="
echo ""
echo "Player-1 Log:"
echo "----------------------------------------"
cat logs/player-1.log
echo ""
echo "Player-2 Log:"
echo "----------------------------------------"
cat logs/player-2.log
echo ""
echo "=========================================="
echo "Execution completed successfully!"
echo "=========================================="