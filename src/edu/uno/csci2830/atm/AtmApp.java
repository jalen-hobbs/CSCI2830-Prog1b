package edu.uno.csci2830.atm;

import java.io.IOException;
import java.util.Scanner;

/**
 * Command-line ATM application for "Bank of Computer Science".
 *
 * Implements a menu-driven interface similar to the original GUI flow:
 * login -> choose account -> deposit/withdraw -> show balances -> logout/quit.
 */
public class AtmApp {

    /* Defines the file to use as database */
    private static final String DATABASE_FILE = "database.csv";

    /* Starting point of program */
    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            CsvDatabase database = new CsvDatabase(DATABASE_FILE);

            System.out.println("-+-+- Bank of Computer Science ATM -+-+-");

            boolean running = true; // Use this var to determine if user wants to quit program
            while (running) {
                System.out.println();
                System.out.println("Main Menu");
                System.out.println("1) Login");
                System.out.println("2) Quit");
                System.out.print("Choose an option: ");

                String choice = scanner.nextLine().trim();
                switch (choice) {
                    case "1" -> handleLogin(scanner, database);
                    case "2" -> running = false;
                    default -> System.out.println("Invalid option. Try again.");
                }
            }

            System.out.println("Goodbye!");
        }
    }

    /* Handles login by prompting first name -> last name -> PIN */
    private static void handleLogin(Scanner scanner, CsvDatabase database) {
        System.out.println();
        System.out.println("Login");

        System.out.print("First name: ");
        String firstName = scanner.nextLine().trim().toUpperCase();

        System.out.print("Last name: ");
        String lastName = scanner.nextLine().trim().toUpperCase();

        System.out.print("PIN: ");
        String pin = scanner.nextLine().trim();

        BankMember member;
        try {
            member = BankMember.login(firstName, lastName, pin, database);
        } catch (IOException e) {
            System.out.println("ERROR: Could not read database file: " + e.getMessage());
            return;
        }

        if (member == null) {
            // Either account not found or invalid pin; database provides the reason.
            BankMember.LoginStatus status;
            try {
                status = database.checkLogin(firstName, lastName, pin);
            } catch (IOException e) {
                System.out.println("ERROR: Could not read database file: " + e.getMessage());
                return;
            }

            if (status == BankMember.LoginStatus.INVALID_PIN) {
                System.out.println("Incorrect PIN.");
            } else {
                System.out.println("Account not found. Please try again.");
            }
            return;
        }

        System.out.println("Hello " + firstName + " " + lastName + "!");
        runAccountMenu(scanner, member);
    }

    /* Display account menu and allow user to input option */
    private static void runAccountMenu(Scanner scanner, BankMember member) {
        boolean loggedIn = true;

        while (loggedIn) {
            System.out.println();
            System.out.println(member.getBalanceSummary());

            System.out.println("Account Menu");
            System.out.println("1) Deposit");
            System.out.println("2) Withdraw");
            System.out.println("3) Show Balances");
            System.out.println("4) Logout");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1" -> handleDeposit(scanner, member);
                case "2" -> handleWithdraw(scanner, member);
                case "3" -> System.out.println(member.getBalanceSummary());
                case "4" -> loggedIn = false;
                default -> System.out.println("Invalid option. Try again.");
            }
        }
    }

    /* Makes calls to deposit money into user accounts. */
    private static void handleDeposit(Scanner scanner, BankMember member) {
        BankMember.AccountType accountType = promptAccountType(scanner);
        if (accountType == null) {
            return;
        }

        Double amount = promptAmount(scanner);
        if (amount == null) {
            return;
        }

        try {
            boolean ok = member.deposit(amount, accountType);
            if (ok) {
                System.out.println("Deposit successful!");
                System.out.println(member.getBalanceSummary());
            } else {
                System.out.println("Deposit failed. Amount must be > 0.");
            }
        } catch (IOException e) {
            System.out.println("ERROR: Could not save changes: " + e.getMessage());
        }
    }

    /* Makes calls to withdraw money from user accounts. */
    private static void handleWithdraw(Scanner scanner, BankMember member) {
        BankMember.AccountType accountType = promptAccountType(scanner);
        if (accountType == null) {
            return;
        }

        Double amount = promptAmount(scanner);
        if (amount == null) {
            return;
        }

        try {
            boolean ok = member.withdraw(amount, accountType);
            if (ok) {
                System.out.println("Withdrawal successful!");
                System.out.println(member.getBalanceSummary());
            } else {
                if (accountType == BankMember.AccountType.CHECKING) {
                    System.out.println("Not enough funds to withdraw that amount from checking.");
                } else {
                    System.out.println(
                            "Not enough funds to withdraw that amount from savings. "
                                    + "Savings account minimum is $100.");
                }
            }
        } catch (IOException e) {
            System.out.println("ERROR: Could not save changes: " + e.getMessage());
        }
    }

    /* Prompt user to select between checking/savings */
    private static BankMember.AccountType promptAccountType(Scanner scanner) {
        System.out.println();
        System.out.println("Select account:");
        System.out.println("1) Checking");
        System.out.println("2) Savings");
        System.out.print("Choose: ");

        String choice = scanner.nextLine().trim();
        return switch (choice) {
            case "1" -> BankMember.AccountType.CHECKING;
            case "2" -> BankMember.AccountType.SAVINGS;
            default -> {
                System.out.println("Invalid account selection.");
                yield null;
            }
        };
    }

    /* Prompt user to enter $ amount */
    private static Double promptAmount(Scanner scanner) {
        System.out.print("Amount: $");
        String input = scanner.nextLine().trim();
        try {
            return Double.parseDouble(input);
        } catch (NumberFormatException e) {
            System.out.println("ERROR: You must enter a number.");
            return null;
        }
    }
}