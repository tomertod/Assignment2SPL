# Linear Algebra Engine (LAE) - Multi-threaded Matrix Processor

## Overview
This project is a high-performance **Linear Algebra Engine (LAE)** implemented in Java. It is designed to process complex linear algebra expressions (addition, multiplication, transpose, and negation) using a custom-built thread pool and parallel execution logic.

The core challenge of this project was to maximize CPU utilization while ensuring thread safety and implementing a unique **"Fatigue-Based" scheduling algorithm** to distribute workload fairly among worker threads.

## Key Features
* **Parallel Execution Engine:** Decomposes matrix operations into vector-level tasks (Runnable) that run concurrently.
* **Custom Thread Pool (`TiredExecutor`):** A monitor-based thread pool implementation using `synchronized`, `wait()`, and `notifyAll()`.
* **Fatigue-Aware Scheduling:** Implements a dynamic priority-queue-like logic that assigns tasks to the least fatigued threads first, balancing the total CPU effort across the pool.
* **Shared Memory Model:** Uses `SharedMatrix` and `SharedVector` structures with `ReentrantReadWriteLock` to allow multiple concurrent readers while protecting in-place writes.
* **Recursive Computation Tree:** Parses nested JSON expressions (e.g., `(A + B) * C`) into a tree structure for iterative resolution.

## Technologies Used
* **Java 21**
* **Maven** (Build and Dependency Management)
* **JUnit** (Unit Testing)
* **JSON** (Input/Output format)

## Project Structure
```
src/main/java/
├── LinearAlgebraEngine.java   # Orchestration and Tree resolution
├── TiredExecutor.java         # Custom thread pool implementation
├── TiredThread.java           # Worker thread with fatigue tracking
├── SharedMatrix.java          # Shared resource management
├── SharedVector.java          # Vector-level locking and operations
└── ComputationNode.java       # Matrix expression tree logic
```

How It Works:
1. Parsing: The engine reads a JSON file representing a mathematical expression.
2. Decomposition: Each operation (e.g., Matrix Multiplication) is broken down into small tasks (e.g., calculating a single row).
3. Scheduling: The TiredExecutor selects the idle thread with the lowest fatigue factor to execute the next task.
4. Synchronization: Threads use ReadLocks for operand vectors and WriteLocks for updating the result in the shared matrix M1.
5. Output: Once the root of the tree is resolved, the result is saved back to a JSON file.

How To Run:
Prerequisites:
1. Java 21+
2. Maven installed

Compilation: mvn compile

Running The Engine: java -jar target/lga-1.0.jar <number_of_threads> <path_to_input.json> <path_to_output.json>

Running Tests: mvn test

Authors:
Tomer Todria - Computer Science student at Ben-Gurion University
Asaf Katz - Computer Science student at Ben-Gurion University
