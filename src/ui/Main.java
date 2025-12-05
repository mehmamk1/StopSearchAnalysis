package ui;

import io.DatasetLoader;
import model.StopSearchRecord;
import service.FeatureServiceLinear;
import service.FeatureServiceLinear.*;

import java.util.List;
import java.util.Scanner;
import java.util.Set;

public class Main {

    public static void main(String[] args) {

        String folderPath = "data";

        DatasetLoader loader = new DatasetLoader();
        List<StopSearchRecord> records = loader.loadFromFolder(folderPath);

        System.out.println("Stop & Search Analysis");
        System.out.println("Loaded records: " + records.size());

        FeatureServiceLinear service = new FeatureServiceLinear(records);

        Scanner scanner = new Scanner(System.in);
        int choice;

        do {
            printMenu();
            String line = scanner.nextLine();
            try {
                choice = Integer.parseInt(line);
            } catch (NumberFormatException e) {
                choice = -1;
            }

            switch (choice) {
                case 1 -> handleListObjectsOfSearch(service);
                case 2 -> handleSearchesForObject(service, scanner);
                case 3 -> handleSuccessStats(service, scanner);
                case 4 -> handleTopLegislation(service, scanner, false);
                case 5 -> handleTopLegislation(service, scanner, true);
                case 6 -> handleTopEthnicityByMonthAndForce(service, scanner);
                case 7 -> handleTopEthnicityByLegislation(service, scanner);
                case 8 -> handleReverseChronological(service, scanner);
                case 9 -> handleShowcaseHotspot(service, scanner);
                case 0 -> System.out.println("Exiting...");
                default -> System.out.println("Invalid choice. Please try again.");
            }

        } while (choice != 0);
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("==== MENU ====");
        System.out.println("1. List all distinct 'Object of search' values (A)");
        System.out.println("2. Show all searches for a given 'Object of search' (B)");
        System.out.println("3. Success / partly successful / unsuccessful statistics (C)");
        System.out.println("4. Top legislation by month (all stops) (D.i)");
        System.out.println("5. Top legislation by month (successful stops only) (D.ii)");
        System.out.println("6. Top ethnicity for month + police force (E.i)");
        System.out.println("7. Top ethnicity for a legislation (E.ii)");
        System.out.println("8. Records for E.i in reverse chronological order (F)");
        System.out.println("9. Showcase hotspot by object + month (G)");
        System.out.println("0. Quit");
        System.out.print("Enter choice: ");
    }

    // ===== Feature A =====
    private static void handleListObjectsOfSearch(FeatureServiceLinear service) {
        Set<String> objects = service.listDistinctObjectsOfSearch();
        System.out.println("\nDistinct 'Object of search' values:");
        for (String obj : objects) {
            System.out.println(" - " + obj);
        }
        System.out.println("Total distinct objects: " + objects.size());
    }

    // ===== Feature B =====
    private static void handleSearchesForObject(FeatureServiceLinear service, Scanner scanner) {
        System.out.print("Enter the exact 'Object of search' text: ");
        String obj = scanner.nextLine();

        List<StopSearchRecord> matches = service.getSearchesByObjectOfSearch(obj);

        if (matches.isEmpty()) {
            System.out.println("No records found for object of search: " + obj);
        } else {
            System.out.println("Found " + matches.size() + " record(s):");
            for (StopSearchRecord r : matches) {
                System.out.println(r);
            }
        }
    }

    // ===== Feature C =====
    private static void handleSuccessStats(FeatureServiceLinear service, Scanner scanner) {
        SuccessStats stats = service.computeSuccessStats();

        System.out.println();
        System.out.println("Success statistics (Feature C):");
        System.out.println("Successful (enforcement & linked): " + stats.successCount);
        System.out.println("Partly successful (enforcement but NOT linked): " + stats.partialSuccessCount);
        System.out.println("Unsuccessful (no further action): " + stats.unsuccessfulCount);

        System.out.print("\nDo you want to list details? (y/n): ");
        String answer = scanner.nextLine().trim().toLowerCase();

        if (answer.startsWith("y")) {
            System.out.println("\n--- SUCCESSFUL RECORDS ---");
            for (StopSearchRecord r : stats.successRecords) {
                System.out.println(r);
            }

            System.out.println("\n--- PARTLY SUCCESSFUL RECORDS ---");
            for (StopSearchRecord r : stats.partialSuccessRecords) {
                System.out.println(r);
            }

            System.out.println("\n--- UNSUCCESSFUL RECORDS ---");
            for (StopSearchRecord r : stats.unsuccessfulRecords) {
                System.out.println(r);
            }
        }
    }

    // ===== Feature D =====
    private static void handleTopLegislation(FeatureServiceLinear service,
                                             Scanner scanner,
                                             boolean onlySuccessful) {
        int year = readInt(scanner, "Enter year (e.g. 2025): ");
        int month = readInt(scanner, "Enter month (1-12): ");

        TopLegislationResult result = service.findTopLegislationByMonth(year, month, onlySuccessful);

        if (result.legislation == null) {
            System.out.println("No matching records for that month.");
            return;
        }

        System.out.println("\nTop legislation for " + year + "-" + String.format("%02d", month) +
                (onlySuccessful ? " (successful only)" : "") + ":");
        System.out.println("Legislation: " + result.legislation);
        System.out.println("Number of records: " + result.count);

        System.out.print("Do you want to list details? (y/n): ");
        String ans = scanner.nextLine().trim().toLowerCase();
        if (ans.startsWith("y")) {
            for (StopSearchRecord r : result.records) {
                System.out.println(r);
            }
        }
    }

