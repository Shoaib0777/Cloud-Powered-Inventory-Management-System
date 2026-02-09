package com.inventory;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.cloud.FirestoreClient;

import java.io.FileInputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;
import java.util.List;

/**
 * Inventory Manager Application
 * Demonstrates distributed cloud computing using Firebase Firestore
 * This application allows users to add, update, and view inventory items in real-time
 */
public class InventoryManager {

    // Cloud database connection instance
    private static Firestore firestore;

    // Name of the Firestore collection where inventory data is stored
    private static final String COLLECTION_NAME = "inventory";

    public static void main(String[] args) {
        try {
            // Step 1: Establish connection to Firebase cloud database
            initializeFirebase();

            // Step 2: Display welcome banner
            System.out.println("===========================================");
            System.out.println("  INVENTORY MANAGER - Cloud-Based System");
            System.out.println("===========================================");
            System.out.println("Connected to Firebase Cloud Database!");
            System.out.println();

            // Step 3: Start the interactive menu system
            runMenu();

        } catch (Exception e) {
            // Handle any errors during execution
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Initialize Firebase connection using service account credentials
     * This establishes a connection to Google's Firebase cloud platform
     */
    private static void initializeFirebase() throws Exception {
        // Load service account credentials from JSON file
        FileInputStream serviceAccount = new FileInputStream("src/main/resources/firebase-credentials.json");

        // Configure Firebase connection options with credentials
        FirebaseOptions options = FirebaseOptions.builder()
                .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                .build();

        // Initialize Firebase App with the configured options
        FirebaseApp.initializeApp(options);

        // Get Firestore database instance for performing CRUD operations
        firestore = FirestoreClient.getFirestore();

        System.out.println("Firebase initialized successfully!");
    }

    /**
     * Display menu and handle user input
     * Provides interactive interface for inventory operations
     */
    private static void runMenu() throws Exception {
        // Create scanner for reading user input
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        // Main menu loop - continues until user chooses to exit
        while (running) {
            // Display menu options
            System.out.println("\n--- MENU ---");
            System.out.println("1. Add New Product");
            System.out.println("2. Update Product Quantity");
            System.out.println("3. View All Products");
            System.out.println("4. Delete Product");
            System.out.println("5. Exit");
            System.out.print("Enter your choice: ");

            // Read user's menu choice
            int choice = scanner.nextInt();
            scanner.nextLine(); // consume newline character

            // Process user's choice and call appropriate method
            switch (choice) {
                case 1:
                    addProduct(scanner);
                    break;
                case 2:
                    updateQuantity(scanner);
                    break;
                case 3:
                    viewAllProducts();
                    break;
                case 4:
                    deleteProduct(scanner);
                    break;
                case 5:
                    running = false;
                    System.out.println("Exiting... Goodbye!");
                    break;
                default:
                    System.out.println("Invalid choice! Please try again.");
            }
        }

        // Clean up resources
        scanner.close();
    }

    /**
     * Add a new product to inventory
     * Creates a new product document in the cloud database
     */
    private static void addProduct(Scanner scanner) throws Exception {
        System.out.println("\n--- ADD NEW PRODUCT ---");

        // Collect product information from user
        System.out.print("Enter Product ID: ");
        String productId = scanner.nextLine();

        System.out.print("Enter Product Name: ");
        String name = scanner.nextLine();

        System.out.print("Enter Quantity: ");
        int quantity = scanner.nextInt();

        System.out.print("Enter Price: $");
        double price = scanner.nextDouble();
        scanner.nextLine(); // consume newline

        // Create product data as a Map (key-value pairs)
        Map<String, Object> product = new HashMap<>();
        product.put("name", name);
        product.put("quantity", quantity);
        product.put("price", price);
        product.put("lastUpdated", System.currentTimeMillis());

        // Store product in Firebase Firestore cloud database
        // This creates a document with the productId as the unique identifier
        DocumentReference docRef = firestore.collection(COLLECTION_NAME).document(productId);
        docRef.set(product).get();

        // Display success message
        System.out.println("\n✓ Product added successfully to cloud database!");
        System.out.println("Product ID: " + productId);
        System.out.println("Name: " + name);
        System.out.println("Quantity: " + quantity);
        System.out.println("Price: $" + price);
    }

    /**
     * Update product quantity
     * Modifies the quantity of an existing product in the cloud database
     */
    private static void updateQuantity(Scanner scanner) throws Exception {
        System.out.println("\n--- UPDATE PRODUCT QUANTITY ---");

        System.out.print("Enter Product ID: ");
        String productId = scanner.nextLine();

        // Retrieve product document from Firestore to verify it exists
        DocumentReference docRef = firestore.collection(COLLECTION_NAME).document(productId);
        DocumentSnapshot document = docRef.get().get();

        // Check if product exists in database
        if (!document.exists()) {
            System.out.println("✗ Product not found!");
            return;
        }

        System.out.print("Enter New Quantity: ");
        int newQuantity = scanner.nextInt();
        scanner.nextLine(); // consume newline

        // Create update map with new values
        Map<String, Object> updates = new HashMap<>();
        updates.put("quantity", newQuantity);
        updates.put("lastUpdated", System.currentTimeMillis());

        // Apply updates to the cloud database
        docRef.update(updates).get();

        // Display success message
        System.out.println("\n✓ Quantity updated successfully in cloud database!");
        System.out.println("Product: " + document.getString("name"));
        System.out.println("New Quantity: " + newQuantity);
    }

    /**
     * View all products in inventory
     * Retrieves and displays all products from the cloud database
     */
    private static void viewAllProducts() throws Exception {
        System.out.println("\n--- CURRENT INVENTORY (from Cloud) ---");

        // Fetch all product documents from Firestore collection
        List<QueryDocumentSnapshot> documents = firestore.collection(COLLECTION_NAME).get().get().getDocuments();

        // Check if inventory is empty
        if (documents.isEmpty()) {
            System.out.println("No products in inventory.");
            return;
        }

        // Display table header
        System.out.println("\n" + String.format("%-15s %-20s %-10s %-10s", "Product ID", "Name", "Quantity", "Price"));
        System.out.println("----------------------------------------------------------------");

        // Loop through each product and display its details
        for (QueryDocumentSnapshot document : documents) {
            String id = document.getId();
            String name = document.getString("name");
            Long quantity = document.getLong("quantity");
            Double price = document.getDouble("price");

            // Format and print product information
            System.out.println(String.format("%-15s %-20s %-10d $%-9.2f",
                id, name, quantity, price));
        }

        // Display table footer with total count
        System.out.println("----------------------------------------------------------------");
        System.out.println("Total products: " + documents.size());
    }

    /**
     * Delete a product from inventory
     * Removes a product document from the cloud database
     */
    private static void deleteProduct(Scanner scanner) throws Exception {
        System.out.println("\n--- DELETE PRODUCT ---");

        System.out.print("Enter Product ID: ");
        String productId = scanner.nextLine();

        // Retrieve product document to verify existence before deletion
        DocumentReference docRef = firestore.collection(COLLECTION_NAME).document(productId);
        DocumentSnapshot document = docRef.get().get();

        // Check if product exists in database
        if (!document.exists()) {
            System.out.println("✗ Product not found!");
            return;
        }

        // Store product name for confirmation message
        String productName = document.getString("name");

        // Delete the product document from Firestore
        docRef.delete().get();

        // Display success message
        System.out.println("\n✓ Product deleted successfully from cloud database!");
        System.out.println("Deleted: " + productName + " (ID: " + productId + ")");
    }
}
