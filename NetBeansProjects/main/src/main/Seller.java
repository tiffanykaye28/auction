package main;

import config.dbConnect;
import java.util.*;
import java.text.SimpleDateFormat;

public class Seller {

    // ================= ADD ITEM PROMPT =================
    static void addItemPrompt(dbConnect con, Scanner sc, int sellerId) {
        try {
            // Hard-coded categories: 1 - BAGS, 2 - SHOES
            System.out.println("Enter Category: 1 - BAGS   2 - SHOES");

            // Seller chooses category (max 3 attempts)
            int catId = -1;
            int attempts = 0;
            while (attempts < 3) {
                System.out.print("Category ID: ");
                if (sc.hasNextInt()) {
                    catId = sc.nextInt(); sc.nextLine();
                    if (catId == 1 || catId == 2) break;
                } else {
                    sc.next(); // consume invalid input
                }
                attempts++;
                System.out.println("Invalid category. Attempts left: " + (3 - attempts));
                if (attempts >= 3) {
                    System.out.println("Too many invalid attempts. Returning to dashboard.");
                    return;
                }
            }

            // Map catId to category name
            String categoryName = (catId == 1) ? "Bags" : "Shoes";

            // Ask for item name
            System.out.print("Enter Item Name: ");
            String itemName = sc.nextLine();

            // Ask for item price
            double price = 0;
            while (true) {
                System.out.print("Enter Item Price: ");
                if (sc.hasNextDouble()) {
                    price = sc.nextDouble(); sc.nextLine();
                    break;
                } else {
                    sc.next();
                    System.out.println("Invalid price. Try again.");
                }
            }

            // Ask for bid end time
            String bidEndTime = "";
            while (true) {
                System.out.print("Enter Bid End Date and Time (YYYY-MM-DD hh:mm AM/PM): ");
                bidEndTime = sc.nextLine().trim();
                if (bidEndTime.matches("\\d{4}-\\d{2}-\\d{2} \\d{1,2}:\\d{2} [AP]M")) break;
                System.out.println("Invalid format. Example: 2025-10-25 02:30 PM");
            }

            // Call addItem with the fixed category
            addItem(con, itemName, categoryName, sellerId, price, bidEndTime);

        } catch (Exception e) {
            System.out.println("Error adding item: " + e.getMessage());
        }
    }

    // ================= ADD ITEM FUNCTION =================
    private static void addItem(dbConnect con, String itemName, String categoryName, int sellerId, double price, String bidEndTime) {
        try {
            // Convert category name to category ID
            List<Map<String,Object>> categories = con.fetchRecords("SELECT cat_id FROM category WHERE cat_name=?", categoryName);
            if (categories.isEmpty()) {
                System.out.println("Category not found.");
                return;
            }
            int catId = Integer.parseInt(categories.get(0).get("cat_id").toString());

            // Convert bidEndTime to 24-hour format for SQLite
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd hh:mm a");
            SimpleDateFormat out = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String bidEndTimeDB = out.format(in.parse(bidEndTime));

            // Insert item
            con.addRecord(
                "INSERT INTO item(item_name, category_id, user_id, price, bid_end_time, status) VALUES(?,?,?,?,?,?)",
                itemName, catId, sellerId, price, bidEndTimeDB, "Active"
            );

            System.out.println("Item added successfully!");

        } catch (Exception e) {
            System.out.println("Error adding item: " + e.getMessage());
        }
    }

    // ================= VIEW AUCTIONS =================
    public static void viewAuctions(dbConnect con) {
        try {
            List<Map<String, Object>> items = con.fetchRecords(
                "SELECT i.item_id, i.item_name, i.price, i.status, i.bid_end_time, c.cat_name AS category " +
                "FROM item i " +
                "JOIN category c ON i.category_id = c.cat_id"
            );

            if (items.isEmpty()) {
                System.out.println("No items found.");
                return;
            }

            System.out.printf("%-5s %-20s %-10s %-10s %-20s %-10s%n",
                "ID", "Item Name", "Category", "Price", "Bid End Time", "Status");

            for (Map<String, Object> item : items) {
                System.out.printf("%-5s %-20s %-10s %-10s %-20s %-10s%n",
                    item.get("item_id"),
                    item.get("item_name"),
                    item.get("category"),
                    item.get("price"),
                    item.get("bid_end_time"),
                    item.get("status")
                );
            }
        } catch (Exception e) {
            System.out.println("Error retrieving records: " + e.getMessage());
        }
    }

    // ================= VIEW BIDS =================
    public static void viewBids(dbConnect con) {
        con.viewRecords(
            "SELECT * FROM bid",
            new String[]{"Bid ID", "Item ID", "Buyer ID", "Amount"},
            new String[]{"bid_id", "item_id", "buyer_id", "amount"}
        );
    }

    // ================= VIEW TRANSACTIONS =================
    public static void viewTransactions(dbConnect con) {
        try {
            List<Map<String, Object>> transactions = con.fetchRecords(
                "SELECT t.trans_id, i.item_name, s.name AS seller, b.name AS buyer, t.amount, t.trans_date " +
                "FROM transact t " +
                "JOIN item i ON t.item_id = i.item_id " +
                "JOIN user s ON t.seller_id = s.id " +
                "LEFT JOIN user b ON t.buyer_id = b.id"
            );

            if (transactions.isEmpty()) {
                System.out.println("No transactions found.");
                return;
            }

            System.out.printf("%-5s %-20s %-15s %-15s %-10s %-20s%n",
                    "ID", "Item Name", "Seller", "Buyer", "Amount", "Transaction Date");

            for (Map<String, Object> t : transactions) {
                System.out.printf("%-5s %-20s %-15s %-15s %-10s %-20s%n",
                    t.get("trans_id"),
                    t.get("item_name"),
                    t.get("seller"),
                    t.get("buyer") != null ? t.get("buyer") : "N/A",
                    t.get("amount"),
                    t.get("trans_date")
                );
            }
        } catch (Exception e) {
            System.out.println("Error retrieving transactions: " + e.getMessage());
        }
    }

    // ================= UPDATE ITEM STATUSES =================
static void updateItem(dbConnect con, Scanner sc, int sellerId) {
    try {
        // Fetch all seller items
        List<Map<String, Object>> items = con.fetchRecords(
                "SELECT item_id, item_name, price, status FROM item WHERE user_id=?", sellerId);

        if (items.isEmpty()) {
            System.out.println("You have no items to update.");
            return;
        }

        System.out.println("Your Items:");
        for (Map<String, Object> i : items) {
            System.out.printf("%-5s %-20s %-10s %-10s%n",
                    i.get("item_id"),
                    i.get("item_name"),
                    i.get("price"),
                    i.get("status"));
        }

        System.out.print("Enter Item ID to update: ");
        int itemId = sc.nextInt();
        sc.nextLine();

        System.out.print("Enter new price: ");
        double newPrice = sc.nextDouble();
        sc.nextLine();

        con.addRecord("UPDATE item SET price=? WHERE item_id=?", newPrice, itemId);
        System.out.println("Item updated successfully.");

    } catch (Exception e) {
        System.out.println("Error updating item: " + e.getMessage());
    }
}
}
    
