# Player Communication System

A Java-based message communication system demonstrating inter-player Q&A messaging in both same-process and separate-process modes.

## Overview

This system implements a question-and-answer communication protocol between two players:
- **Player-1 (Initiator)**: Sends random questions
- **Player-2 (Responder)**: Responds with `"question-(counter)-answer"` format
- The system gracefully terminates after the initiator exchanges 10 messages

## Architecture

### Design Principles

The system follows **SOLID principles** and uses the **Strategy Pattern** to decouple communication logic from player behavior:

```
Player (business logic)
  ↓
MessageChannel (interface) ← Strategy Pattern
  ↓
├─ InProcessChannel (queue-based, same JVM)
└─ SocketChannel (TCP-based, separate JVMs)
```

### Components

#### Core Package (`com.player.core`)

- **Player**: Main business logic class
    - Manages player lifecycle (start, run, stop)
    - Handles message sending/receiving
    - Initiator: Sends questions from RandomQnA
    - Responder: Sends answers in format `"question-(counter)-answer"`
    - Implements stop condition (10 messages sent/received for initiator)
    - Runs in its own thread

- **Message**: Immutable message structure
    - Encapsulates content and metadata
    - Supports serialization for network transmission

- **PlayerConfig**: Player configuration
    - ID, role (initiator/responder), message limits

- **RandomQnA**: Question and answer provider
    - 20 predefined questions
    - 20 predefined answers
    - Random selection for variety

#### Channel Package (`com.player.channel`)

- **MessageChannel**: Communication abstraction (interface)
    - Defines send/receive contract
    - Enables pluggable communication strategies

- **InProcessChannel**: Same-process communication
    - Uses BlockingQueue for thread-safe message passing
    - Integrates with MessageDispatcher

- **SocketChannel**: Inter-process communication
    - TCP socket-based implementation
    - Supports both server and client roles
    - Handles connection management and retry logic
    - Detects connection closure and gracefully exits

#### Dispatcher Package (`com.player.dispatcher`)

- **MessageDispatcher**: Message routing for same-process mode
    - Routes messages between InProcessChannels
    - Thread-safe channel registration

#### Mode Package (`com.player.mode`)

- **SameProcessMode**: Orchestrates same-process execution
    - Creates dispatcher and channels
    - Manages both players in one JVM
    - Explicitly shuts down responder after initiator completes

- **SeparateProcessMode**: Orchestrates separate-process execution
    - Creates single player with socket channel
    - Each invocation runs in separate JVM
    - Uses System.exit() to ensure clean process termination

## Requirements

- **Java 11**
- **Maven 3.6 or higher**

## Building

```bash
mvn clean package
```

This creates `target/player-communication-1.0.0.jar`

## Running

### Same-Process Mode

Both players run in the same JVM but different threads:

```bash
./start-same-process.sh
```

Or manually:
```bash
java -jar target/player-communication-1.0.0.jar same-process
```

### Separate-Process Mode

Each player runs in a separate JVM with different PIDs:

```bash
./start-separate-process.sh
```

Or manually in two terminals:
```bash
# Terminal 1 - Start Player-2 first (acts as TCP server)
java -jar target/player-communication-1.0.0.jar separate-process Player-2

# Terminal 2 - Start Player-1 second (acts as TCP client)
java -jar target/player-communication-1.0.0.jar separate-process Player-1
```

**Important**: Player-2 must start first as it acts as the TCP server listening on port 9002. Player-1 then connects to it as a client.

## Communication Flow

### Same-Process Mode

```
Player-1 (Thread) → InProcessChannel → MessageDispatcher → InProcessChannel → Player-2 (Thread)
       ↓                                                                              ↓
  Sends Question                                                              Receives Question
       ↑                                                                              ↓
Receives Answer                                                        Sends "Question-(N)-Answer"
       ↑                                                                              ↓
Player-1 (Thread) ← InProcessChannel ← MessageDispatcher ← InProcessChannel ← Player-2 (Thread)
```

### Separate-Process Mode

```
Player-1 (Client PID)                                    Player-2 (Server PID)
       ↓                                                          ↓
  SocketChannel                                            SocketChannel
       ↓                                                          ↓
  Sends Question  ────→  TCP Connection (Port 9002)  ────→  Receives Question
       ↑                                                          ↓
Receives Answer   ←────  TCP Connection (Port 9002)  ←────  Sends "Q-(N)-A"
```

**Network Roles**:
- Player-2: TCP Server (listens on port 9002)
- Player-1: TCP Client (connects to port 9002)

**Application Roles**:
- Player-1: Initiator (sends first question)
- Player-2: Responder (answers questions)

*Note: Network roles (server/client) are independent of application roles (initiator/responder).*

## Message Format

### Player-1 (Initiator)
Sends random questions from the question pool:
```
What do you think about this?
How would you explain this?
Why does this matter?
```

