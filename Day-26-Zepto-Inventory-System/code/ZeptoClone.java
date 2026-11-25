import java.util.*;

// =============================================================
// 1. Product & ProductFactory (Factory Pattern)
// =============================================================
class Product {
    private int sku;
    private String name;
    private double price;

    public Product(int id, String nm, double pr) {
        this.sku   = id;
        this.name  = nm;
        this.price = pr;
    }

    public int getSku() {
        return this.sku;
    }

    public String getName() {
        return this.name;
    }

    public double getPrice() {
        return this.price;
    }
}

class ProductFactory {
    public static Product createProduct(int sku) {
        // In production, product metadata is fetched from a catalog database/cache
        String name;
        double price;

        if (sku == 101) {
            name  = "Apple";
            price = 20;
        } else if (sku == 102) {
            name  = "Banana";
            price = 10;
        } else if (sku == 103) {
            name  = "Chocolate";
            price = 50;
        } else if (sku == 201) {
            name  = "T-Shirt";
            price = 500;
        } else if (sku == 202) {
            name  = "Jeans";
            price = 1000;
        } else {
            name  = "Item" + sku;
            price = 100;
        }
        return new Product(sku, name, price);
    }
}

// =============================================================
// 2. InventoryStore (Interface) & DbInventoryStore
// Decouples persistence storage from InventoryManager logic
// =============================================================
interface InventoryStore {
    void addProduct(Product prod, int qty);
    void removeProduct(int sku, int qty);
    int checkStock(int sku);
    List<Product> listAvailableProducts();
}

class DbInventoryStore implements InventoryStore {
    private Map<Integer, Integer> stock;     // SKU -> quantity
    private Map<Integer, Product> products;  // SKU -> Product

    public DbInventoryStore() {
        this.stock    = new HashMap<>();
        this.products = new HashMap<>();
    }

    @Override
    public void addProduct(Product prod, int qty) {
        int sku = prod.getSku();
        if (!products.containsKey(sku)) {
            products.put(sku, prod);
        }
        stock.put(sku, stock.getOrDefault(sku, 0) + qty);
    }

    @Override
    public void removeProduct(int sku, int qty) {
        if (!stock.containsKey(sku)) {
            return;
        }

        int currentQuantity   = stock.get(sku);
        int remainingQuantity = currentQuantity - qty;
        if (remainingQuantity > 0) {
            stock.put(sku, remainingQuantity);
        } else {
            stock.remove(sku);
            products.remove(sku);
        }
    }

    @Override
    public int checkStock(int sku) {
        return stock.getOrDefault(sku, 0);
    }

    @Override
    public List<Product> listAvailableProducts() {
        List<Product> available = new ArrayList<>();
        for (Map.Entry<Integer, Integer> it : stock.entrySet()) {
            int sku = it.getKey();
            int qty = it.getValue();
            if (qty > 0 && products.containsKey(sku)) {
                available.add(products.get(sku));
            }
        }
        return available;
    }
}

// =============================================================
// 3. InventoryManager
// Manages stock operations for a DarkStore via InventoryStore
// =============================================================
class InventoryManager {
    private InventoryStore store;

    public InventoryManager(InventoryStore store) {
        this.store = store;
    }

    public void addStock(int sku, int qty) {
        Product prod = ProductFactory.createProduct(sku);
        store.addProduct(prod, qty);
        System.out.println("[InventoryManager] Added SKU " + sku + " (" + prod.getName() + ") Qty " + qty);
    }

    public void removeStock(int sku, int qty) {
        store.removeProduct(sku, qty);
    }

    public int checkStock(int sku) {
        return store.checkStock(sku);
    }

    public List<Product> getAvailableProducts() {
        return store.listAvailableProducts();
    }
}

// =============================================================
// 4. Replenishment Strategy (Strategy Pattern)
// Allows pluggable stock replenishment policies per DarkStore
// =============================================================
interface ReplenishStrategy {
    void replenish(InventoryManager manager, Map<Integer, Integer> itemsToReplenish);
}

class ThresholdReplenishStrategy implements ReplenishStrategy {
    private int threshold;

    public ThresholdReplenishStrategy(int threshold) {
        this.threshold = threshold;
    }

    @Override
    public void replenish(InventoryManager manager, Map<Integer, Integer> itemsToReplenish) {
        System.out.println("[ThresholdReplenish] Checking threshold (" + threshold + ")...");
        for (Map.Entry<Integer, Integer> it : itemsToReplenish.entrySet()) {
            int sku      = it.getKey();
            int qtyToAdd = it.getValue();
            int current  = manager.checkStock(sku);
            if (current < threshold) {
                manager.addStock(sku, qtyToAdd);
                System.out.println("  -> SKU " + sku + " was " + current
                        + ", replenished by " + qtyToAdd);
            }
        }
    }
}

