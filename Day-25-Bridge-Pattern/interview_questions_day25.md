# 6 Essential Interview Questions: Day 25 (Bridge Design Pattern)

### 1. What problem does the Bridge Pattern solve, and how does it prevent "Class Explosion"?
**Answer:**
The Bridge Pattern solves the problem of rigid, multi-dimensional inheritance hierarchies known as **Class Explosion**. 
* When a system has two orthogonal axes of variation (e.g., $M$ Car models and $N$ Engine types), pure inheritance creates a Cartesian product of subclasses ($M \times N = 3 \times 3 = 9$ classes).
* The Bridge Pattern separates the system into two independent hierarchies: the **Abstraction** hierarchy (high-level business domain) and the **Implementor** hierarchy (low-level execution/drivers), connected via composition ("The Bridge").
* This transforms exponential class growth ($M \times N$) into linear additive class growth ($M + N$). For 5 cars and 5 engines, it reduces subclasses from 25 down to 10.

---

### 2. How is the Bridge Pattern fundamentally different from the Strategy Pattern?
**Answer:**
While both patterns use composition to delegate responsibilities to an interface, their structural scope and architectural intents are fundamentally different:
1. **Scope of Hierarchies:**
   * **Bridge** is a **Structural Pattern** that connects **two multi-level hierarchies** (an Abstraction hierarchy with multiple refined subclasses, and an Implementor hierarchy with multiple concrete implementations).
   * **Strategy** is a **Behavioral Pattern** that typically has **one hierarchy** of interchangeable algorithms plugged into a single Context class.
2. **Design Intent:**
   * **Bridge** is architected **upfront** to prevent a domain model from coupling with platform-specific or hardware-specific implementations.
   * **Strategy** is used to encapsulate dynamic algorithm variations (e.g., sorting algorithms, payment calculations) that can be swapped at runtime.

---

### 3. How does the Bridge Pattern differ from the Adapter Pattern?
**Answer:**
* **Adapter** is used **after** systems are built. It acts as a translator between two existing, incompatible interfaces that cannot otherwise talk to each other (e.g., wrapping a legacy XML API to satisfy a modern JSON interface).
* **Bridge** is designed **upfront** before code is written. It intentionally separates an abstraction from its implementation so that both sides can be extended independently in future iterations without breaking one another.
* In short: *Adapter makes existing things work after the fact; Bridge makes things work before they are designed.*

---

### 4. In the Bridge pattern, must the Abstraction and Implementor have identical or matching method signatures?
**Answer:**
No! In fact, in most real-world designs, they have completely different method signatures.
* The **Abstraction** provides high-level, domain-oriented business operations (e.g., `Car.drive()`, `Window.draw()`, `Remote.powerOn()`).
* The **Implementor** provides low-level primitive operations (e.g., `Engine.start()`, `OSPeer.renderPixelBuffer()`, `Device.sendSignal()`).
* The Abstraction coordinates and delegates one or more low-level primitive calls from the Implementor to fulfill its high-level contracts.

---

### 5. Can the implementation be dynamically changed at runtime using the Bridge Pattern?
**Answer:**
Yes. Because the bridge is a composition reference (`protected Engine engine;` or a pointer in C++), we can provide a setter method (`setEngine(Engine e)`). 
At runtime, an application can switch the underlying implementor seamlessly (e.g., swapping a `PetrolEngine` for an `ElectricEngine`, or switching a UI window from a `LightRenderer` to a `DarkRenderer`) without re-instantiating the parent abstraction object.

---

### 6. Where is the Bridge Pattern used in production systems and enterprise frameworks?
**Answer:**
1. **Java AWT / Swing (Abstract Window Toolkit):** The high-level GUI components (`java.awt.Button`, `java.awt.Frame`) represent the Abstraction. The low-level peers (`java.awt.peer.ButtonPeer`, `LightweightPeer`) represent the Implementors, which delegate rendering to native OS APIs (Win32, X11, Cocoa).
2. **Java Database Connectivity (JDBC):** The `java.sql` interfaces (`Connection`, `Statement`) represent the Abstraction layer used by developers. The vendor-specific driver implementations (`com.mysql.cj.jdbc.Driver`, `org.postgresql.Driver`) represent the Implementor layer.
3. **Cross-Platform Graphics Engines:** In 3D engines, `MeshRenderer` is the abstraction, while `DirectXPipeline`, `VulkanPipeline`, and `MetalPipeline` are the concrete implementors.