### Player-2 (Responder)
Responds with format: `"question-(counter)-answer"`
```
What do you think about this?-(0)-I think it depends on the situation.
How would you explain this?-(1)-There are multiple ways to look at it.
Why does this matter?-(2)-It's something worth considering carefully.
```

The counter increments with each message sent by Player-2.

## Stop Condition

The initiator (Player-1) stops after:
1. Sending 10 questions, **AND**
2. Receiving 10 answers

Both conditions must be met. Player-2 stops when:
- **Same-process mode**: Explicitly shut down by the orchestrator
- **Separate-process mode**: Connection closes and receiver thread exits

## Example Output

### Same-Process Mode

```
============================================================
Starting SAME-PROCESS mode
============================================================
Starting players...
Player Player-1 started
Player Player-2 started
Player Player-1 running as INITIATOR
Player Player-2 running as RESPONDER
Player-1: What is the key takeaway?
Player-2: What is the key takeaway?-(0)-It's open to interpretation.
Player-1: What could be the next step?
Player-2: What could be the next step?-(1)-I don't think there's only one correct answer.
Player-1: How would you approach this situation?
Player-2: How would you approach this situation?-(2)-There are multiple ways to look at it.
...
Player Player-1 reached stop condition: sent=10, received=10
Player Player-1 shutting down - Sent: 10, Received: 10
Shutting down responder...
Player Player-2 shutting down - Sent: 10, Received: 10

Execution Summary:
------------------------------------------------------------
Player-1        | Sent: 10 | Received: 10
Player-2        | Sent: 10 | Received: 10
------------------------------------------------------------
============================================================
SAME-PROCESS mode completed successfully
============================================================
```

### Separate-Process Mode

```
# Player-1 Log (logs/player-1.log)
============================================================
Starting SEPARATE-PROCESS mode for Player-1
Process ID: 12345
============================================================
Player Player-1 running as INITIATOR
Player-1: What stands out to you here?
Player-1: How could this be improved?
...
Player Player-1 reached stop condition: sent=10, received=10

Execution Summary:
------------------------------------------------------------
Messages Sent: 10
Messages Received: 10
------------------------------------------------------------

# Player-2 Log (logs/player-2.log)
============================================================
Starting SEPARATE-PROCESS mode for Player-2
Process ID: 12346
============================================================
Player Player-2 running as RESPONDER
Player-2: What stands out to you here?-(0)-I would say it requires more thought.
Player-2: How could this be improved?-(1)-It shows how complex things can be.
...
Connection closed for player: Player-2
Receiver thread terminated, no more messages for player: Player-2

Execution Summary:
------------------------------------------------------------
Messages Sent: 10
Messages Received: 10
------------------------------------------------------------
```

## Design Highlights

### 1. Clean Architecture
- **Separation of Concerns**: Player logic independent of communication mechanism
- **Strategy Pattern**: MessageChannel abstraction allows pluggable communication
- **Dependency Injection**: Channels injected into Players

### 2. Concurrency
- **Thread-safe**: Uses `BlockingQueue`, `AtomicInteger`, and `volatile` flags
- **Asynchronous**: Background receiver threads for SocketChannel
- **Graceful Shutdown**: `CountDownLatch` for coordination, explicit thread interruption

### 3. Error Handling
- Connection retry logic with exponential backoff (3s initial, max 10 attempts)
- Proper resource cleanup (sockets, threads, streams)
- Comprehensive error logging with stack traces
- Null-safe message handling

### 4. Robustness
- Detects closed connections and exits gracefully
- Handles interruptions and signals properly
- Explicit `System.exit()` for clean process termination
- Timeout-based polling to detect dead receiver threads

### 5. Testability
- Interfaces enable mocking
- Small, focused classes with single responsibilities
- No static dependencies
- Clear separation between network and application logic

## Class Responsibilities Summary

| Class | Responsibility |
|-------|---------------|
| `Player` | Core player logic, Q&A message handling, stop condition, thread management |
| `Message` | Immutable message encapsulation with serialization |
| `PlayerConfig` | Player configuration and validation |
| `RandomQnA` | Provides random questions and answers |
| `MessageChannel` | Communication abstraction (Strategy Pattern) |
| `InProcessChannel` | Queue-based same-process communication |
| `SocketChannel` | TCP socket inter-process communication with connection detection |
| `MessageDispatcher` | Routes messages between in-process channels |
| `SameProcessMode` | Orchestrates same-process execution, manages shutdown |
| `SeparateProcessMode` | Orchestrates separate-process execution with explicit exit |
| `Main` | Application entry point, mode selection, logging setup |


## Future Enhancements

- Add unit tests with JUnit 5 and Mockito
- Implement message acknowledgment protocol
- Add metrics and monitoring (message latency, throughput)
- Support configurable message limits via command-line arguments
- Implement graceful degradation for network failures
- Add support for more than 2 players
- Implement alternative channel strategies (HTTP, JMS, gRPC)
- Add Docker support for containerized deployment
- Implement message persistence and replay capability