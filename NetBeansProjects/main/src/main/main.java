package main;

import config.dbConnect;
import java.util.*;
import static main.Seller.addItemPrompt;

public class main {

    static final String SUPERADMIN_EMAIL = "super@admin.com";
    static final String SUPERADMIN_PASS = "12345";

    public static void main(String[] args) {
        dbConnect con = new dbConnect();
        Scanner sc = new Scanner(System.in);

        // Ensure default categories exist
        String[] defaultCategories = {"Bags", "Shoes"};
        for (String cat : defaultCategories) {
            if (con.fetchRecords("SELECT * FROM category WHERE cat_name=?", cat).isEmpty()) {
                con.addRecord("INSERT INTO category(cat_name) VALUES(?)", cat);
            }
        }

        int loginAttempts = 0;

        while (true) {
            int choice = -1;
            int attempts = 0;

            // Main menu loop (3 attempts)
            while (attempts < 3) {
                System.out.println("\n===== AUCTION SYSTEM =====");
                System.out.println("1. Login");
                System.out.println("2. Register");
                System.out.println("3. Exit");
                System.out.print("Choice: ");

                if (sc.hasNextInt()) {
                    choice = sc.nextInt();
                    sc.nextLine();
                    if (choice >= 1 && choice <= 3) break;
                } else {
                    sc.next(); // consume invalid input
                }
                

                attempts++;
                System.out.println("Invalid choice. Attempts left: " + (3 - attempts));
                if (attempts >= 3) {
                    System.out.println("Too many invalid attempts. Program exiting.");
                    System.exit(0);
                }
            }

            // Handle menu choice
            if (choice == 1) {
                loginAttempts++;
                if (!login(con, sc)) {
                    if (loginAttempts >= 3) {
                        System.out.println("Too many failed login attempts. Program exiting.");
                        System.exit(0);
                    }
                } else {
                    loginAttempts = 0; // reset after successful login
                }
            } else if (choice == 2) {
                register(con, sc);
            } else if (choice == 3) {
                System.out.println("Goodbye!");
                return;
            }
        }
    }

    // ================= LOGIN =================
    static boolean login(dbConnect con, Scanner sc) {
        int attempts = 0;

        while (attempts < 3) {
            System.out.print("Enter Email: ");
            String email = sc.next();
            System.out.print("Enter Password: ");
            String pass = sc.next();

            // SuperAdmin login
            if (email.equalsIgnoreCase(SUPERADMIN_EMAIL) && pass.equals(SUPERADMIN_PASS)) {
                System.out.println("SuperAdmin login successful!");
                superAdminDashboard(con, sc);
                return true;
            } else if (email.equalsIgnoreCase(SUPERADMIN_EMAIL)) {
                attempts++;
                System.out.println("Invalid credentials. Attempts left: " + (3 - attempts));
                continue;
            }

            // Normal users login
            String hashedPass = dbConnect.hashPassword(pass);
            List<Map<String,Object>> users = con.fetchRecords(
                    "SELECT * FROM user WHERE email=? AND password=?", email, hashedPass);

            if (users.isEmpty()) {
                attempts++;
                System.out.println("Invalid credentials. Attempts left: " + (3 - attempts));
            } else {
                Map<String,Object> user = users.get(0);
                String status = user.get("status").toString();
                int userId = Integer.parseInt(user.get("id").toString());

                if (!status.equalsIgnoreCase("Active")) {
                    System.out.println("Your account is not active.");
                    return false;
                }

                System.out.println("Login successful!");
                String type = user.get("type").toString();

                // Pass userId where needed
                if (type.equalsIgnoreCase("Admin")) adminDashboard(con, sc);
                else if (type.equalsIgnoreCase("Seller")) sellerDashboard(con, sc, userId);
                else if (type.equalsIgnoreCase("Buyer")) buyerDashboard(con, sc, userId);

                return true;
            }

            if (attempts >= 3) {
                System.out.println("Too many login attempts. Exiting.");
                System.exit(0);
            }
        }
        return false;
    }