class WeeklyReplenishStrategy implements ReplenishStrategy {
    public WeeklyReplenishStrategy() {}

    @Override
    public void replenish(InventoryManager manager, Map<Integer, Integer> itemsToReplenish) {
        System.out.println("[WeeklyReplenish] Weekly scheduled replenishment triggered for inventory.");
        for (Map.Entry<Integer, Integer> it : itemsToReplenish.entrySet()) {
            manager.addStock(it.getKey(), it.getValue());
        }
    }
}

// =============================================================
// 5. DarkStore (Micro-Warehouse)
// =============================================================
class DarkStore {
    private String name;
    private double x, y; // Geographical coordinates
    private InventoryManager inventoryManager;
    private ReplenishStrategy replenishStrategy;

    public DarkStore(String n, double xCoord, double yCoord) {
        this.name = n;
        this.x    = xCoord;
        this.y    = yCoord;
        this.inventoryManager = new InventoryManager(new DbInventoryStore());
    }

    public double distanceTo(double ux, double uy) {
        return Math.sqrt((x - ux) * (x - ux) + (y - uy) * (y - uy));
    }

    public void runReplenishment(Map<Integer, Integer> itemsToReplenish) {
        if (replenishStrategy != null) {
            replenishStrategy.replenish(inventoryManager, itemsToReplenish);
        }
    }

    // Delegation methods to InventoryManager
    public List<Product> getAllProducts() {
        return inventoryManager.getAvailableProducts();
    }

    public int checkStock(int sku) {
        return inventoryManager.checkStock(sku);
    }

    public void removeStock(int sku, int qty) {
        inventoryManager.removeStock(sku, qty);
    }

    public void addStock(int sku, int qty) {
        inventoryManager.addStock(sku, qty);
    }

    public void setReplenishStrategy(ReplenishStrategy strategy) {
        this.replenishStrategy = strategy;
    }

    public String getName() {
        return this.name;
    }

    public double getXCoordinate() {
        return this.x;
    }

    public double getYCoordinate() {
        return this.y;
    }

    public InventoryManager getInventoryManager() {
        return this.inventoryManager;
    }
}

// =============================================================
// 6. DarkStoreManager (Singleton)
// Central registry and spatial proximity lookup for dark stores
// =============================================================
class DarkStoreManager {
    private static DarkStoreManager instance;
    private List<DarkStore> darkStores;

    private DarkStoreManager() {
        this.darkStores = new ArrayList<>();
    }

    public static synchronized DarkStoreManager getInstance() {
        if (instance == null) {
            instance = new DarkStoreManager();
        }
        return instance;
    }

    public void registerDarkStore(DarkStore ds) {
        darkStores.add(ds);
    }

    public List<DarkStore> getNearbyDarkStores(double ux, double uy, double maxDistance) {
        List<Pair<Double, DarkStore>> distList = new ArrayList<>();
        for (DarkStore ds : darkStores) {
            double d = ds.distanceTo(ux, uy);
            if (d <= maxDistance) {
                distList.add(new Pair<>(d, ds));
            }
        }
        distList.sort(Comparator.comparing(Pair::getKey));
        List<DarkStore> result = new ArrayList<>();
        for (Pair<Double, DarkStore> p : distList) {
            result.add(p.getValue());
        }
        return result;
    }
}

// Simple generic Pair utility class
class Pair<K, V> {
    private K key;
    private V value;

    public Pair(K k, V v) {
        this.key   = k;
        this.value = v;
    }

    public K getKey()   { return key; }
    public V getValue() { return value; }
}

// =============================================================
// 7. User & Cart
// =============================================================
class Cart {
    public List<Pair<Product, Integer>> items = new ArrayList<>();

    public void addItem(int sku, int qty) {
        Product prod = ProductFactory.createProduct(sku);
        items.add(new Pair<>(prod, qty));
        System.out.println("[Cart] Added SKU " + sku + " (" + prod.getName() + ") x" + qty);
    }

    public double getTotal() {
        double sum = 0.0;
        for (Pair<Product, Integer> it : items) {
            sum += (it.getKey().getPrice() * it.getValue());
        }
        return sum;
    }

    public List<Pair<Product, Integer>> getItems() {
        return items;
    }
}

class User {
    public String name;
    public double x, y;
    private Cart cart; // User owns a Cart (Composition)

    public User(String n, double xCoord, double yCoord) {
        this.name = n;
        this.x    = xCoord;
        this.y    = yCoord;
        this.cart = new Cart();
    }

    public Cart getCart() {
        return cart;
    }
}

// =============================================================
// 8. DeliveryPartner, Order & OrderManager (Singleton)
// =============================================================
class DeliveryPartner {
    public String name;

