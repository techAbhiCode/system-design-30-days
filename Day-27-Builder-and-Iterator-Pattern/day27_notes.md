# Day 27 - Builder Pattern + Iterator Pattern

This module covers two essential Gang of Four (GoF) patterns:
1. **Builder Pattern (Creational):** Constructing complex, immutable objects step-by-step without telescoping constructors or inconsistent intermediate states.
2. **Iterator Pattern (Behavioral):** Providing a uniform interface to traverse heterogeneous collections (`LinkedList`, `BinaryTree`, `Playlist`) without exposing their underlying data structures.

---

# Part 1: Builder Design Pattern

## 1. The Problem: Constructing Complex Objects
Consider building an `HttpRequest` class with `url`, `method`, `headers`, `queryParams`, `body`, and `timeout`. Without the Builder Pattern (`WithoutBuilder.java`), you face two classic anti-patterns:

1. **The Telescoping Constructor Problem:** Creating overloaded constructors for every parameter combination (`1-arg`, `2-arg`, `3-arg`, ..., `6-arg`). This becomes unreadable, error-prone (easy to swap two `String` arguments), and hard to maintain.
2. **The Mutable Setter Problem:** Creating an empty object and calling `setMethod()`, `addHeader()`, `setBody()`.
   * The object is **mutable** and thread-unsafe.
   * The object can exist in an **inconsistent/incomplete state** (e.g., `execute()` is called before `url` is set).

---

## 2. The Three Builder Variants

### A. Simple / Classic Builder (`simpleBuilder/`)
* Uses a private/package-private constructor on `HttpRequest` and a `static` nested `HttpRequestBuilder` class.
* Every `withX(...)` method returns `this` for **fluent method chaining**.
* `build()` runs validation (e.g., throwing an exception if `url` is empty) before returning the fully constructed, consistent `HttpRequest` object.

```java
HttpRequest request = new HttpRequest.HttpRequestBuilder()
    .withUrl("https://api.example2.com")
    .withMethod("POST")
    .withHeader("Content-Type", "application/json")
    .withBody("{\"name\": \"Aditya\"}")
    .withTimeout(60)
    .build();
```

### B. Builder with Director (`builderWithDirector/`)
* Introduces a `HttpRequestDirector` class that encapsulates **reusable, standardized construction recipes** (e.g., `createGetRequest(url)`, `createJsonPostRequest(url, jsonBody)`).
* Clients get pre-configured objects in a single call while still retaining full flexibility to use `HttpRequestBuilder` directly for custom requests.

### C. Step Builder (`stepBuilder/`)
* **The Problem with Classic Builder:** What if a developer forgets to call `.withUrl(...)` or calls `.build()` prematurely? Classic Builder only catches this at **runtime**.
* **The Step Builder Solution:** Enforces a strict **compile-time sequence** of mandatory steps using chained interfaces (`UrlStep` $\rightarrow$ `MethodStep` $\rightarrow$ `HeaderStep` $\rightarrow$ `OptionalStep`).
* Each step interface returns the *next* step interface, making it impossible to call `.build()` until all mandatory fields are provided.

```mermaid
classDiagram
    class HttpRequest {
        -String url
        -String method
        -Map headers
        -Map queryParams
        -String body
        -int timeout
        +execute() void
    }

    class UrlStep {
        <<interface>>
        +withUrl(url: String) MethodStep
    }

    class MethodStep {
        <<interface>>
        +withMethod(method: String) HeaderStep
    }

    class HeaderStep {
        <<interface>>
        +withHeader(key: String, val: String) OptionalStep
    }

    class OptionalStep {
        <<interface>>
        +withBody(body: String) OptionalStep
        +withTimeout(timeout: int) OptionalStep
        +build() HttpRequest
    }

    class HttpRequestStepBuilder {
        -HttpRequest req
        +getBuilder()$ UrlStep
        +withUrl(url: String) MethodStep
        +withMethod(method: String) HeaderStep
        +withHeader(k: String, v: String) OptionalStep
        +withBody(body: String) OptionalStep
        +withTimeout(t: int) OptionalStep
        +build() HttpRequest
    }

    UrlStep <|.. HttpRequestStepBuilder
    MethodStep <|.. HttpRequestStepBuilder
    HeaderStep <|.. HttpRequestStepBuilder
    OptionalStep <|.. HttpRequestStepBuilder
    HttpRequestStepBuilder ..> HttpRequest : constructs
```

