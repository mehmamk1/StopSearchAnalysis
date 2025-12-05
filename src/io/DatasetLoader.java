package io;

import model.StopSearchRecord;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads stop and search records from CSV files in a folder.
 */
public class DatasetLoader {

    /**
     * Reads all .csv files in the given folder and returns a list
     * of StopSearchRecord objects.
     */
    public List<StopSearchRecord> loadFromFolder(String folderPath) {
        List<StopSearchRecord> records = new ArrayList<>();

        File folder = new File(folderPath);
        if (!folder.exists() || !folder.isDirectory()) {
            System.err.println("Folder does not exist or is not a directory: " + folderPath);
            return records;
        }

        File[] files = folder.listFiles((dir, name) -> name.toLowerCase().endsWith(".csv"));
        if (files == null) {
            System.err.println("No CSV files found in folder: " + folderPath);
            return records;
        }

        for (File file : files) {
            String policeForce = extractPoliceForceFromFileName(file.getName());
            loadSingleFile(file, policeForce, records);
        }

        return records;
    }

    // Example: "2025-06-cheshire-stop-and-search.csv" -> "cheshire"
    private String extractPoliceForceFromFileName(String name) {
        String[] parts = name.split("-");
        if (parts.length >= 3) {
            return parts[2];
        }
        return "Unknown";
    }

    private void loadSingleFile(File file, String policeForce, List<StopSearchRecord> target) {
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String header = br.readLine(); // skip header

            String line;
            int lineNumber = 1;
            while ((line = br.readLine()) != null) {
                lineNumber++;
                try {
                    StopSearchRecord record = parseLine(line, policeForce);
                    if (record != null) {
                        target.add(record);
                    }
                } catch (Exception ex) {
                    System.err.println("Could not parse line " + lineNumber +
                            " in " + file.getName());
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading file: " + file.getName());
        }
    }

    private StopSearchRecord parseLine(String line, String policeForce) {
        String[] tokens = line.split(",", -1); // keep empties

        if (tokens.length < 15) {
            return null; // incomplete row
        }

        String type = tokens[0];
        String dateStr = tokens[1];
        String partOfOpStr = tokens[2];
        String policingOperation = tokens[3];
        String latStr = tokens[4];
        String lonStr = tokens[5];
        String gender = tokens[6];
        String ageRange = tokens[7];
        String selfEth = tokens[8];
        String officerEth = tokens[9];
        String legislation = tokens[10];
        String objectOfSearch = tokens[11];
        String outcome = tokens[12];
        String outcomeLinkedStr = tokens[13];
        String removalStr = tokens[14];

        LocalDateTime dateTime = parseDate(dateStr);
        Boolean partOfOp = parseBooleanOrNull(partOfOpStr);
        Double latitude = parseDoubleOrNull(latStr);
        Double longitude = parseDoubleOrNull(lonStr);
        Boolean outcomeLinked = parseBooleanOrNull(outcomeLinkedStr);
        Boolean removal = parseBooleanOrNull(removalStr);

        return new StopSearchRecord(
                type,
                dateTime,
                partOfOp,
                policingOperation,
                latitude,
                longitude,
                gender,
                ageRange,
                selfEth,
                officerEth,
                legislation,
                objectOfSearch,
                outcome,
                outcomeLinked,
                removal,
                policeForce,
                dateStr
        );
    }

    private LocalDateTime parseDate(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(dateStr).toLocalDateTime();
        } catch (Exception e) {
            return null;
        }
    }

    private Double parseDoubleOrNull(String s) {
        try {
            if (s == null || s.isBlank()) return null;
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Boolean parseBooleanOrNull(String s) {
        if (s == null || s.isBlank()) return null;
        if (s.equalsIgnoreCase("true") || s.equalsIgnoreCase("yes")) return Boolean.TRUE;
        if (s.equalsIgnoreCase("false") || s.equalsIgnoreCase("no")) return Boolean.FALSE;
        return null;
    }
}
