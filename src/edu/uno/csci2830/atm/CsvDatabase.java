package edu.uno.csci2830.atm;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * CLASS: CsvDatabase
 * Simple CSV "database" for ATM accounts.
 *
 * Expected header:
 * FirstName,LastName,PIN,Checking,Savings,SavingsDepositCount
 */
public class CsvDatabase {

    /** A record representing one row in the CSV (excluding header). */
    public record Record(
            String firstName,
            String lastName,
            String pin,
            double checking,
            double savings,
            int savingsDepositCount) {}

    private static final String HEADER =
            "FirstName,LastName,PIN,Checking,Savings,SavingsDepositCount";

    private final String filePath;

    /**
     * HELPER: CsvDatabase
     * Creates a database helper reading/writing from the given CSV file path.
     * The filePath is specified in AtmApp
     *
     * @param filePath path to database.csv
     */
    public CsvDatabase(String filePath) {
        this.filePath = filePath;
    }

    /**
     * METHOD: LoginStatus
     * Checks login status:
     * - NOT_FOUND if no matching first/last name
     * - INVALID_PIN if name exists but pin doesn't match
     * - FOUND if name+pin matches
     *
     * @param firstName first name
     * @param lastName last name
     * @param pin pin to verify
     * @return login status
     * @throws IOException if read fails
     */
    public BankMember.LoginStatus checkLogin(String firstName, String lastName, String pin)
            throws IOException {
        Record record = readRecord(firstName, lastName);
        if (record == null) {
            return BankMember.LoginStatus.NOT_FOUND;
        }
        return record.pin().equals(pin) ? BankMember.LoginStatus.FOUND : BankMember.LoginStatus.INVALID_PIN;
    }

    /**
     * METHOD: readRecord
     * Reads an account record by first+last name.
     *
     * @param firstName first name (should match how it appears in the CSV)
     * @param lastName last name (should match how it appears in the CSV)
     * @return record if found; null if not found
     * @throws IOException if file cannot be read
     */
    public Record readRecord(String firstName, String lastName) throws IOException {
        List<Record> all = readAllRecords();
        for (int i = all.size() - 1; i >= 0; i--) { // Doing it this way bc of how I did it on the Python project
            Record r = all.get(i);
            if (r.firstName().equals(firstName) && r.lastName().equals(lastName)) {
                return r;
            }
        }
        return null;
    }

    /**
     * METHOD: writeRecord
     * Writes (updates) an account record. If the exact (first,last,pin) row exists, it is replaced.
     * Otherwise, the record is appended.
     *
     * @param updated updated record
     * @throws IOException if file cannot be written
     */
    public void writeRecord(Record updated) throws IOException {
        List<String> rawLines = readAllLinesPreserve();
        List<Record> records = parseRecords(rawLines);

        int matchIndex = -1;
        for (int i = 0; i < records.size(); i++) {
            Record r = records.get(i);
            if (r.firstName().equals(updated.firstName())
                    && r.lastName().equals(updated.lastName())
                    && r.pin().equals(updated.pin())) {
                matchIndex = i;
                break;
            }
        }

        if (matchIndex >= 0) {
            records.set(matchIndex, updated);
        } else {
            // If the name exists with a different pin, we do NOT overwrite it; we append a new record only if exact
            // triplet isn't found.
            records.add(updated);
        }

        writeAllRecords(records);
    }

    /** Reads all records from the CSV database */
    private List<Record> readAllRecords() throws IOException {
        List<String> lines = readAllLinesPreserve();
        return parseRecords(lines);
    }

    /** Helper method to read lines in CSV */
    private List<String> readAllLinesPreserve() throws IOException {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line.trim());
            }
        }
        return lines;
    }

    /** This will convert the CSV data into Record objects */
    private List<Record> parseRecords(List<String> lines) {
        List<Record> records = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            if (i == 0 && line.equalsIgnoreCase(HEADER)) {
                continue; // header
            }

            String[] parts = line.split(",", -1);
            if (parts.length < 6) {
                continue;
            }

            String firstName = parts[0].trim();
            String lastName = parts[1].trim();
            String pin = parts[2].trim();
            double checking = safeParseDouble(parts[3].trim(), 0.0);
            double savings = safeParseDouble(parts[4].trim(), 0.0);
            int depCount = safeParseInt(parts[5].trim(), 0);

            records.add(new Record(firstName, lastName, pin, checking, savings, depCount));
        }
        return records;
    }

    /** Write all record objects back to the CSV file */
    private void writeAllRecords(List<Record> records) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            writer.write(HEADER);
            writer.newLine();
            for (Record r : records) {
                writer.write(
                        String.format(
                                "%s,%s,%s,%.2f,%.2f,%d",
                                r.firstName(),
                                r.lastName(),
                                r.pin(),
                                r.checking(),
                                r.savings(),
                                r.savingsDepositCount()));
                writer.newLine();
            }
        }
    }

    /** Ensure no errors in converting string to double */
    private static double safeParseDouble(String s, double fallback) {
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** Ensure no errors in converting string to int */
    private static int safeParseInt(String s, int fallback) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}