---

# Part 2: Iterator Design Pattern

## 1. The Core Concept
The **Iterator Design Pattern** is a behavioral pattern that lets you traverse elements of a collection sequentially without exposing its underlying representation (array, linked list, binary tree, hash table, or paginated API).

* **Problem:** If a client iterates over a `LinkedList` using `.next`, a `Playlist` using `.get(i)`, and a `BinaryTree` using a custom DFS stack, the client code becomes tightly coupled to each data structure's internals.
* **Solution:** Extract traversal responsibility into a dedicated `Iterator<T>` object with two simple methods: `hasNext()` and `next()`.

---

## 2. Architecture & UML Class Diagram

```mermaid
classDiagram
    class Iterable~T~ {
        <<interface>>
        +getIterator() Iterator~T~
    }

    class Iterator~T~ {
        <<interface>>
        +hasNext() boolean
        +next() T
    }

    class LinkedList {
        +int data
        +LinkedList next
        +getIterator() Iterator~Integer~
    }

    class BinaryTree {
        +int data
        +BinaryTree left
        +BinaryTree right
        +getIterator() Iterator~Integer~
    }

    class Playlist {
        +List~Song~ songs
        +addSong(s: Song)
        +getIterator() Iterator~Song~
    }

    class LinkedListIterator {
        -LinkedList current
        +hasNext() boolean
        +next() Integer
    }

    class BinaryTreeInorderIterator {
        -Deque~BinaryTree~ stk
        +hasNext() boolean
        +next() Integer
    }

    class PlaylistIterator {
        -List~Song~ vec
        -int index
        +hasNext() boolean
        +next() Song
    }

    Iterable <|.. LinkedList
    Iterable <|.. BinaryTree
    Iterable <|.. Playlist
    Iterator <|.. LinkedListIterator
    Iterator <|.. BinaryTreeInorderIterator
    Iterator <|.. PlaylistIterator
    LinkedList ..> LinkedListIterator : creates
    BinaryTree ..> BinaryTreeInorderIterator : creates
    Playlist ..> PlaylistIterator : creates
```

---

## 3. Lazy Traversal Highlight: `BinaryTreeInorderIterator`
Instead of eagerly flattening the entire tree into an $O(N)$ list upfront, `BinaryTreeInorderIterator` uses a `Deque<BinaryTree>` stack to achieve **$O(H)$ memory** (where $H$ is tree height) and **$O(1)$ amortized `next()`**:

```java
class BinaryTreeInorderIterator implements Iterator<Integer> {
    private Deque<BinaryTree> stk = new ArrayDeque<>();

    private void pushLefts(BinaryTree node) {
        while (node != null) {
            stk.push(node);
            node = node.left;
        }
    }

    public BinaryTreeInorderIterator(BinaryTree root) {
        pushLefts(root);
    }

    public boolean hasNext() {
        return !stk.isEmpty();
    }

    public Integer next() {
        BinaryTree node = stk.pop();
        int val = node.data;
        if (node.right != null) {
            pushLefts(node.right);
        }
        return val;
    }
}
```

---

## 4. Real-World Applications
1. **Builder Pattern:** `StringBuilder`, `HttpClient.newBuilder()` (Java 11+), `Stream.builder()`, Lombok `@Builder`, Retrofit/OkHttp `Request.Builder`.
2. **Iterator Pattern:** Java Collections Framework (`java.util.Iterator`, `java.lang.Iterable` powering enhanced `for-each` loops), Database ResultSet cursors, and Paginated REST API wrappers.
