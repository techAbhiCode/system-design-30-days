# Day 26 - Low-Level Design (LLD) of Zepto Inventory System (Quick Commerce)

## 1. Introduction & Quick Commerce Context
Quick-commerce platforms like **Zepto**, **Blinkit**, and **Swiggy Instamart** promise **10-minute delivery** of groceries and essentials. Unlike traditional e-commerce (Amazon/Flipkart), which ships from massive centralized warehouses on city outskirts, quick-commerce relies on **Dark Stores**—micro-warehouses distributed densely across neighborhoods (typically serving a 2–5 km radius).

Designing the **Zepto Inventory & Order Fulfillment System** requires solving several intersecting LLD challenges:
* **Geo-Proximity Discovery:** Aggregating catalog availability across all dark stores within a user's delivery radius.
* **Inventory Persistence Decoupling:** Separating business inventory logic from underlying storage mechanisms (in-memory, SQL, Redis).
* **Order Fulfillment & Multi-Store Splitting:** Fulfilling an order from the nearest single dark store when possible, or intelligently splitting the order across multiple nearby dark stores (with multiple delivery partners) when stock is fragmented.
* **Automated Stock Replenishment:** Pluggable restocking strategies (e.g., threshold-based vs. scheduled weekly restocking).

---

## 2. Requirements Gathering

### Functional Requirements
1. **Dark Store Management:** Register micro-warehouses with geographical coordinates $(x, y)$ and query nearby dark stores within a maximum radius (e.g., 5 km), sorted by distance.
2. **Catalog Discovery:** Display all unique available products across nearby dark stores to a user.
3. **Cart Management:** Users can add products by SKU and quantity to their shopping cart.
4. **Order Placement & Fulfillment:**
   * If the **closest** dark store has all requested items in stock, fulfill the entire order from that store with a single `DeliveryPartner`.
   * Otherwise, **split the order** across nearby dark stores in order of proximity, assigning a `DeliveryPartner` per participating store.
   * Report any unfulfilled items if nearby stores lack sufficient stock.
5. **Inventory Replenishment:** Support configurable restocking policies per dark store (e.g., replenish when stock drops below a threshold, or on a weekly schedule).

### Non-Functional Requirements
* **Extensibility (OCP):** Easy to add new replenishment algorithms or swap `InventoryStore` backends (e.g., Redis/PostgreSQL) without modifying `DarkStore` or `InventoryManager`.
* **Low Latency:** Proximity lookups and stock checks must be fast enough for real-time browsing and checkout.
* **Loose Coupling:** `OrderManager`, `DarkStore`, and `InventoryStore` should communicate through clean interfaces and managers.

---

## 3. Core Entities & Domain Models

* **`Product`:** Immutable catalog item containing `sku`, `name`, and `price`.
* **`InventoryStore` & `DbInventoryStore`:** Storage abstraction holding `SKU -> quantity` and `SKU -> Product` mappings.
* **`InventoryManager`:** Wraps an `InventoryStore` to provide domain operations (`addStock`, `removeStock`, `checkStock`, `getAvailableProducts`).
* **`DarkStore`:** Represents a neighborhood micro-warehouse with coordinates $(x, y)$, an `InventoryManager`, and a `ReplenishStrategy`.
* **`User` & `Cart`:** Strict composition (`User` owns a `Cart` containing `Pair<Product, Integer>` items).
* **`Order` & `DeliveryPartner`:** Tracks fulfilled items, assigned delivery partners, and computed total amount.

---

## 4. Design Patterns Applied

| Pattern | Component | Purpose |
| :--- | :--- | :--- |
| **Factory Pattern** | `ProductFactory` | Centralizes `Product` creation by SKU, decoupling callers from catalog/DB lookup details. |
| **Strategy Pattern** | `ReplenishStrategy` (`ThresholdReplenishStrategy`, `WeeklyReplenishStrategy`) | Allows each `DarkStore` to dynamically swap or configure its stock replenishment algorithm at runtime. |
| **Singleton Pattern** | `DarkStoreManager`, `OrderManager` | Ensures a single centralized registry for all dark stores and all placed orders across the application. |
| **Repository / Bridge-like Decoupling** | `InventoryManager` $\leftrightarrow$ `InventoryStore` | Separates high-level inventory operations from low-level persistence (`DbInventoryStore`), making storage swappable. |
| **Facade Pattern** | `ZeptoHelper` | Provides simplified high-level operations (`initialize()`, `showAllItems()`) hiding dark-store aggregation complexity from the client. |

---

## 5. Architecture & UML Class Diagram