    public DeliveryPartner(String n) {
        this.name = n;
    }
}

class Order {
    private static int nextId = 1;
    public int orderId;
    public User user;
    public List<Pair<Product, Integer>> items = new ArrayList<>();
    public List<DeliveryPartner> partners = new ArrayList<>();
    public double totalAmount;

    public Order(User u) {
        this.orderId     = nextId++;
        this.user        = u;
        this.totalAmount = 0.0;
    }
}

class OrderManager {
    private static OrderManager instance;
    private List<Order> orders;

    private OrderManager() {
        this.orders = new ArrayList<>();
    }

    public static synchronized OrderManager getInstance() {
        if (instance == null) {
            instance = new OrderManager();
        }
        return instance;
    }

    public void placeOrder(User user, Cart cart) {
        System.out.println("\n[OrderManager] Placing Order for: " + user.name);

        List<Pair<Product, Integer>> requestedItems = cart.getItems();

        // 1) Find nearby dark stores within 5 KM
        double maxDist = 5.0;
        List<DarkStore> nearbyDarkStores =
                DarkStoreManager.getInstance().getNearbyDarkStores(user.x, user.y, maxDist);

        if (nearbyDarkStores.isEmpty()) {
            System.out.println("  No dark stores within 5 KM. Cannot fulfill order.");
            return;
        }

        // 2) Check if closest dark store can fulfill the entire cart
        DarkStore firstStore = nearbyDarkStores.get(0);
        boolean allInFirst = true;
        for (Pair<Product, Integer> item : requestedItems) {
            int sku = item.getKey().getSku();
            int qty = item.getValue();
            if (firstStore.checkStock(sku) < qty) {
                allInFirst = false;
                break;
            }
        }

        Order order = new Order(user);

        // Case A: Single DarkStore fulfills entire order (1 delivery partner)
        if (allInFirst) {
            System.out.println("  All items available at closest store: " + firstStore.getName());

            for (Pair<Product, Integer> item : requestedItems) {
                int sku = item.getKey().getSku();
                int qty = item.getValue();
                firstStore.removeStock(sku, qty);
                order.items.add(new Pair<>(item.getKey(), qty));
            }

            order.totalAmount = cart.getTotal();
            order.partners.add(new DeliveryPartner("Partner1"));
            System.out.println("  Assigned Delivery Partner: Partner1");
        }
        // Case B: Split order across multiple nearby DarkStores
        else {
            System.out.println("  Splitting order across multiple nearby dark stores...");
            Map<Integer, Integer> remainingItems = new HashMap<>();
            for (Pair<Product, Integer> item : requestedItems) {
                int sku = item.getKey().getSku();
                remainingItems.put(sku, remainingItems.getOrDefault(sku, 0) + item.getValue());
            }

            int partnerId = 1;
            for (DarkStore store : nearbyDarkStores) {
                if (remainingItems.isEmpty()) break;
                System.out.println("   Checking: " + store.getName());

                List<Integer> fulfilledSkus = new ArrayList<>();
                boolean tookFromThisStore = false;

                for (Map.Entry<Integer, Integer> entry : remainingItems.entrySet()) {
                    int sku          = entry.getKey();
                    int qtyNeeded    = entry.getValue();
                    int availableQty = store.checkStock(sku);

                    if (availableQty <= 0) continue;

                    int takenQty = Math.min(availableQty, qtyNeeded);
                    store.removeStock(sku, takenQty);
                    tookFromThisStore = true;

                    System.out.println("     " + store.getName() + " supplies SKU " + sku
                            + " x" + takenQty);
                    order.items.add(new Pair<>(ProductFactory.createProduct(sku), takenQty));

                    if (qtyNeeded > takenQty) {
                        remainingItems.put(sku, qtyNeeded - takenQty);
                    } else {
                        fulfilledSkus.add(sku);
                    }
                }

                for (int sku : fulfilledSkus) {
                    remainingItems.remove(sku);
                }

                if (tookFromThisStore) {
                    String pname = "Partner" + partnerId++;
                    order.partners.add(new DeliveryPartner(pname));
                    System.out.println("     Assigned: " + pname + " for " + store.getName());
                }
            }

            if (!remainingItems.isEmpty()) {
                System.out.println("  Could not fulfill remaining items (out of stock nearby):");
                for (Map.Entry<Integer, Integer> entry : remainingItems.entrySet()) {
                    System.out.println("    SKU " + entry.getKey() + " x" + entry.getValue());
                }
            }

            double sum = 0;
            for (Pair<Product, Integer> it : order.items) {
                sum += it.getKey().getPrice() * it.getValue();
            }
            order.totalAmount = sum;
        }

        // Print Order Summary
        System.out.println("\n[OrderManager] Order #" + order.orderId + " Summary:");
        System.out.println("  User: " + user.name + "\n  Items:");
        for (Pair<Product, Integer> item : order.items) {
            System.out.println("    SKU " + item.getKey().getSku()
                    + " (" + item.getKey().getName() + ") x" + item.getValue()
                    + " @ Rs " + item.getKey().getPrice());
        }
        System.out.println("  Total: Rs " + order.totalAmount + "\n  Partners:");
        for (DeliveryPartner dp : order.partners) {
            System.out.println("    " + dp.name);
        }
        System.out.println();

        orders.add(order);
    }

