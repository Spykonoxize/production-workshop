# Production Workshop - Multi-Agent System

A multi-agent system simulation for a production workshop using **JADE** (Java Agent DEvelopment Framework) and **Java 21 LTS**.

## Overview

This project simulates a production workshop where multiple agents collaborate to manufacture products. Each product requires a set of skills to be completed, and robots with different skill sets work together to fulfill these requirements.

## Architecture

![Architecture](res/architecture.png)

The system consists of three types of agents:

### 1. Workshop Agent
- Generates products at random intervals (between λ1 and λ2 seconds)
- Each product requires a random set of skills to be completed
- Assigns products to Manager agents upon request

### 2. Manager Agent
- Coordinates product distribution among Robot agents
- Evaluates robot skills to find the best-suited robot for each product
- Retrieves incomplete products from robots and reassigns them
- Multiple managers can be chained hierarchically (Manager1 → Manager2 → ...)

### 3. Robot Agent
- Possesses a set of skills with varying proficiency levels (0.01 to 1.00)
- Processes products by applying its skills
- Returns incomplete products to the Manager if it cannot complete all required skills
- Each robot can only work on one product at a time

## Algorithm

![Algorithm Flowchart](res/algorigramme.png)

### Product Lifecycle

1. **Generation**: Workshop generates a product with N random skills
2. **Assignment**: Manager requests a product and assigns it to the best-suited robot
3. **Processing**: Robot attempts to complete the product's required skills
4. **Completion or Reassignment**:
   - If all skills are completed → Product is finished
   - If some skills remain → Product is sent back to Manager for reassignment

## Prerequisites

- **Java 21 LTS** or higher
- **Maven 3.6+**
- **JADE 4.5.0** (included in `lib/` folder)

## Installation

1. Clone the repository:
```bash
git clone https://github.com/Spykonoxize/production-workshop.git
cd production-workshop
```

2. Install JADE dependency to local Maven repository:
```bash
mvn install:install-file -Dfile=lib/jade.jar -DgroupId=com.tilab.jade -DartifactId=jade -Dversion=4.5.0 -Dpackaging=jar
```

3. Compile the project:
```bash
mvn clean compile
```

## Usage

Run the application:
```bash
mvn exec:java
```

Or compile and run with:
```bash
mvn clean package
java -cp "target/production-workshop-1.0-SNAPSHOT.jar;lib/jade.jar" Execute
```

### Configuration Parameters

The GUI allows you to configure:

| Parameter | Description | Default |
|-----------|-------------|---------|
| Number of Robots | Total robot agents in the system | 8 |
| Number of Skills | Total different skills available | 4 |
| Skills Mastered | Number of skills each robot possesses | 2 |
| Lambda 1 (λ1) | Minimum product generation interval (seconds) | 6 |
| Lambda 2 (λ2) | Maximum product generation interval (seconds) | 8 |
| Lambda 3 (λ3) | Time for a robot to perform a skill (seconds) | 2 |

### Constraints

- `robots × skillsMastered ≥ skills` (ensure all skills are covered)
- `λ2 > λ1` (valid interval range)
- `λ3 ≥ 1` (minimum processing time)
- `skills ≥ 1` (at least one skill required)

## Project Structure

```
production-workshop/
├── src/
│   ├── Execute.java          # Main class with GUI
│   └── Agents/
│       ├── Workshop.java     # Workshop agent
│       ├── Manager.java      # Manager agent
│       └── Robot.java        # Robot agent
├── lib/
│   └── jade.jar              # JADE framework
├── res/
│   ├── architecture.png      # System architecture diagram
│   └── algorigramme.png      # Algorithm flowchart
├── pom.xml                   # Maven configuration
└── README.md
```

## Example Output

```
Workshop started.
Manager1 started.
Robot1 started.
Robot2 started.
...
Workshop generated a product.
Workshop -> Manager1 : Product assigned.
Manager1 -> Robot4 : Product assigned.
Robot4 send a product.
Manager1 -> Robot1 : Product assigned.
Robot1 finished a product.
...
```

## Technologies

- **Java 21 LTS** - Programming language
- **JADE 4.5.0** - Multi-agent framework
- **Maven** - Build and dependency management
- **Swing** - GUI framework

## License

This project is for educational purposes.

## Author

Spykonoxize
