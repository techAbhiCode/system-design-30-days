# 6 Essential Interview Questions: Day 26 (Zepto Inventory System LLD)

### 1. Why did you separate `InventoryManager` from `InventoryStore` instead of putting the `HashMap` directly inside `DarkStore`?
**Answer:**
Separating `InventoryManager` (business operations) from `InventoryStore` (storage interface) follows the **Dependency Inversion Principle (DIP)** and **Single Responsibility Principle (SRP)**:
* `DarkStore` focuses on store identity, geo-location, and replenishment orchestration.
* `InventoryManager` handles stock business rules (e.g., fetching product metadata via `ProductFactory`, logging, and stock validation).
* `InventoryStore` abstracts *where* and *how* stock is persisted. Today it is `DbInventoryStore` (in-memory `HashMap`), and tomorrow we can swap in `RedisInventoryStore` or `PostgresInventoryStore` without modifying `DarkStore` or `InventoryManager`.

---

### 2. How does your design handle multi-store order splitting, and what is a key optimization you would add in production?
**Answer:**
In `OrderManager.placeOrder()`:
1. It first checks if the **nearest** dark store (`nearbyDarkStores.get(0)`) has sufficient stock for every item in the cart. If yes, it fulfills the order with a single `DeliveryPartner`.
2. If not, it iterates through `nearbyDarkStores` in ascending order of distance, greedily taking `Math.min(availableQty, qtyNeeded)` from each store and assigning a dedicated `DeliveryPartner` per store used.
* **Production Optimization:** Greedy splitting minimizes distance per item but can increase delivery cost by spawning multiple riders. In production, we first search for **any** dark store within the 5 km radius that can fulfill 100% of the cart (even if it's the 2nd closest) before resorting to a multi-store split.

---

### 3. How do you prevent race conditions and overselling when multiple users order the last item in a DarkStore simultaneously?
**Answer:**
In a multi-threaded or distributed backend, calling `checkStock()` and then `removeStock()` is not atomic and causes a **check-then-act race condition** (overselling).
* **Single-Node LLD Fix:** Use fine-grained locking (e.g., per-SKU `ReentrantLock` or `ConcurrentHashMap.compute()`) inside `DbInventoryStore.removeProduct()` so stock check and deduction happen atomically.
* **Distributed Production Fix:** Use **Redis Lua scripts** to atomically check and reserve stock (`DECRBY` only if `stock >= qty`) with a 5-minute TTL during checkout, combined with **Optimistic Locking (`version` column)** in the relational database on final payment confirmation.

---

### 4. `DarkStoreManager.getNearbyDarkStores()` currently scans every registered store ($O(N)$). How would you scale this to thousands of dark stores nationwide?
**Answer:**
Linearly computing Euclidean distance across thousands of stores on every user request does not scale. In production, we use **Spatial Indexing**:
* **Geohashing / Redis GEO:** Index all dark store coordinates using `GEOADD` and query nearby stores in $O(\log N + M)$ using `GEOSEARCH` within a 5 km radius.
* **QuadTree / Google S2 Geometry:** Partition the map into hierarchical spatial cells so lookups only inspect stores within neighboring grid cells rather than the entire country.
* Furthermore, use the **Haversine formula** (or road-network routing ETA via OSRM/Google Maps) instead of flat Euclidean distance.

---

### 5. Why did you apply the Strategy Pattern for stock replenishment (`ReplenishStrategy`)?
**Answer:**
Different dark stores and product categories require different restocking behaviors:
* Fast-moving perishables (milk, bread, bananas) need a `ThresholdReplenishStrategy` that triggers immediate restocking whenever stock falls below a safety buffer.
* Slow-moving non-perishables (apparel, electronics) may use a `WeeklyReplenishStrategy` or predictive ML-demand strategy.
Using the `ReplenishStrategy` interface allows each `DarkStore` to configure and swap its replenishment policy independently at runtime without modifying `DarkStore` (**Open/Closed Principle**).

---

### 6. Notice `OrderManager` and `DarkStoreManager` are Singletons. What happens if `DarkStoreManager` has concurrent reads and writes, or if we test them in unit tests?
**Answer:**
* **Concurrency:** Using `synchronized` on `getInstance()` ensures thread-safe lazy initialization, or we can use **Double-Checked Locking** with `volatile`. Additionally, `darkStores` and `orders` lists should use thread-safe collections (e.g., `CopyOnWriteArrayList` or `ReadWriteLock`) so concurrent order placements and store registrations don't throw `ConcurrentModificationException`.
* **Testability:** Hardcoded Singletons make unit testing harder because state leaks between tests. In production frameworks like Spring Boot, these managers are managed as **Spring Singleton Beans** with **Constructor Dependency Injection**, allowing tests to inject mock `DarkStoreManager` or fresh instances easily.
