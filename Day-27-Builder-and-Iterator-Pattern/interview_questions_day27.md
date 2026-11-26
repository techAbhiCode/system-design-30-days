# 6 Essential Interview Questions: Day 27 (Builder + Iterator Pattern)

### 1. What is the Telescoping Constructor Problem, and how does the Builder Pattern solve it?
**Answer:**
The Telescoping Constructor Problem occurs when a class has many optional and mandatory fields, forcing developers to write multiple overloaded constructors (`1-arg`, `2-arg`, ..., `N-arg`). This leads to unreadable calls like `new HttpRequest(url, null, 30, null, body)` and makes it easy to accidentally swap parameters of the same type.
The **Builder Pattern** solves this by delegating object assembly to a dedicated `Builder` with fluent, self-documenting methods (`.withUrl(...)`, `.withMethod(...)`), validating invariants inside `.build()`, and returning a consistent, immutable target object.

---

### 2. When should you choose a Step Builder over a Classic Builder or a Director?
**Answer:**
* **Classic Builder:** Best when most fields are optional or have sensible defaults, and runtime validation in `build()` is sufficient.
* **Builder with Director:** Best when you want to encapsulate common, standardized presets (e.g., `createJsonPostRequest()` vs. `createGetRequest()`) so clients don't repeat boilerplate builder chains.
* **Step Builder:** Best when certain fields are **strictly mandatory** and must be supplied in a specific order. By returning distinct step interfaces (`UrlStep` $\rightarrow$ `MethodStep` $\rightarrow$ `HeaderStep` $\rightarrow$ `OptionalStep`), the compiler itself prevents calling `.build()` until all required parameters are provided.

---

### 3. How does the Builder Pattern help achieve immutability and thread safety?
**Answer:**
If you use setters (`setUrl()`, `setBody()`) on a target object, the object remains mutable and can be left in a partially constructed state if accessed by another thread mid-configuration. With the Builder Pattern, all configuration happens inside the temporary, thread-local `Builder` instance. Once `.build()` completes validation and returns the target object (with a private constructor and no public setters), the resulting object is **immutable** and inherently **thread-safe**.

---

### 4. Why use the Iterator Pattern instead of letting clients traverse collections directly?
**Answer:**
1. **Encapsulation:** Clients do not need to know whether a collection is backed by an `ArrayList`, a `LinkedList`, or a `BinaryTree`. You can swap the underlying data structure without breaking client traversal code (**Open/Closed Principle**).
2. **Multiple Simultaneous Traversals:** Multiple `Iterator` instances can traverse the same collection independently at different positions because traversal state (`current` pointer, `index`, or `Deque` stack) lives inside the iterator, not the collection.
3. **Multiple Traversal Orders:** A single `BinaryTree` can expose `getInorderIterator()`, `getPreorderIterator()`, or `getLevelOrderIterator()` cleanly.

---

### 5. How does `BinaryTreeInorderIterator` achieve $O(H)$ space complexity instead of $O(N)$?
**Answer:**
An eager approach flattens all $N$ tree nodes into a list during construction, taking $O(N)$ memory and $O(N)$ upfront time even if the caller only wants the first 3 elements. `BinaryTreeInorderIterator` performs **lazy evaluation** using a stack (`Deque`) that only stores the current left-spine path from the root, bounding memory to $O(H)$ (tree height) with $O(1)$ amortized time per `next()` call.

---

### 6. What is the difference between Fail-Fast and Fail-Safe Iterators in Java?
**Answer:**
* **Fail-Fast Iterators** (e.g., `ArrayList`, `HashMap`): Maintain a `modCount` counter. If the underlying collection is structurally modified while iterating (outside the iterator's own `remove()`), they immediately throw a `ConcurrentModificationException`.
* **Fail-Safe Iterators** (e.g., `CopyOnWriteArrayList`, `ConcurrentHashMap`): Either iterate over a snapshot copy of the array or use weakly consistent views, allowing concurrent modifications without throwing `ConcurrentModificationException` (at the cost of extra memory or slightly stale reads).