    // ===== Feature E.i =====
    private static void handleTopEthnicityByMonthAndForce(FeatureServiceLinear service, Scanner scanner) {
        int year = readInt(scanner, "Enter year (e.g. 2025): ");
        int month = readInt(scanner, "Enter month (1-12): ");

        System.out.println("Available forces:");
        for (String f : service.listDistinctForces()) {
            System.out.println(" - " + f);
        }
        System.out.print("Enter police force (exact text): ");
        String force = scanner.nextLine();

        TopEthnicityResult result = service.findTopEthnicityByMonthAndForce(year, month, force);

        if (result.ethnicity == null) {
            System.out.println("No matching records for that month/force.");
            return;
        }

        System.out.println("\nTop ethnicity for force '" + force + "' in " +
                year + "-" + String.format("%02d", month) + ":");
        System.out.println("Ethnicity: " + result.ethnicity);
        System.out.println("Number of records: " + result.count);

        System.out.print("Do you want to list details? (y/n): ");
        String ans = scanner.nextLine().trim().toLowerCase();
        if (ans.startsWith("y")) {
            for (StopSearchRecord r : result.records) {
                System.out.println(r);
            }
        }
    }

    // ===== Feature E.ii =====
    private static void handleTopEthnicityByLegislation(FeatureServiceLinear service, Scanner scanner) {
        System.out.println("Available legislations (first few):");
        int shown = 0;
        for (String l : service.listDistinctLegislations()) {
            System.out.println(" - " + l);
            shown++;
            if (shown >= 15) break; // don't spam if many
        }

        System.out.print("Enter legislation (exact text): ");
        String legislation = scanner.nextLine();

        TopEthnicityResult result = service.findTopEthnicityByLegislation(legislation);

        if (result.ethnicity == null) {
            System.out.println("No matching records for that legislation.");
            return;
        }

        System.out.println("\nTop ethnicity for legislation '" + legislation + "':");
        System.out.println("Ethnicity: " + result.ethnicity);
        System.out.println("Number of records: " + result.count);

        System.out.print("Do you want to list details? (y/n): ");
        String ans = scanner.nextLine().trim().toLowerCase();
        if (ans.startsWith("y")) {
            for (StopSearchRecord r : result.records) {
                System.out.println(r);
            }
        }
    }

    // ===== Feature F =====
    private static void handleReverseChronological(FeatureServiceLinear service, Scanner scanner) {
        int year = readInt(scanner, "Enter year (e.g. 2025): ");
        int month = readInt(scanner, "Enter month (1-12): ");

        System.out.println("Available forces:");
        for (String f : service.listDistinctForces()) {
            System.out.println(" - " + f);
        }
        System.out.print("Enter police force (exact text): ");
        String force = scanner.nextLine();

        TopEthnicityResult top = service.findTopEthnicityByMonthAndForce(year, month, force);

        if (top.ethnicity == null) {
            System.out.println("No records for that month/force.");
            return;
        }

        List<StopSearchRecord> sorted = service.sortRecordsByDateDescending(top.records);
        System.out.println("\nRecords for top ethnicity '" + top.ethnicity +
                "' in reverse chronological order:");
        for (StopSearchRecord r : sorted) {
            System.out.println(r);
        }
    }

    // ===== Feature G (Showcase) =====
    private static void handleShowcaseHotspot(FeatureServiceLinear service, Scanner scanner) {
        System.out.println("Available objects of search (first few):");
        int shown = 0;
        for (String obj : service.listDistinctObjectsOfSearch()) {
            System.out.println(" - " + obj);
            shown++;
            if (shown >= 15) break;
        }

        System.out.print("Enter 'Object of search': ");
        String obj = scanner.nextLine();

        int year = readInt(scanner, "Enter year (e.g. 2025): ");
        int month = readInt(scanner, "Enter month (1-12): ");

        HotspotResult result = service.findHotspotForObjectAndMonth(obj, year, month);

        if (result == null || result.topForce == null) {
            System.out.println("No hotspot found for that object and month.");
            return;
        }

        System.out.println("\nHOTSPOT (Feature G):");
        System.out.println("Object of search: " + result.objectOfSearch);
        System.out.println("Month: " + result.year + "-" + String.format("%02d", result.month));
        System.out.println("Top force: " + result.topForce + " (" + result.forceCount + " records)");
        System.out.println("Top ethnicity in that force: " + result.topEthnicityInForce);

        System.out.print("Do you want to list records for this hotspot? (y/n): ");
        String ans = scanner.nextLine().trim().toLowerCase();
        if (ans.startsWith("y")) {
            for (StopSearchRecord r : result.records) {
                System.out.println(r);
            }
        }
    }

    // ===== small helper =====
    private static int readInt(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine();
            try {
                return Integer.parseInt(line.trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid integer.");
            }
        }
    }
}
