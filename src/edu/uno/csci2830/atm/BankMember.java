package edu.uno.csci2830.atm;

import java.io.IOException;

/**
 * CLASS: BankMember
 * Represents a bank member with checking and savings accounts.
 *
 * Savings rules:
 *   Minimum savings balance is $100
 *   Interest rate is 2%
 *   Interest is applied automatically when savings deposit count is divisible by 5
 */
public class BankMember {

    /** Login status results */
    public enum LoginStatus {
        FOUND,
        INVALID_PIN,
        NOT_FOUND
    }

    /** Which account the user is modifying. */
    public enum AccountType {
        CHECKING,
        SAVINGS
    }

    private static final double SAVINGS_MINIMUM = 100.0;
    private static final double SAVINGS_RATE = 0.02;

    private final String firstName;
    private final String lastName;
    private final String pin;

    private double checkingBalance;
    private double savingsBalance;
    private int savingsDepositCount;

    private final CsvDatabase database;

    private BankMember(
            String firstName,
            String lastName,
            String pin,
            double checkingBalance,
            double savingsBalance,
            int savingsDepositCount,
            CsvDatabase database) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.pin = pin;
        this.checkingBalance = checkingBalance;
        this.savingsBalance = savingsBalance;
        this.savingsDepositCount = savingsDepositCount;
        this.database = database;
    }

    /**
     * METHOD: login
     * Attempts to login. Returns a populated BankMember if FOUND; otherwise returns null.
     *
     * @param firstName member first name
     * @param lastName member last name
     * @param pin member pin
     * @param database CSV database handler
     * @return BankMember if found and pin matches; null otherwise
     * @throws IOException if database cannot be read
     */
    public static BankMember login(String firstName, String lastName, String pin, CsvDatabase database)
            throws IOException {
        CsvDatabase.Record record = database.readRecord(firstName, lastName);

        if (record == null) {
            return null;
        }
        if (!record.pin().equals(pin)) {
            return null;
        }

        return new BankMember(
                firstName,
                lastName,
                pin,
                record.checking(),
                record.savings(),
                record.savingsDepositCount(),
                database);
    }

    /**
     * METHOD: deposit
     * Deposits money into checking or savings.
     *
     * @param amount amount to deposit (must be > 0)
     * @param accountType which account
     * @return true if deposit succeeded
     * @throws IOException if saving to database fails
     */
    public boolean deposit(double amount, AccountType accountType) throws IOException {
        if (amount <= 0) {
            return false;
        }

        refreshFromDatabase();

        if (accountType == AccountType.CHECKING) {
            checkingBalance += amount;
            saveChanges();
            return true;
        }

        // Savings deposit
        savingsBalance += amount;
        savingsDepositCount++;

        // Interest every 5th savings deposit (this was based on the CSCI1620 project)
        if (savingsDepositCount % 5 == 0) {
            applySavingsInterest();
        }

        // Enforce minimum rule when saving (minimum is about withdrawals; deposits always ok)
        saveChanges();
        return true;
    }

    /**
     * METHOD: withdraw
     * Withdraws money from checking or savings.
     *
     * @param amount amount to withdraw
     * @param accountType which account
     * @return true if withdrawal succeeded, false otherwise
     * @throws IOException if saving to database fails
     */
    public boolean withdraw(double amount, AccountType accountType) throws IOException {
        if (amount <= 0) {
            return false;
        }

        refreshFromDatabase(); // Ensure data is current.

        if (accountType == AccountType.CHECKING) {
            if (amount > checkingBalance) {
                return false;
            }
            checkingBalance -= amount;
            saveChanges();
            return true;
        }

        // Savings withdrawal must not drop below minimum.
        if (savingsBalance - amount < SAVINGS_MINIMUM) {
            return false;
        }
        savingsBalance -= amount;
        saveChanges();
        return true;
    }

    /**
     * METHOD: getBalanceSummary
     * @return Balance figures from the user checking/savings accounts.
     */
    public String getBalanceSummary() {
        double total = checkingBalance + savingsBalance;
        return String.format(
                "Balances - Checking: $%.2f | Savings: $%.2f | Total: $%.2f",
                checkingBalance, savingsBalance, total);
    }

    /** Applies savings interest to account, called on every 5th deposit */
    private void applySavingsInterest() {
        savingsBalance = savingsBalance * (1.0 + SAVINGS_RATE);
    }

    /** Refreshes stored data, pulled from database */
    private void refreshFromDatabase() throws IOException {
        CsvDatabase.Record record = database.readRecord(firstName, lastName);
        if (record == null) {
            // Account disappeared; keep local values but can't refresh.
            return;
        }
        // If pin changed or mismatch, still refresh balances by name
        // Saving changes will require pin match
        checkingBalance = record.checking();
        savingsBalance = record.savings();
        savingsDepositCount = record.savingsDepositCount();
    }

    /** Saves made changes to database */
    private void saveChanges() throws IOException {
        database.writeRecord(
                new CsvDatabase.Record(firstName, lastName, pin, checkingBalance, savingsBalance, savingsDepositCount));
        // reload for consistency
        refreshFromDatabase();
    }
}