```mermaid
classDiagram
    class Product {
        -int sku
        -String name
        -double price
        +getSku() int
        +getName() String
        +getPrice() double
    }

    class ProductFactory {
        +createProduct(sku: int)$ Product
    }

    class InventoryStore {
        <<interface>>
        +addProduct(prod: Product, qty: int)*
        +removeProduct(sku: int, qty: int)*
        +checkStock(sku: int)* int
        +listAvailableProducts()* List~Product~
    }

    class DbInventoryStore {
        -Map~Integer, Integer~ stock
        -Map~Integer, Product~ products
        +addProduct(prod: Product, qty: int)
        +removeProduct(sku: int, qty: int)
        +checkStock(sku: int) int
        +listAvailableProducts() List~Product~
    }

    class InventoryManager {
        -InventoryStore store
        +addStock(sku: int, qty: int)
        +removeStock(sku: int, qty: int)
        +checkStock(sku: int) int
        +getAvailableProducts() List~Product~
    }

    class ReplenishStrategy {
        <<interface>>
        +replenish(manager: InventoryManager, items: Map)*
    }

    class ThresholdReplenishStrategy {
        -int threshold
        +replenish(manager: InventoryManager, items: Map)
    }

    class WeeklyReplenishStrategy {
        +replenish(manager: InventoryManager, items: Map)
    }

    class DarkStore {
        -String name
        -double x, y
        -InventoryManager inventoryManager
        -ReplenishStrategy replenishStrategy
        +distanceTo(ux: double, uy: double) double
        +runReplenishment(items: Map)
        +checkStock(sku: int) int
        +removeStock(sku: int, qty: int)
        +addStock(sku: int, qty: int)
    }

    class DarkStoreManager {
        <<Singleton>>
        -DarkStoreManager instance$
        -List~DarkStore~ darkStores
        +getInstance()$ DarkStoreManager
        +registerDarkStore(ds: DarkStore)
        +getNearbyDarkStores(ux: double, uy: double, maxDist: double) List~DarkStore~
    }

    class OrderManager {
        <<Singleton>>
        -OrderManager instance$
        -List~Order~ orders
        +getInstance()$ OrderManager
        +placeOrder(user: User, cart: Cart)
    }

    InventoryStore <|.. DbInventoryStore
    InventoryManager o-- InventoryStore : uses
    ReplenishStrategy <|.. ThresholdReplenishStrategy
    ReplenishStrategy <|.. WeeklyReplenishStrategy
    DarkStore *-- InventoryManager : owns
    DarkStore o-- ReplenishStrategy : uses
    DarkStoreManager o-- DarkStore : manages
    OrderManager ..> DarkStoreManager : queries nearby stores
    InventoryManager ..> ProductFactory : creates products
```

---

## 6. Order Fulfillment Sequence Flow (Single vs. Split Store)

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant OM as OrderManager (Singleton)
    participant DSM as DarkStoreManager (Singleton)
    participant DS1 as DarkStoreA (Closest)
    participant DS2 as DarkStoreC (2nd Closest)

    User->>OM: placeOrder(user, cart)
    OM->>DSM: getNearbyDarkStores(user.x, user.y, 5.0)
    DSM-->>OM: [DarkStoreA, DarkStoreC, DarkStoreB]

    OM->>DS1: checkStock(all cart SKUs)
    alt All items available in DarkStoreA
        OM->>DS1: removeStock(sku, qty)
        OM->>OM: Assign Partner1, create Order
    else Insufficient stock in DarkStoreA (Split Order)
        loop For each DarkStore in proximity order
            OM->>DS1: checkStock & removeStock(availableQty)
            OM->>OM: Assign Partner1 for DarkStoreA
            OM->>DS2: checkStock & removeStock(remainingQty)
            OM->>OM: Assign Partner2 for DarkStoreC
        end
    end
    OM-->>User: Order Summary & Assigned Partners
```

---

## 7. Java Implementation Highlights

### Multi-Store Split Fulfillment (`OrderManager.java`)
When the closest dark store cannot satisfy the entire cart, `OrderManager` greedily iterates through `nearbyDarkStores` (already sorted by Euclidean distance), deducting `Math.min(availableQty, qtyNeeded)` from each store and assigning a `DeliveryPartner` only if items were actually picked from that store:

```java
int takenQty = Math.min(availableQty, qtyNeeded);
store.removeStock(sku, takenQty);
tookFromThisStore = true;
order.items.add(new Pair<>(ProductFactory.createProduct(sku), takenQty));
```

### Pluggable Stock Replenishment (`ThresholdReplenishStrategy.java`)
Each `DarkStore` delegates restocking to its injected `ReplenishStrategy`, keeping threshold rules completely decoupled from store management:

```java
if (current < threshold) {
    manager.addStock(sku, qtyToAdd);
}
```

---

## 8. Production & High-Level Design (HLD) Extensions

1. **Spatial Indexing ($O(\log N)$ vs. $O(N)$):**
   * Our LLD iterates through all dark stores to compute Euclidean distance ($O(N)$).
   * In production, store locations are indexed using **Geohashing**, **Google S2 Geometry**, **QuadTrees**, or **Redis Geo (`GEORADIUS`)** so nearby dark stores are retrieved in sub-millisecond time.
2. **Inventory Concurrency & Overselling Prevention:**
   * If two users attempt to buy the last unit of SKU `102` simultaneously, naive `checkStock()` followed by `removeStock()` causes a race condition.
   * **Solution:** Use **Redis atomic Lua scripts (`DECRBY` with >= 0 guard)** for soft inventory reservation during checkout, backed by **Optimistic Locking (`version` column)** in PostgreSQL.
3. **Minimizing Order Splits:**
   * Splitting an order across 3 dark stores requires 3 delivery riders and hurts unit economics.
   * Production systems prioritize the **minimum-split store** (the closest store that can fulfill the *entire* cart, even if it is 0.5 km farther than the absolute nearest store) before falling back to multi-store splitting.
4. **Event-Driven Replenishment:**
   * Instead of manual `runReplenishment()` calls, every `removeStock()` emits an `InventoryUpdatedEvent` to **Apache Kafka**. A dedicated Replenishment Consumer monitors thresholds in real time and triggers automated purchase orders to central mother-warehouses.