    public List<Order> getAllOrders() {
        return orders;
    }
}

// =============================================================
// 9. ZeptoHelper (Facade) & Main Driver
// =============================================================
class ZeptoHelper {
    public static void showAllItems(User user) {
        System.out.println("\n[Zepto] All Available products within 5 KM for " + user.name + ":");
        DarkStoreManager dsManager = DarkStoreManager.getInstance();
        List<DarkStore> nearbyStores = dsManager.getNearbyDarkStores(user.x, user.y, 5.0);
        Map<Integer, Double> skuToPrice = new HashMap<>();
        Map<Integer, String> skuToName  = new HashMap<>();

        for (DarkStore ds : nearbyStores) {
            for (Product product : ds.getAllProducts()) {
                int sku = product.getSku();
                if (!skuToPrice.containsKey(sku)) {
                    skuToPrice.put(sku, product.getPrice());
                    skuToName.put(sku, product.getName());
                }
            }
        }

        for (Map.Entry<Integer, Double> entry : skuToPrice.entrySet()) {
            System.out.println("  SKU " + entry.getKey() + " - "
                    + skuToName.get(entry.getKey())
                    + " @ Rs " + entry.getValue());
        }
    }

    public static void initialize() {
        DarkStoreManager dsManager = DarkStoreManager.getInstance();

        // DarkStore A
        DarkStore darkStoreA = new DarkStore("DarkStoreA", 0.0, 0.0);
        darkStoreA.setReplenishStrategy(new ThresholdReplenishStrategy(3));
        System.out.println("\nAdding stocks in DarkStoreA...");
        darkStoreA.addStock(101, 5);
        darkStoreA.addStock(102, 2);

        // DarkStore B
        DarkStore darkStoreB = new DarkStore("DarkStoreB", 4.0, 1.0);
        darkStoreB.setReplenishStrategy(new ThresholdReplenishStrategy(3));
        System.out.println("\nAdding stocks in DarkStoreB...");
        darkStoreB.addStock(101, 3);
        darkStoreB.addStock(103, 10);

        // DarkStore C
        DarkStore darkStoreC = new DarkStore("DarkStoreC", 2.0, 3.0);
        darkStoreC.setReplenishStrategy(new ThresholdReplenishStrategy(3));
        System.out.println("\nAdding stocks in DarkStoreC...");
        darkStoreC.addStock(102, 5);
        darkStoreC.addStock(201, 7);

        dsManager.registerDarkStore(darkStoreA);
        dsManager.registerDarkStore(darkStoreB);
        dsManager.registerDarkStore(darkStoreC);
    }
}

public class ZeptoClone {
    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("      ZEPTO QUICK-COMMERCE INVENTORY SYSTEM       ");
        System.out.println("==================================================");

        // 1) Initialize Dark Stores and Inventories
        ZeptoHelper.initialize();

        // 2) User arrives on platform at location (1.0, 1.0)
        User user = new User("Aditya", 1.0, 1.0);
        System.out.println("\nUser " + user.name + " logged in at (" + user.x + ", " + user.y + ")");

        // 3) Browse aggregated catalog from dark stores within 5 KM
        ZeptoHelper.showAllItems(user);

        // 4) User adds items to cart
        System.out.println("\nAdding items to cart...");
        Cart cart = user.getCart();
        cart.addItem(101, 4); // Apple x4
        cart.addItem(102, 3); // Banana x3
        cart.addItem(103, 2); // Chocolate x2

        // 5) Place Order (triggers multi-store split fulfillment)
        OrderManager.getInstance().placeOrder(user, cart);

        // 6) Trigger automated threshold replenishment on DarkStoreA
        System.out.println("--- Running Automated Replenishment on DarkStoreA ---");
        DarkStore storeA = DarkStoreManager.getInstance().getNearbyDarkStores(0.0, 0.0, 1.0).get(0);
        Map<Integer, Integer> replenishMap = new HashMap<>();
        replenishMap.put(101, 10);
        replenishMap.put(102, 10);
        storeA.runReplenishment(replenishMap);

        System.out.println("\n=== Demo Complete ===");
    }
}
