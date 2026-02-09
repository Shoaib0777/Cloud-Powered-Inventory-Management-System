package com.inventory;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.DocumentChange;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.ListenerRegistration;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.cloud.FirestoreClient;

import java.io.FileInputStream;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Inventory Monitor Application
 * Demonstrates real-time distributed cloud computing using Firebase Firestore
 * This application listens for real-time changes in the inventory database
 */
public class InventoryMonitor {

    // Cloud database connection instance
    private static Firestore firestore;

    // Name of the Firestore collection to monitor
    private static final String COLLECTION_NAME = "inventory";

    // Listener registration to manage the real-time connection
    private static ListenerRegistration registration;

    public static void main(String[] args) {
        try {
            // Step 1: Establish connection to Firebase cloud database
            initializeFirebase();

            // Step 2: Display welcome banner
            System.out.println("=================================================");
            System.out.println("  INVENTORY MONITOR - Real-Time Cloud Listener");
            System.out.println("=================================================");
            System.out.println("Connected to Firebase Cloud Database!");
            System.out.println("Monitoring inventory changes in REAL-TIME...");
            System.out.println("=================================================");
            System.out.println();

            // Step 3: Start listening for real-time database changes
            startMonitoring();

            // Step 4: Keep the program running to continue listening
            System.out.println("Press Ctrl+C to stop monitoring...\n");
            Thread.currentThread().join();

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

        // Get Firestore database instance for listening to changes
        firestore = FirestoreClient.getFirestore();

        System.out.println("Firebase initialized successfully!");
    }

    /**
     * Start monitoring the inventory collection for real-time changes
     * Attaches a snapshot listener to detect any database modifications
     */
    private static void startMonitoring() {
        // Attach a real-time listener to the inventory collection
        // This listener fires automatically whenever data changes in the cloud
        registration = firestore.collection(COLLECTION_NAME)
            .addSnapshotListener((snapshots, error) -> {
                // Handle any listener errors
                if (error != null) {
                    System.err.println("Listen failed: " + error);
                    return;
                }

                // Process each change detected in the collection
                if (snapshots != null) {
                    for (DocumentChange change : snapshots.getDocumentChanges()) {
                        // Get the changed document and current timestamp
                        QueryDocumentSnapshot document = change.getDocument();
                        String timestamp = getCurrentTimestamp();

                        // Handle different types of changes (Add/Update/Delete)
                        switch (change.getType()) {
                            case ADDED:
                                handleAdded(document, timestamp);
                                break;
                            case MODIFIED:
                                handleModified(document, timestamp);
                                break;
                            case REMOVED:
                                handleRemoved(document, timestamp);
                                break;
                        }
                    }
                }
            });
    }

    /**
     * Handle when a new product is added
     * Displays notification when a product is created in the cloud database
     */
    private static void handleAdded(QueryDocumentSnapshot document, String timestamp) {
        // Display header for new product notification
        System.out.println("===================================================");
        System.out.println("  [" + timestamp + "] NEW PRODUCT ADDED");
        System.out.println("===================================================");

        // Show product details
        printProductDetails(document);

        // Display footer
        System.out.println("===================================================");
        System.out.println();
    }

    /**
     * Handle when a product is modified
     * Displays notification when a product is updated in the cloud database
     */
    private static void handleModified(QueryDocumentSnapshot document, String timestamp) {
        // Display header for updated product notification
        System.out.println("===================================================");
        System.out.println("  [" + timestamp + "] PRODUCT UPDATED");
        System.out.println("===================================================");

        // Show updated product details
        printProductDetails(document);

        // Display footer
        System.out.println("===================================================");
        System.out.println();
    }

    /**
     * Handle when a product is removed
     * Displays notification when a product is deleted from the cloud database
     */
    private static void handleRemoved(QueryDocumentSnapshot document, String timestamp) {
        // Display header for deleted product notification
        System.out.println("===================================================");
        System.out.println("  [" + timestamp + "] PRODUCT DELETED");
        System.out.println("===================================================");

        // Show basic info of deleted product
        System.out.println("  Product ID: " + document.getId());
        System.out.println("  Name: " + document.getString("name"));

        // Display footer
        System.out.println("===================================================");
        System.out.println();
    }

    /**
     * Print product details in a formatted way
     * Extracts and displays product information from a Firestore document
     */
    private static void printProductDetails(QueryDocumentSnapshot document) {
        // Extract product data from the document
        String id = document.getId();
        String name = document.getString("name");
        Long quantity = document.getLong("quantity");
        Double price = document.getDouble("price");

        // Display formatted product information
        System.out.println("  Product ID: " + id);
        System.out.println("  Name: " + name);
        System.out.println("  Quantity: " + quantity);
        System.out.println("  Price: $" + String.format("%.2f", price));
    }

    /**
     * Get current timestamp as formatted string
     * Returns the current time in HH:mm:ss format for event logging
     */
    private static String getCurrentTimestamp() {
        // Format current time as hours:minutes:seconds
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");
        return sdf.format(new Date());
    }
}
