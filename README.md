# Cloud-Powered Inventory Management System

Two independent Java applications that share a single cloud datastore, demonstrating real-time synchronisation and event-driven architecture in a distributed system.

One process manages inventory through an interactive CLI. The other listens to the same Firestore collection and prints every change the moment it happens. Run them in separate terminals and a product added in one appears instantly in the other, with no polling and no direct communication between the two processes.

Built as Project 3 for COSC 3657 Distributed Systems at Nipissing University.

---

## Table of Contents

- [What it demonstrates](#what-it-demonstrates)
- [Architecture](#architecture)
- [The two applications](#the-two-applications)
- [Data model](#data-model)
- [Running it](#running-it)
- [Sample session](#sample-session)
- [Tech stack](#tech-stack)
- [Limitations](#limitations)

---

## What it demonstrates

The interesting property here is that `InventoryManager` and `InventoryMonitor` never talk to each other. They have no shared memory, no socket, no message queue between them. Both connect independently to Firestore, and coordination emerges entirely from the datastore pushing change events to whoever is subscribed.

That is the distributed-systems point the project is making:

- **Event-driven architecture** — the monitor reacts to change notifications rather than polling on a timer
- **Real-time synchronisation** — Firestore pushes over a persistent connection, so latency is perceptually instant
- **Distributed data consistency** — Firestore's transactional guarantees keep both processes seeing the same state
- **Separation of compute and storage** — no local database; all state lives in Google's infrastructure
- **Service-account authentication** — server-to-server auth via signed JWTs, no interactive login

---

## Architecture

```
┌──────────────────────┐         ┌──────────────────────┐
│  InventoryManager    │         │  InventoryMonitor    │
│  (Terminal 1)        │         │  (Terminal 2)        │
│                      │         │                      │
│  · add product       │         │  · snapshot listener │
│  · update quantity   │         │  · ADDED handler     │
│  · view all          │         │  · MODIFIED handler  │
│  · delete product    │         │  · REMOVED handler   │
└──────────┬───────────┘         └───────────▲──────────┘
           │ writes                          │ push events
           │                                 │
           └────────────┬────────────────────┘
                        ▼
           ┌────────────────────────────┐
           │   Firebase Firestore        │
           │   collection: inventory     │
           │   · auto-replicated         │
           │   · ACID transactions       │
           │   · real-time push          │
           └────────────────────────────┘
```

Both processes authenticate with the same service account and target the same `inventory` collection. The manager performs CRUD; the monitor holds a `ListenerRegistration` and receives `DocumentChange` events.

---

## The two applications

### InventoryManager (272 lines)

A menu-driven console application for CRUD operations.

| Option | Method | Behaviour |
|---|---|---|
| 1 | `addProduct()` | prompts for ID, name, quantity, price; writes a document with a `lastUpdated` timestamp |
| 2 | `updateQuantity()` | verifies the document exists before updating, so a typo cannot create a phantom record |
| 3 | `viewAllProducts()` | retrieves and prints the whole collection as a formatted table |
| 4 | `deleteProduct()` | existence check, then delete |
| 5 | exit | closes the session cleanly |

Every Firestore call uses `.get()` on the returned `ApiFuture`, forcing the operation to complete before the program continues. Without this the CLI would report success before the write had actually landed.

Both mutating operations check `document.exists()` first. That check is why a failed update produces `Product not found!` and, importantly, produces **no event** in the monitor — the error path never touches the database.

### InventoryMonitor (203 lines)

A long-running listener. `startMonitoring()` registers a Firestore `addSnapshotListener`, which opens a persistent connection and delivers a `QuerySnapshot` on every change to the collection.

Changes are routed by type:

| Change type | Handler | Output |
|---|---|---|
| `ADDED` | `handleAdded()` | `[HH:mm:ss] NEW PRODUCT ADDED` + full details |
| `MODIFIED` | `handleModified()` | `[HH:mm:ss] PRODUCT UPDATED` + new values |
| `REMOVED` | `handleRemoved()` | `[HH:mm:ss] PRODUCT DELETED` + ID and name |

The process stays alive with `Thread.currentThread().join()`, keeping the listener connection open indefinitely until interrupted.

---

## Data model

Firestore collection `inventory`, one document per product, keyed by product ID:

```json
{
  "name": "IPHONE",
  "quantity": 15,
  "price": 2000.0,
  "lastUpdated": 1764831532496
}
```

Document ID is the user-supplied product ID, which makes lookups direct rather than requiring a query, and gives uniqueness for free.

---

## Running it

### Prerequisites

- JDK 17+
- Maven 3.9+
- A Firebase project with Firestore enabled
- A service account key JSON

### Setup

```bash
git clone https://github.com/Shoaib0777/Cloud-Powered-Inventory-Management-System.git
cd Cloud-Powered-Inventory-Management-System
```

Download your service account key from Firebase Console → Project Settings → Service Accounts, save it as `firebase-credentials.json` in the project root, then build:

```bash
mvn clean compile
```

### Run

Two terminals. Start the monitor first so it captures everything.

**Terminal 1**

```bash
mvn exec:java -Dexec.mainClass="com.inventory.InventoryMonitor"
```

**Terminal 2**

```bash
mvn exec:java -Dexec.mainClass="com.inventory.InventoryManager"
```

---

## Sample session

Terminal 2, adding a product:

```
--- ADD NEW PRODUCT ---
Enter Product ID: A9870
Enter Product Name: IPHONE
Enter Quantity: 2
Enter Price: $2000

Product added successfully to cloud database!
```

Terminal 1, at the same moment, with no action taken:

```
==========================================
 [01:58:20] NEW PRODUCT ADDED
==========================================
 Product ID: A9870
 Name: IPHONE
 Quantity: 2
 Price: $2000.00
==========================================
```

Updating the quantity to 15 in Terminal 2 produces `[01:58:52] PRODUCT UPDATED` in Terminal 1. Deleting produces `PRODUCT DELETED`. Attempting to update a non-existent ID produces `Product not found!` in the manager and nothing at all in the monitor, confirming that validation happens before any write reaches the database.

---

## Tech stack

**Language** — Java 17

**Build** — Maven, with `maven-shade-plugin` for fat-JAR packaging and `exec-maven-plugin` for running

**Cloud** — Firebase Firestore

**Dependencies** — `firebase-admin` 9.2.0, `google-cloud-firestore`, `google-auth-library-oauth2-http`, `slf4j-simple` 2.0.9

---

## Limitations

Scoped as a distributed-systems teaching project rather than production inventory software.

- Console interface only.
- No authentication or authorisation; anyone with the service account key has full access.
- Input validation covers existence and type but not business rules such as negative quantities.
- The listener has no reconnection logic; a dropped network connection ends monitoring.
- No pagination, so `viewAllProducts()` would struggle with a large collection.
- Firestore free-tier read and write quotas apply.

---

## Acknowledgements

Built for COSC 3657 Distributed Systems at Nipissing University, supervised by Dr. Haibin Zhu, December 2025.

---

**Shoeb Mansuri** · [GitHub](https://github.com/Shoaib0777) · [LinkedIn](https://linkedin.com/in/shoeb-a-mansuri)
