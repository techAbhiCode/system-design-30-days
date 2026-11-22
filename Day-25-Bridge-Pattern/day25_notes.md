# Day 25 - Bridge Design Pattern

## 1. Introduction & The Core Philosophy
The **Bridge Design Pattern** is a structural design pattern that decouples an **Abstraction** from its **Implementation** so that the two can vary independently.

> **The Golden Rule:** **"Prefer Composition over Inheritance."**  
> When a domain model has two or more independent dimensions of variation (such as *What* a system does vs. *How* it executes, or *Platform-independent logic* vs. *Platform-dependent drivers*), do not use inheritance to combine them. Instead, split them into two orthogonal hierarchies connected by a **Bridge (composition reference)**.

---

## 2. The Problem: The "Class Explosion" Nightmare

Suppose you are designing an automotive software simulation with multiple car models and engine options:
* **Car Body Types (Dimension 1 - Abstraction):** `Sedan`, `SUV`, `Hatchback`
* **Engine Types (Dimension 2 - Implementation):** `Petrol`, `Diesel`, `Electric`

### The Inheritance Trap
If you attempt to model this using pure inheritance, you must create a dedicated subclass for every combination:

```
                       Car
                        |
        +---------------+---------------+
        |                               |
      Sedan                            SUV
        |                               |
  +-----+-----+                   +-----+-----+
  |     |     |                   |     |     |
Petrol Diesel Electric          Petrol Diesel Electric
Sedan  Sedan  Sedan             SUV    SUV    SUV
```

$$\text{Total Subclasses} = M \times N = 3 \text{ car types} \times 3 \text{ engine types} = 9 \text{ classes}$$

If you want to add 2 new car types (`Coupe`, `Convertible`) and 2 new engine types (`Hybrid`, `Hydrogen`):
$$\text{Total Classes} = 5 \times 5 = 25 \text{ classes!}$$

### Fatal Flaws of Direct Inheritance:
1. **Exponential Class Explosion ($M \times N$):** Adding a single new engine requires modifying or adding subclasses across every existing car type.
2. **Severe Code Duplication:** The logic to start a `PetrolEngine` is identical whether installed in a `Sedan` or an `SUV`, yet inheritance forces you to duplicate or awkwardly structure this logic across different branch leaves.
3. **Static Compile-Time Binding:** An object's class cannot change at runtime. A `PetrolSedan` cannot swap its engine to an `ElectricEngine` dynamically.
4. **Violates SOLID Principles:** Violates the **Single Responsibility Principle (SRP)** (a class handles both car-body logic and engine-specific combustion) and the **Open/Closed Principle (OCP)**.

---

## 3. The Bridge Pattern Solution

Instead of multiplying hierarchies through inheritance, the Bridge pattern splits the system into two separate, parallel hierarchies:

1. **Abstraction Hierarchy (High-Level Layer - HLL):** Focuses on the high-level business entity and user-facing controls (`Car` $\rightarrow$ `Sedan`, `SUV`).
2. **Implementation Hierarchy (Low-Level Layer - LLL):** Focuses on primitive, platform-specific, or hardware execution details (`Engine` $\rightarrow$ `PetrolEngine`, `DieselEngine`, `ElectricEngine`).

The **Bridge** is simply an object reference (composition) maintained inside the Abstraction base class pointing to the Implementor interface:

```
       +-------------------------------+                     +----------------------------------+
       |     Abstraction (Car)         |<>---[ The Bridge ]--->|      Implementor (Engine)        |
       |  #engine: Engine              |                     +----------------------------------+
       |  +drive()*                    |                     |  +start()*                       |
       +-------------------------------+                     +----------------------------------+
                      ^                                                        ^
                      |                                                        |
         +------------+------------+                              +------------+------------+
         |                         |                              |            |            |
   Sedan (Car)                 SUV (Car)                        Petrol       Diesel      Electric
  +drive()                    +drive()                          Engine       Engine       Engine
```

$$\text{Total Classes with Bridge} = M + N = 3 \text{ cars} + 3 \text{ engines} = 6 \text{ classes (vs 9)}$$
For 5 cars and 5 engines:
$$\text{Total Classes} = 5 + 5 = 10 \text{ classes (vs 25!)}$$

---

## 4. Architecture & UML Class Diagrams

### Standard Bridge Pattern UML (GoF)

```mermaid
classDiagram
    class Client {
    }

    class Abstraction {
        #Implementor implementor
        +Abstraction(Implementor impl)
        +featureOperation()
    }

    class RefinedAbstractionA {
        +featureOperation()
    }

    class RefinedAbstractionB {
        +featureOperation()
    }

    class Implementor {
        <<interface>>
        +primitiveOperation1()*
        +primitiveOperation2()*
    }

    class ConcreteImplementorA {
        +primitiveOperation1()
        +primitiveOperation2()
    }

    class ConcreteImplementorB {
        +primitiveOperation1()
        +primitiveOperation2()
    }

    Client --> Abstraction : uses
    Abstraction o-- Implementor : Bridge (Has-a)
    Abstraction <|-- RefinedAbstractionA : extends
    Abstraction <|-- RefinedAbstractionB : extends
    Implementor <|.. ConcreteImplementorA : implements
    Implementor <|.. ConcreteImplementorB : implements
```

