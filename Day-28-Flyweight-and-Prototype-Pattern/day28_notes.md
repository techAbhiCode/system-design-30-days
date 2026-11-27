# Day 28 - Flyweight Pattern + Prototype Pattern

This module covers two memory- and performance-oriented Gang of Four (GoF) patterns:
1. **Flyweight Pattern (Structural):** Minimizing RAM usage when rendering or managing millions of similar objects by sharing common **intrinsic state**.
2. **Prototype Pattern (Creational):** Creating new objects efficiently by **cloning** an existing pre-configured template instead of running expensive constructors from scratch.

---

# Part 1: Flyweight Design Pattern

## 1. The Problem: Memory Explosion
Suppose you are building a 2D/3D space shooter game (`WithoutFlyWeight.java`) that spawns **1,000,000 asteroids**. Each asteroid has:
* **Heavy, repeated properties** (only 3 asteroid types exist: Red/Rocky/Iron, Blue/Metallic/Stone, Gray/Icy/Ice):
  * `length`, `width`, `weight`, `color`, `texture`, `material`
* **Unique per-asteroid properties**:
  * `posX`, `posY`, `velocityX`, `velocityY`

If every `Asteroid` object stores all 10 fields directly, those heavy `String` textures, colors, materials, and dimensions are **duplicated 1,000,000 times** in memory (~141 MB+ in the demo). On mobile devices or large-scale game engines, this quickly leads to `OutOfMemoryError` and severe GC pauses.

---

## 2. The Solution: Intrinsic vs. Extrinsic State
The **Flyweight Pattern** splits an object's state into two parts:
1. **Intrinsic State (Shared & Immutable):** Stored inside `AsteroidFlyweight` (`length`, `width`, `weight`, `color`, `texture`, `material`). Cached and reused via `AsteroidFactory`.
2. **Extrinsic State (Unique per Instance):** Stored inside lightweight `AsteroidContext` objects (`posX`, `posY`, `velocityX`, `velocityY`) along with a reference to the shared `AsteroidFlyweight`.

When `context.render()` is called, the context passes its extrinsic coordinates and velocity into `flyweight.render(posX, posY, velocityX, velocityY)`.

### Memory Impact (1,000,000 Asteroids)
* **Without Flyweight:** 1,000,000 heavy `Asteroid` objects $\rightarrow$ **~141.1 MB**
* **With Flyweight:** 1,000,000 lightweight `AsteroidContext` objects + **only 3 shared `AsteroidFlyweight` objects** $\rightarrow$ **~22.9 MB** (over **83% memory reduction**!).

---

## 3. Architecture & UML Class Diagram (Flyweight)

```mermaid
classDiagram
    class AsteroidFlyweight {
        -int length
        -int width
        -int weight
        -String color
        -String texture
        -String material
        +render(posX: int, posY: int, velX: int, velY: int) void
    }

    class AsteroidFactory {
        -Map~String, AsteroidFlyweight~ flyweights$
        +getAsteroid(l, w, wt, color, texture, material)$ AsteroidFlyweight
        +getFlyweightCount()$ int
    }

    class AsteroidContext {
        -AsteroidFlyweight flyweight
        -int posX
        -int posY
        -int velocityX
        -int velocityY
        +render() void
    }

    class SpaceGameWithFlyweight {
        -List~AsteroidContext~ asteroids
        +spawnAsteroids(count: int) void
        +renderAll() void
    }

    AsteroidFactory o-- AsteroidFlyweight : caches & shares
    AsteroidContext --> AsteroidFlyweight : references (intrinsic)
    SpaceGameWithFlyweight o-- AsteroidContext : holds
    SpaceGameWithFlyweight ..> AsteroidFactory : requests flyweights
```

---

## 4. Real-World Applications (Flyweight)
* **Java `String` Pool & Wrapper Caching:** `"hello"` literals are interned in the String Pool; `Integer.valueOf(-128..127)` caches boxed integers.
* **Text Editors / Word Processors:** Storing 1,000,000 characters by sharing a `CharacterGlyph` flyweight (font, size, bold, typeface) while storing only `(row, col)` extrinsically.
* **Game Engines (Unity / Unreal):** Forest trees, grass blades, bullets, and particle systems sharing mesh/texture flyweights across thousands of `(x, y, z)` transforms.

---

# Part 2: Prototype Design Pattern

## 1. The Problem: Expensive & Repetitive Object Creation
Consider an `NPC` (Non-Player Character) in a game (`WithoutPrototype.java`):
* Constructing an `NPC` involves heavy operations (loading 3D models, querying a database, computing AI stats).
* If you want to spawn 100 `Alien` variants (e.g., `"Alien"`, `"Powerful Alien"` with slightly higher HP/DEF), calling `new NPC(...)` 100 times repeats all expensive initialization and forces callers to re-pass every default field manually.

---

## 2. The Solution: Cloning a Pre-Built Template
The **Prototype Pattern** lets you copy existing objects without making your code dependent on their concrete classes or re-running heavy setup:
1. Define a `Cloneable` (Prototype) interface with a `clone()` method.
2. Implement a **Copy Constructor** (`public NPC(NPC other)`) inside `NPC` that copies all pre-computed fields directly in memory.
3. Build one heavy template (`alien`), then call `alien.clone()` as many times as needed and tweak only the differing attributes (`setName("Powerful Alien")`, `setHealth(50)`).

```java
NPC alien = new NPC("Alien", 30, 5, 2); // Heavy setup runs ONCE

NPC alienCopy = (NPC) alien.clone();     // Fast in-memory copy
alienCopy.setName("Powerful Alien");
alienCopy.setHealth(50);
```

---

## 3. Architecture & UML Class Diagram (Prototype)

```mermaid
classDiagram
    class Cloneable {
        <<interface>>
        +clone() Cloneable
    }

    class NPC {
        +String name
        +int health
        +int attack
        +int defense
        +NPC(name, health, attack, defense)
        +NPC(other: NPC)
        +clone() Cloneable
        +describe() void
    }

    class Client {
        +main() void
    }

    Cloneable <|.. NPC : implements
    Client ..> Cloneable : clones prototypes
```

---

## 4. Shallow Copy vs. Deep Copy & Prototype Registry
* **Shallow Copy:** Copies primitive fields and object references directly. If `NPC` holds a mutable `List<String> inventory`, both original and clone share the *same* list!
* **Deep Copy:** Creates new copies of all nested mutable objects inside the copy constructor (`this.inventory = new ArrayList<>(other.inventory);`) so modifying a clone never mutates the prototype.
* **Prototype Registry:** In larger systems, a `PrototypeRegistry` (`Map<String, Cloneable>`) stores named templates (`"ALIEN"`, `"BOSS"`) so clients simply call `registry.getClone("ALIEN")`.

---

## 5. Real-World Applications (Prototype)
* **Game Development:** Spawning waves of enemies, bullets, or terrain tiles from pre-loaded asset templates.
* **Document & Design Editors:** Duplicating complex slides, Figma components, or spreadsheet templates with formatting intact.
* **Database / Config Snapshots:** Cloning a pre-fetched configuration object before applying per-request overrides.