    // ================= REGISTER =================
    static void register(dbConnect con, Scanner sc) {
        System.out.print("Enter Name: ");
        String name = sc.next();
        System.out.print("Enter Email: ");
        String email = sc.next();
        System.out.print("Enter Password: ");
        String pass = sc.next();

        if (email.equalsIgnoreCase(SUPERADMIN_EMAIL)) {
            System.out.println("Please login instead.");
            return;
        }

        if (!con.fetchRecords("SELECT * FROM user WHERE email=?", email).isEmpty()) {
            System.out.println("Email already exists!");
            return;
        }

        int typeChoice = -1;
        int attempts = 0;
        while (attempts < 3) {
            System.out.println("Select User Type:");
            System.out.println("1 - Admin");
            System.out.println("2 - Seller");
            System.out.println("3 - Buyer");
            System.out.print("Choice: ");
            if (sc.hasNextInt()) {
                typeChoice = sc.nextInt();
                sc.nextLine();
                if (typeChoice >= 1 && typeChoice <= 3) break;
            } else {
                sc.next(); // consume invalid input
            }
            attempts++;
            System.out.println("Invalid choice. Attempts left: " + (3 - attempts));
            if (attempts >= 3) {
                System.out.println("Too many invalid attempts. Exiting.");
                System.exit(0);
            }
        }

        String type = (typeChoice == 1) ? "Admin" : (typeChoice == 2) ? "Seller" : "Buyer";
        String status = (type.equals("Buyer")) ? "Active" : "Pending";
        String hashedPass = dbConnect.hashPassword(pass);

        con.addRecord("INSERT INTO user(name,email,password,type,status) VALUES(?,?,?,?,?)",
                name, email, hashedPass, type, status);

        if (type.equals("Buyer"))
            System.out.println("Registration successful!");
        else
            System.out.println(type + " registration pending SuperAdmin approval.");
    }

    // ================= SUPERADMIN DASHBOARD =================
    static void superAdminDashboard(dbConnect con, Scanner sc) {
        int ch;
        do {
            System.out.println("\n--- SUPERADMIN DASHBOARD ---");
            System.out.println("1. View Users");
            System.out.println("2. Approve/Reject Pending Users");
            System.out.println("3. Logout");
            System.out.print("Choice: ");
            ch = sc.nextInt(); sc.nextLine();

            if (ch == 1) Admin.viewUsers(con);
            else if (ch == 2) Admin.managePendingUsers(con, sc);
        } while (ch != 3);
    }

    // ================= ADMIN DASHBOARD =================
    static void adminDashboard(dbConnect con, Scanner sc) {
        int ch;
        do {
            System.out.println("\n--- ADMIN DASHBOARD ---");
            System.out.println("1. View Users");
            System.out.println("2. Update User");
            System.out.println("3. Delete User");
            System.out.println("4. Logout");
            System.out.print("Choice: ");
            ch = sc.nextInt(); sc.nextLine();

            if (ch == 1) Admin.viewUsers(con);
            else if (ch == 2) Admin.updateUser(con, sc);
            else if (ch == 3) Admin.deleteUser(con);
        } while (ch != 4);
    }

    // ================= SELLER DASHBOARD =================
static void sellerDashboard(dbConnect con, Scanner sc, int sellerId) {
    int ch = 0;
    do {
        System.out.println("\n--- SELLER DASHBOARD ---");
        System.out.println("1. Add Item");
        System.out.println("2. View Auctions");
        System.out.println("3. View Bids");
        System.out.println("4. View Transactions");
        System.out.println("5. Update Item");
        System.out.println("6. Logout");
        System.out.print("Choice: ");

        if (!sc.hasNextInt()) {
            sc.next(); // discard invalid input
            System.out.println("Invalid input. Enter a number between 1 and 6.");
            continue;
        }

        ch = sc.nextInt();
        sc.nextLine(); // consume newline

        switch (ch) {
            case 1:
                addItemPrompt(con, sc, sellerId);
                break;

            case 2:
                Seller.viewAuctions(con);
                break;

            case 3:
                Seller.viewBids(con);
                break;

            case 4:
                Seller.viewTransactions(con);
                break;

            case 5:
                Seller.updateItem(con, sc, sellerId);
                break;

            case 6:
                System.out.println("Logged out from Seller Dashboard.");
                break;

            default:
                System.out.println("Invalid choice. Enter 1-6.");
        }

    } while (ch != 6); // loop until user chooses logout
}



    // ================= BUYER DASHBOARD =================
    static void buyerDashboard(dbConnect con, Scanner sc, int buyerId) {
        int ch = 0;
        do {
            System.out.println("\n--- BUYER DASHBOARD ---");
            System.out.println("1. View Categories and Available Items");
            System.out.println("2. View My Bids");
            System.out.println("3. Logout");
            System.out.print("Choice: ");

            if (!sc.hasNextInt()) {
                sc.next();
                System.out.println("Invalid input. Enter a number between 1 and 3.");
                continue;
            }

            ch = sc.nextInt(); sc.nextLine();

            switch (ch) {
                case 1:
                    Buyer.viewAvailableItems(con, buyerId, sc);
                    break;
                case 2:
                    Buyer.viewMyBids(con, buyerId);
                    break;
                case 3:
                    System.out.println("Logging out from Buyer Dashboard.");
                    break;
                default:
                    System.out.println("Invalid choice. Enter 1, 2, or 3.");
            }

        } while (ch != 3);
    }
}