### Automotive Domain Example UML (Car ↔ Engine)

```mermaid
classDiagram
    class Engine {
        <<interface>>
        +start()* void
    }

    class PetrolEngine {
        +start() void
    }

    class DieselEngine {
        +start() void
    }

    class ElectricEngine {
        +start() void
    }

    Engine <|.. PetrolEngine : implements
    Engine <|.. DieselEngine : implements
    Engine <|.. ElectricEngine : implements

    class Car {
        <<abstract>>
        #Engine engine
        +Car(Engine engine)
        +setEngine(Engine engine) void
        +drive()* void
    }

    class Sedan {
        +Sedan(Engine engine)
        +drive() void
    }

    class SUV {
        +SUV(Engine engine)
        +drive() void
    }

    Car <|-- Sedan : extends
    Car <|-- SUV : extends
    Car o-- Engine : Bridge (Composition)
```

---

## 5. Structural Components Breakdown

| Component | Role in Bridge Pattern | Example in Code |
| :--- | :--- | :--- |
| **Abstraction** | Defines the abstract interface and maintains a reference to the `Implementor`. | `Car` (`protected Engine engine;`) |
| **Refined Abstraction** | Extends the abstraction to define specialized high-level variants. | `Sedan`, `SUV` |
| **Implementor** | Defines the interface for implementation classes. Does **not** need to match the Abstraction's method signatures. | `Engine` (`start()`) |
| **Concrete Implementor** | Implements the `Implementor` interface with concrete execution logic. | `PetrolEngine`, `DieselEngine`, `ElectricEngine` |
| **Client** | Configures the abstraction by injecting a concrete implementor. | `main()` driver |

> [!NOTE]
> **Key Insight on Method Signatures:** The `Abstraction` and `Implementor` interfaces do not have to mirror each other. In our example, `Car` defines high-level behavior `drive()`, while `Engine` defines low-level behavior `start()`. The Abstraction delegates and coordinates low-level calls to fulfill its high-level responsibilities.

---

## 6. Bridge Pattern vs. Strategy Pattern vs. Adapter Pattern

This is one of the most frequently tested design pattern comparisons in technical interviews:

| Dimension | Bridge Pattern | Strategy Pattern | Adapter Pattern |
| :--- | :--- | :--- | :--- |
| **Pattern Category** | **Structural** | **Behavioral** | **Structural** |
| **Primary Intent** | Decouples two evolving class hierarchies (Abstraction + Implementation) to prevent class explosion. | Swaps interchangeable algorithms/behaviors for a single class context at runtime. | Makes two incompatible, existing interfaces collaborate without modifying source code. |
| **Hierarchies** | **Two parallel hierarchies** (Abstraction hierarchy AND Implementor hierarchy). | **One hierarchy** (Strategy hierarchy plugged into a single Context class). | **Wrapper over legacy/third-party** (Adaptee wrapped by Adapter to match Target). |
| **Design Phase** | Designed **upfront** during initial system architecture. | Introduced during architecture or refactoring to eliminate conditional logic. | Applied **after the fact** when retrofitting legacy or third-party code. |
| **Relationship** | Has-a (Abstraction holds Implementor interface). | Has-a (Context holds Strategy interface). | Has-a or Is-a (Adapter wraps Adaptee). |

---

## 7. Real-World Applications & Production Use Cases

1. **Cross-Platform GUI Toolkits (e.g., Java AWT, Qt, Flutter):**
   * **Abstraction:** `Window`, `Button`, `ScrollBar`, `Canvas`
   * **Implementor:** `XWindowPeer` (Linux), `Win32WindowPeer` (Windows), `CocoaWindowPeer` (macOS).
   * The developer programs against `Button`, and the OS-specific peer renders the native widget.

2. **Universal Database Drivers (JDBC / ODBC):**
   * **Abstraction:** `java.sql.Connection`, `Statement`, `ResultSet`
   * **Implementor:** `MySQLDriverImpl`, `PostgreSQLDriverImpl`, `OracleDriverImpl`
   * Application code remains identical regardless of the underlying database engine.

3. **Smart Home & Remote Control Systems (IoT):**
   * **Abstraction:** `BasicRemote`, `VoiceActivatedRemote`, `TouchScreenRemote`
   * **Implementor:** `SonyTVDevice`, `SamsungTVDevice`, `PhilipsHueLight`

4. **Multi-Channel Notification Senders:**
   * **Abstraction:** `UrgentNotification`, `PromotionalNotification`, `TransactionalNotification`
   * **Implementor:** `TwilioSmsSender`, `SendGridEmailSender`, `FirebasePushSender`
