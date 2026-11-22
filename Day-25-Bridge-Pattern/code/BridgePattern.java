// =============================================================
// Day 25 - Bridge Design Pattern Implementation in Java
// Example: Car (Abstraction) <---> Engine (Implementor)
// =============================================================

// -------------------------------------------------------------
// 1. Implementation Hierarchy: Engine Interface (Low-Level Layer)
// Defines the primitive operations that can be implemented differently
// -------------------------------------------------------------
interface Engine {
    void start();
}

// -------------------------------------------------------------
// Concrete Implementors (Low-Level Layer)
// Each class provides a specific engine implementation
// -------------------------------------------------------------
class PetrolEngine implements Engine {
    @Override
    public void start() {
        System.out.println("Petrol engine starting with spark ignition!");
    }
}

class DieselEngine implements Engine {
    @Override
    public void start() {
        System.out.println("Diesel engine roaring to life with compression ignition!");
    }
}

class ElectricEngine implements Engine {
    @Override
    public void start() {
        System.out.println("Electric engine powering up silently with battery pack!");
    }
}

// -------------------------------------------------------------
// 2. Abstraction Hierarchy: Car Base Class (High-Level Layer)
// Holds a reference (The Bridge) to the Engine implementor
// -------------------------------------------------------------
abstract class Car {
    // The Bridge: Composition reference to the Implementor hierarchy
    protected Engine engine;

    public Car(Engine engine) {
        this.engine = engine;
    }

    // Dynamic runtime bridge switching
    public void setEngine(Engine engine) {
        this.engine = engine;
    }

    public abstract void drive();
}

// -------------------------------------------------------------
// Refined Abstractions (High-Level Layer)
// Extends the business concept with specific car body types
// -------------------------------------------------------------
class Sedan extends Car {
    public Sedan(Engine engine) {
        super(engine);
    }

    @Override
    public void drive() {
        System.out.print("[Sedan] ");
        engine.start();
        System.out.println("Cruising smoothly in a Sedan on the expressway.\n");
    }
}

class SUV extends Car {
    public SUV(Engine engine) {
        super(engine);
    }

    @Override
    public void drive() {
        System.out.print("[SUV] ");
        engine.start();
        System.out.println("Conquering rough terrain in an SUV off-road.\n");
    }
}

// -------------------------------------------------------------
// 3. Client Driver Code
// -------------------------------------------------------------
public class BridgePattern {
    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("         BRIDGE DESIGN PATTERN DEMO (CAR-ENGINE)  ");
        System.out.println("==================================================\n");

        // 1. Instantiate concrete implementors (Engines)
        Engine petrol = new PetrolEngine();
        Engine diesel = new DieselEngine();
        Engine electric = new ElectricEngine();

        // 2. Pair any Car abstraction with any Engine implementor via the Bridge
        Car petrolSedan = new Sedan(petrol);
        Car electricSUV = new SUV(electric);
        Car dieselSUV = new SUV(diesel);

        // 3. Execute high-level operations
        petrolSedan.drive();
        electricSUV.drive();
        dieselSUV.drive();

        // 4. Demonstrate dynamic runtime swapping via the Bridge
        System.out.println("--- Dynamic Engine Swap at Runtime ---");
        System.out.println("Swapping petrolSedan engine to ElectricEngine...");
        petrolSedan.setEngine(electric);
        petrolSedan.drive();
    }
}
