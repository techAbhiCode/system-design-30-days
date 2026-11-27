# 6 Essential Interview Questions: Day 28 (Flyweight + Prototype Pattern)

### 1. What is the difference between Intrinsic State and Extrinsic State in the Flyweight Pattern?
**Answer:**
* **Intrinsic State:** State that is **independent of the object's context**, immutable, and shared across many instances (e.g., an asteroid's `color`, `texture`, `material`, and `dimensions`, or a character's `font` and `size`). It lives inside the Flyweight object (`AsteroidFlyweight`) and is cached by `AsteroidFactory`.
* **Extrinsic State:** State that is **unique to each context/instance** and varies dynamically (e.g., `posX`, `posY`, `velocityX`, `velocityY`). It is stored outside the flyweight (in `AsteroidContext`) and passed as arguments to the flyweight's methods (`render(posX, posY, velX, velY)`).

---

### 2. Why must Flyweight objects be immutable, and how do you make a Flyweight Factory thread-safe?
**Answer:**
* **Immutability:** Because hundreds of thousands of contexts share the exact same `AsteroidFlyweight` reference, mutating any field on a flyweight would silently corrupt every object sharing it. All intrinsic fields should be `private final` with no setters.
* **Thread Safety:** In a multi-threaded environment, two threads calling `AsteroidFactory.getAsteroid(...)` simultaneously with the same key could create duplicate flyweights. Use `ConcurrentHashMap.computeIfAbsent(key, k -> new AsteroidFlyweight(...))` to guarantee atomic, thread-safe lazy creation and caching.

---

### 3. How does the Flyweight Pattern differ from the Singleton Pattern and Object Pool Pattern?
**Answer:**
* **Flyweight vs. Singleton:** A Singleton allows **only one** instance of a class globally (and is often mutable). Flyweight allows **many** distinct instances (e.g., 3 asteroid types, 26 alphabet glyphs), each immutable and keyed by its intrinsic state in a factory.
* **Flyweight vs. Object Pool:** An Object Pool (e.g., DB connection pool) lends out *exclusive, mutable* objects to one thread at a time and reclaims them after use. A Flyweight is *concurrently shared* by thousands of callers simultaneously without checkout/checkin.

---

### 4. When should you use the Prototype Pattern instead of `new` or a Factory?
**Answer:**
Use the **Prototype Pattern** when:
1. Object creation is **expensive** (e.g., requires DB queries, file I/O, network calls, or heavy computation), and you need many similar instances.
2. You want to **decouple** client code from concrete classes—clients only depend on the `Prototype` interface and call `.clone()` without knowing the concrete subclass.
3. Objects have many fields with minor variations between instances, making copy-and-tweak cleaner than passing 15 constructor arguments.

---

### 5. What is the difference between Shallow Copy and Deep Copy in the Prototype Pattern?
**Answer:**
* **Shallow Copy:** Copies primitive values and **copies references** for nested objects. If `NPC` contains a mutable `List<Weapon> weapons`, modifying `clone.weapons.add(...)` will accidentally mutate the original template's `weapons` list.
* **Deep Copy:** Recursively clones all nested mutable objects (`this.weapons = new ArrayList<>(other.weapons)` or cloning each `Weapon`) so the cloned object is 100% independent of the prototype.

---

### 6. Why do many Java developers prefer Copy Constructors over `java.lang.Cloneable`?
**Answer:**
Java's built-in `Object.clone()` / `java.lang.Cloneable` has several well-known design flaws:
1. `Cloneable` is an empty marker interface—it does not even declare a `clone()` method (`Object.clone()` is `protected`).
2. `Object.clone()` performs a **shallow, field-by-field bitwise copy**, bypassing constructors and breaking `final` field semantics or deep-copy invariants.
3. It forces handling checked `CloneNotSupportedException`.
Defining a custom `Prototype<T>` interface backed by a **Copy Constructor** (`public NPC(NPC other)`) is type-safe, explicit, supports `final` fields properly, and avoids `CloneNotSupportedException`.
