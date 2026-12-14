# JVM Debate Engine V2.0

### Real AI Inference | Adaptive Orchestration | JVM Flight Recording

![Java](https://img.shields.io/badge/Java-25-orange)
![Ollama](https://img.shields.io/badge/Ollama-Local_AI-black)
![Version](https://img.shields.io/badge/Version-2.0-blue)
![Inference](https://img.shields.io/badge/Inference-Real_API-green)
![JFR](https://img.shields.io/badge/Java-Flight_Recorder-purple)

![License](https://img.shields.io/badge/License-MIT-yellow.svg)

## Overview

JVM Debate Engine V2.0 is an experimental, resource-aware
multi-agent AI orchestration system that combines real local
language model inference with JVM performance engineering.

Unlike the initial simulation-based prototype, V2.0 executes
actual AI inference through the Ollama HTTP API and profiles
the Java orchestration workload using Java Flight Recorder.

The system explores how computational budgets, predictive
scheduling, context management and runtime monitoring can
influence multi-agent AI execution.

## Previous Version

[V1.0 - JVM Debate Engine](https://github.com/Sriharsha216/jvm-debate-engine)

V1.0 introduced the initial JVM-based debate architecture.
V2.0 extends that foundation with real AI inference.

## V1.0 vs V2.0

| Feature | V1.0 | V2.0 |
|---|---|---|
| AI workload | Simulation | Real local LLM inference |
| Answer generation | Simulated | Dynamic AI responses |
| Debate evaluation | Simulated | AI-generated comparative review |
| Token tracking | Simulated workload | Actual API token measurements |
| Context allocation | Initial architecture | Dynamic context expansion |
| Execution control | Initial architecture | Deadline-aware execution |
| Predictive scheduling | Initial architecture | EWMA-based prediction |
| JVM monitoring | Available | Live interactive monitoring |
| Flight Recorder | Simulated workload profiling | Real AI orchestration profiling |
| Recording download | Earlier implementation | Integrated live dashboard |
| User interface | Initial dashboard | Interactive AI workspace |

## System Architecture

```mermaid
flowchart TD
    A[User Question] --> B[Java HTTP Server]
    B --> C[Adaptive Debate Engine]
    C --> D[Token and Context Budget]
    D --> E[Agent A - Original Answer]
    E --> F[Agent B - Independent Answer]
    F --> G[Comparative AI Reviewer]
    G --> H[Adaptive Execution Decision]
    H --> I[Final Answer and Quality Status]

    J[Ollama Local HTTP API] <--> E
    J <--> F
    J <--> G

    K[EWMA Latency Predictor] --> H
    L[Execution Deadline] --> H

    C --> M[JVM Runtime Monitoring]
    C --> N[Java Flight Recorder]
    N --> O[JFR Event Analysis]
    O --> P[Downloadable JFR File]

    I --> Q[Interactive Dashboard]
    M --> Q
    O --> Q
```

## Core Features

### Real Multi-Agent AI Inference

- Actual Ollama HTTP API communication
- Independent answer generation
- Comparative AI review
- AI-generated feedback and verdicts
- Transparent execution outcomes

### Adaptive Resource Management

- Question complexity classification
- Adaptive token allocation
- Dynamic context expansion from 2048 to 4096
- Context overflow protection
- Execution deadline management
- EWMA-based inference latency prediction
- Predictive stopping decisions

### Execution Strategies

- Single Agent
- Fixed-Round Debate
- Adaptive Debate

### Java Flight Recorder

The engine supports real JVM profiling during live adaptive
AI execution.

Recorded events include:

- CPU load
- Object allocation samples
- Execution samples
- Thread creation and termination
- Garbage collection
- Heap summaries
- Monitor contention
- JVM information

Recording files can be downloaded directly from the dashboard
and analyzed using JDK tools or Java Mission Control.

## Verified Flight Recorder Experiment

The following measurements were observed during a live
adaptive debate through the browser dashboard.

| JVM Event | Recorded Count |
|---|---:|
| CPU Load | 37 |
| Thread Start | 29 |
| Thread End | 18 |
| Execution Sample | 10 |
| Object Allocation Sample | 8 |
| JVM Information | 1 |
| Java Monitor Enter | 1 |
| Total Displayed Events | 104 |

Recording status: COMPLETED

Execution mode: LIVE

Stop reason: PREDICTIVE_TIME_LIMIT

Answer quality status: UNVERIFIED

These measurements represent one observed execution.
Event counts vary with runtime conditions and workload.

## Interactive Dashboard

The dashboard provides dedicated workspaces for:

- Runtime Overview
- Live AI Debate
- AI Agents
- JVM Monitoring
- Java Flight Recorder
- Performance Benchmarks
- Factual Validation
- Engine Information

## Technology Stack

| Component | Technology |
|---|---|
| Programming Language | Java 25 |
| Build System | Maven |
| AI Runtime | Ollama |
| Language Model | Llama 3.2 1B |
| API Communication | Java HTTP Client |
| Backend Server | Java HTTP Server |
| JSON Processing | Gson |
| Frontend | HTML, CSS, JavaScript |
| Runtime Profiling | Java Flight Recorder |
| JVM Monitoring | Java Management APIs |
| Latency Prediction | EWMA |

## REST API

| Method | Endpoint | Purpose |
|---|---|---|
| GET | /api/health | Engine availability |
| GET | /api/metrics | Live JVM metrics |
| POST | /api/debate | Execute AI debate |
| POST | /api/recording | Execute and record live debate |
| GET | /api/recordings/{filename} | Download JFR recording |
| GET | /api/benchmarks | Historical benchmark results |

## Getting Started

### Prerequisites

- JDK 25
- Apache Maven
- Ollama

### Download the Local Model

```bash
ollama pull llama3.2:1b
```

Ensure Ollama is running locally.

### Compile the Project

```bash
mvn compile
```

### Start the Application

```bash
mvn exec:java "-Dexec.mainClass=io.jvmdebate.DebateHttpServer" "-Ddebate.timeBudgetMs=60000"
```

### Open the Dashboard

http://127.0.0.1:8080

### Analyze a Flight Recording

```bash
jfr summary recordings/debate-UUID.jfr
```

Replace debate-UUID.jfr with the actual generated filename.

## Historical Performance Benchmarks

Earlier real-inference experiments compared single-agent,
fixed-round and adaptive execution strategies.

| Strategy | Average Latency | Completed Runs |
|---|---:|---:|
| Single Agent | 11.41 seconds | 3/3 |
| Fixed Debate | 60.02 seconds | 0/3 |
| Adaptive Debate | 17.49 seconds | 3/3 |

The fixed strategy reached the configured execution deadline.

These results belong to an earlier live-inference architecture.
They are not fresh benchmarks of the final V2.0 implementation.

The experiment does not establish universal performance or
accuracy superiority.

## Research Objectives

- Resource-aware AI orchestration
- Adaptive multi-agent execution
- JVM performance engineering
- Predictive inference scheduling
- Runtime observability
- Transparent computational trade-offs

## Real Inference, Without Simulated Responses

The V2.0 live dashboard communicates directly with Ollama.

AI answers, comparative feedback, execution measurements and
JFR events are generated during actual execution.

Legacy simulation components may remain in the source tree
for historical comparison.

No paid cloud inference API is required for local execution.

## Current Limitations

- Both AI agents use the same underlying language model.
- AI agreement does not establish factual correctness.
- Live internet retrieval is not implemented.
- Small language models may produce inaccurate answers.
- Review operations may be skipped or interrupted by deadlines.
- JFR profiles the Java process, not the separate Ollama process.
- Factual validation covers a limited set of reference topics.
- Final V2.0 comparative benchmarks remain future work.

## Project Status

V2.0 - Working Experimental Prototype

Real AI inference, live JVM monitoring, Flight Recorder
integration, event visualization and recording download
have been demonstrated.

## Developer

**Sri Harsha Nunna**

Computer Science and Engineering

National Institute of Technology Rourkela


## License

This project is licensed under the MIT License.
See the [LICENSE](LICENSE) file for details.

Third-party dependencies and AI models retain their respective licenses.

