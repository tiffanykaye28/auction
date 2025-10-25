package main;

import config.dbConnect;
import java.util.*;

public class Admin {

    // VIEW USERS - already neat, included for completeness
    public static void viewUsers(dbConnect con) {
        List<Map<String,Object>> users = con.fetchRecords("SELECT * FROM user");
        if (users.isEmpty()) {
            System.out.println("No users found.");
            return;
        }

        // Print table header
        System.out.println("\n+----+-----------------+----------------------+--------+--------+");
        System.out.printf("| %-2s | %-15s | %-20s | %-6s | %-6s |\n", "ID", "Name", "Email", "Type", "Status");
        System.out.println("+----+-----------------+----------------------+--------+--------+");

        for (Map<String,Object> u : users) {
            String typeStr = u.get("type").toString();
            String statusStr = u.get("status").toString();

            System.out.printf("| %-2s | %-15s | %-20s | %-6s | %-6s |\n",
                    u.get("id"), u.get("name"), u.get("email"), typeStr, statusStr);
        }
        System.out.println("+----+-----------------+----------------------+--------+--------+");
    }

    // DELETE USER
    public static void deleteUser(dbConnect con, Scanner sc) {
        List<Map<String,Object>> users = con.fetchRecords("SELECT * FROM user");
        if (users.isEmpty()) {
            System.out.println("No users found.");
            return;
        }

        // Table display
        System.out.println("\n+----+-----------------+----------------------+--------+--------+");
        System.out.printf("| %-2s | %-15s | %-20s | %-6s | %-6s |\n", "ID", "Name", "Email", "Type", "Status");
        System.out.println("+----+-----------------+----------------------+--------+--------+");
        for (Map<String,Object> u : users) {
            String typeStr = u.get("type").toString();
            String statusStr = u.get("status").toString();

            System.out.printf("| %-2s | %-15s | %-20s | %-6s | %-6s |\n",
                    u.get("id"), u.get("name"), u.get("email"), typeStr, statusStr);
        }
        System.out.println("+----+-----------------+----------------------+--------+--------+");

        // Get ID to delete
        System.out.print("Enter User ID to delete: ");
        int uid = sc.nextInt(); sc.nextLine();

        // Confirm deletion loop
        String confirm;
        while (true) {
            System.out.print("Are you sure you want to delete user ID " + uid + "? (Y/N): ");
            confirm = sc.next().trim().toUpperCase();
            if (confirm.equals("Y") || confirm.equals("N")) break;
            System.out.println("Invalid input. Please enter Y or N.");
        }

        if (confirm.equals("N")) {
            System.out.println("Deletion cancelled.");
            return;
        }

        // Delete user
        con.updateRecord("DELETE FROM user WHERE id=?", uid);
        System.out.println("User deleted successfully!");
    }

    // UPDATE USER
    public static void updateUser(dbConnect con, Scanner sc) {
        List<Map<String,Object>> users = con.fetchRecords("SELECT * FROM user");
        if (users.isEmpty()) {
            System.out.println("No users found.");
            return;
        }

        // Table display
        System.out.println("\n+----+-----------------+----------------------+--------+--------+");
        System.out.printf("| %-2s | %-15s | %-20s | %-6s | %-6s |\n", "ID", "Name", "Email", "Type", "Status");
        System.out.println("+----+-----------------+----------------------+--------+--------+");
        for (Map<String,Object> u : users) {
            String typeStr = u.get("type").toString();
            String statusStr = u.get("status").toString();

            System.out.printf("| %-2s | %-15s | %-20s | %-6s | %-6s |\n",
                    u.get("id"), u.get("name"), u.get("email"), typeStr, statusStr);
        }
        System.out.println("+----+-----------------+----------------------+--------+--------+");

        // Get ID to update
        System.out.print("Enter User ID to update: ");
        int uid = sc.nextInt(); sc.nextLine();

        // New Name
        System.out.print("Enter new name: ");
        String newName = sc.nextLine();

        // New Email
        String newEmail;
        while (true) {
            System.out.print("Enter new email: ");
            newEmail = sc.nextLine();
            List<Map<String,Object>> existing = con.fetchRecords("SELECT * FROM user WHERE email=? AND id!=?", newEmail, uid);
            if (existing.isEmpty()) break;
            System.out.println("Email already exists. Enter a different email.");
        }

        // New Type
        int typeChoice = 0;
        while (true) {
            System.out.println("Select new User Type:");
            System.out.println("1 - Admin");
            System.out.println("2 - Seller");
            System.out.println("3 - Buyer");
            System.out.print("Enter choice (1-3): ");
            if (sc.hasNextInt()) {
                typeChoice = sc.nextInt();
                sc.nextLine();
                if (typeChoice >= 1 && typeChoice <= 3) break;
            } else {
                sc.next();
            }
            System.out.println("Invalid choice. Enter 1, 2, or 3.");
        }

        String newType = (typeChoice == 1) ? "Admin" : (typeChoice == 2) ? "Seller" : "Buyer";
        String newStatus = "Active"; // For Admin updates, always active

        // Update in database
        con.updateRecord("UPDATE user SET name=?, email=?, type=?, status=? WHERE id=?",
                newName, newEmail, newType, newStatus, uid);

        System.out.println("User updated successfully!");
    }

    // SUPERADMIN only: manage pending users
    public static void managePendingUsers(dbConnect con, Scanner sc) {
        List<Map<String,Object>> pendingUsers = con.fetchRecords("SELECT * FROM user WHERE status='Pending'");
        if (pendingUsers.isEmpty()) {
            System.out.println("No pending users.");
            return;
        }

        // Table display
        System.out.println("\n+----+-----------------+----------------------+--------+--------+");
        System.out.printf("| %-2s | %-15s | %-20s | %-6s | %-6s |\n", "ID", "Name", "Email", "Type", "Status");
        System.out.println("+----+-----------------+----------------------+--------+--------+");

        for (Map<String,Object> u : pendingUsers) {
            System.out.printf("| %-2s | %-15s | %-20s | %-6s | %-6s |\n",
                    u.get("id"), u.get("name"), u.get("email"), u.get("type"), u.get("status"));
        }
        System.out.println("+----+-----------------+----------------------+--------+--------+");

        // Approve/Reject loop
        for (Map<String,Object> u : pendingUsers) {
            int uid = Integer.parseInt(u.get("id").toString());
            String decision;
            while (true) {
                System.out.print("Approve or Reject user ID " + uid + "? (A/R): ");
                decision = sc.next().trim().toUpperCase();
                if (decision.equals("A") || decision.equals("R")) break;
                System.out.println("Invalid input. Enter A (Approve) or R (Reject).");
            }
            String newStatus = decision.equals("A") ? "Active" : "Rejected";
            con.updateRecord("UPDATE user SET status=? WHERE id=?", newStatus, uid);
            System.out.println("User ID " + uid + " updated to " + newStatus);
        }
    }

    static void deleteUser(dbConnect con) {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }
}
