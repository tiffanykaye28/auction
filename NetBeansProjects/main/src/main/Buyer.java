package main;

import config.dbConnect;
import java.util.*;

public class Buyer {

    // Show available items by category and allow bidding
public static void viewAvailableItems(dbConnect con, int buyerId, Scanner sc) {
    try {
        // Current timestamp
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String now = sdf.format(new java.util.Date());

        List<Map<String, Object>> items = con.fetchRecords(
            "SELECT i.item_id, i.item_name, i.price, i.bid_end_time, c.cat_name AS category " +
            "FROM item i " +
            "JOIN category c ON i.category_id = c.cat_id " +
            "WHERE i.status='Active' AND i.bid_end_time > ?",
            now
        );

        if (items.isEmpty()) {
            System.out.println("No active items available in this category.");
            return;
        }

        System.out.printf("%-5s %-20s %-10s %-10s %-20s%n",
            "ID", "Item Name", "Category", "Price", "Bid End Time");

        for (Map<String, Object> i : items) {
            System.out.printf("%-5s %-20s %-10s %-10s %-20s%n",
                i.get("item_id"),
                i.get("item_name"),
                i.get("category"),
                i.get("price"),
                i.get("bid_end_time")
            );
        }
    } catch (Exception e) {
        System.out.println("Error fetching records: " + e.getMessage());
    }
}

    // Show all bids placed by this buyer
public static void viewMyBids(dbConnect con, int buyerId) {
    try {
        List<Map<String, Object>> bids = con.fetchRecords(
            "SELECT b.bid_id, i.item_name, b.amount, b.bid_time " +
            "FROM bid b " +
            "JOIN item i ON b.item_id = i.item_id " +
            "WHERE b.buyer_id = ? " +
            "ORDER BY b.bid_time DESC",
            buyerId
        );

        if (bids.isEmpty()) {
            System.out.println("You have not placed any bids yet.");
            return;
        }

        System.out.printf("%-5s %-20s %-10s %-20s%n",
            "ID", "Item Name", "Amount", "Bid Time");

        for (Map<String, Object> b : bids) {
            System.out.printf("%-5s %-20s %-10s %-20s%n",
                b.get("bid_id"),
                b.get("item_name"),
                b.get("amount"),
                b.get("bid_time")
            );
        }
    } catch (Exception e) {
        System.out.println("Error retrieving your bids: " + e.getMessage());
    }
}

}
