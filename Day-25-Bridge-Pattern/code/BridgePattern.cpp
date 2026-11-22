// =============================================================
// Day 25 - Bridge Design Pattern Implementation in C++
// Example: Car (Abstraction) <---> Engine (Implementor)
// =============================================================

#include <iostream>
#include <string>

using namespace std;

// -------------------------------------------------------------
// 1. Implementation Hierarchy: Engine Interface (Low-Level Layer)
// Defines the primitive operations
// -------------------------------------------------------------
class Engine {
public:
    virtual void start() = 0;
    virtual ~Engine() {}
};

// -------------------------------------------------------------
// Concrete Implementors (Low-Level Layer)
// -------------------------------------------------------------
class PetrolEngine : public Engine {
public:
    void start() override {
        cout << "Petrol engine starting with spark ignition!" << endl;
    }
};

class DieselEngine : public Engine {
public:
    void start() override {
        cout << "Diesel engine roaring to life with compression ignition!" << endl;
    }
};

class ElectricEngine : public Engine {
public:
    void start() override {
        cout << "Electric engine powering up silently with battery pack!" << endl;
    }
};

// -------------------------------------------------------------
// 2. Abstraction Hierarchy: Car Base Class (High-Level Layer)
// Holds a pointer (The Bridge) to the Engine implementor
// -------------------------------------------------------------
class Car {
protected:
    Engine* engine; // The Bridge
public:
    Car(Engine* e) : engine(e) {}
    virtual ~Car() {}

    void setEngine(Engine* e) {
        engine = e;
    }

    virtual void drive() = 0;
};

// -------------------------------------------------------------
// Refined Abstractions (High-Level Layer)
// -------------------------------------------------------------
class Sedan : public Car {
public:
    Sedan(Engine* e) : Car(e) {}

    void drive() override {
        cout << "[Sedan] ";
        engine->start();
        cout << "Cruising smoothly in a Sedan on the expressway.\n" << endl;
    }
};

class SUV : public Car {
public:
    SUV(Engine* e) : Car(e) {}

    void drive() override {
        cout << "[SUV] ";
        engine->start();
        cout << "Conquering rough terrain in an SUV off-road.\n" << endl;
    }
};

// -------------------------------------------------------------
// 3. Client Driver Code
// -------------------------------------------------------------
int main() {
    cout << "==================================================" << endl;
    cout << "         BRIDGE DESIGN PATTERN DEMO (CAR-ENGINE)  " << endl;
    cout << "==================================================" << endl << endl;

    // 1. Create Engine implementations on the heap
    Engine* petrolEng = new PetrolEngine();
    Engine* dieselEng = new DieselEngine();
    Engine* electricEng = new ElectricEngine();

    // 2. Create Car abstractions, injecting Engine implementations via the Bridge
    Car* petrolSedan = new Sedan(petrolEng);
    Car* electricSUV = new SUV(electricEng);
    Car* dieselSUV = new SUV(dieselEng);

    // 3. Use the cars
    petrolSedan->drive();
    electricSUV->drive();
    dieselSUV->drive();

    // 4. Demonstrate dynamic runtime swapping via the Bridge
    cout << "--- Dynamic Engine Swap at Runtime ---" << endl;
    cout << "Swapping petrolSedan engine to ElectricEngine..." << endl;
    petrolSedan->setEngine(electricEng);
    petrolSedan->drive();

    // Clean up
    delete petrolSedan;
    delete electricSUV;
    delete dieselSUV;
    delete petrolEng;
    delete dieselEng;
    delete electricEng;

    return 0;
}
