package service;

import model.StopSearchRecord;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Linear (exhaustive) implementations of the coursework features.
 * Implements:
 *  A: Distinct objects of search
 *  B: Searches by object of search
 *  C: Success / partial / unsuccessful
 *  D: Top legislation by month (all + successful)
 *  E: Top ethnicity by (month+force) or by legislation
 *  F: Reverse chronological listing of a set of records
 *  G: Showcase - hotspot by object + month (top force + top ethnicity)
 */
public class FeatureServiceLinear {

    public enum OutcomeCategory {
        SUCCESS,
        PARTIAL_SUCCESS,
        UNSUCCESSFUL,
        OTHER
    }

    public static class SuccessStats {
        public int successCount;
        public int partialSuccessCount;
        public int unsuccessfulCount;

        public List<StopSearchRecord> successRecords = new ArrayList<>();
        public List<StopSearchRecord> partialSuccessRecords = new ArrayList<>();
        public List<StopSearchRecord> unsuccessfulRecords = new ArrayList<>();
    }

    public static class TopLegislationResult {
        public String legislation;
        public int count;
        public List<StopSearchRecord> records;
    }

    public static class TopEthnicityResult {
        public String ethnicity;
        public int count;
        public List<StopSearchRecord> records;
    }

    public static class HotspotResult {
        public String objectOfSearch;
        public int year;
        public int month;
        public String topForce;
        public int forceCount;
        public String topEthnicityInForce;
        public List<StopSearchRecord> records;
    }

    private final List<StopSearchRecord> records;

    public FeatureServiceLinear(List<StopSearchRecord> records) {
        this.records = new ArrayList<>(records);
    }

    // ================= Feature A =================

    public Set<String> listDistinctObjectsOfSearch() {
        Set<String> objects = new HashSet<>();
        for (StopSearchRecord r : records) {
            String obj = r.getObjectOfSearch();
            if (obj != null) {
                obj = obj.trim();
                if (!obj.isEmpty()) {
                    objects.add(obj);
                }
            }
        }
        return objects;
    }

    // ================= Feature B =================

    public List<StopSearchRecord> getSearchesByObjectOfSearch(String objectOfSearch) {
        List<StopSearchRecord> result = new ArrayList<>();
        if (objectOfSearch == null) return result;

        String target = objectOfSearch.trim().toLowerCase();

        for (StopSearchRecord r : records) {
            String obj = r.getObjectOfSearch();
            if (obj != null && obj.trim().toLowerCase().equals(target)) {
                result.add(r);
            }
        }
        return result;
    }

    // ================= Feature C =================

    public SuccessStats computeSuccessStats() {
        SuccessStats stats = new SuccessStats();

        for (StopSearchRecord r : records) {
            OutcomeCategory category = classifyOutcome(r);

            switch (category) {
                case SUCCESS:
                    stats.successCount++;
                    stats.successRecords.add(r);
                    break;
                case PARTIAL_SUCCESS:
                    stats.partialSuccessCount++;
                    stats.partialSuccessRecords.add(r);
                    break;
                case UNSUCCESSFUL:
                    stats.unsuccessfulCount++;
                    stats.unsuccessfulRecords.add(r);
                    break;
                default:
                    break;
            }
        }
        return stats;
    }

    private OutcomeCategory classifyOutcome(StopSearchRecord r) {
        String outcome = r.getOutcome();
        Boolean linked = r.getOutcomeLinkedToObject();

        if (outcome == null) return OutcomeCategory.OTHER;

        String o = outcome.toLowerCase();

        boolean isEnforcement =
                o.contains("arrest") ||
                o.contains("caution") ||
                o.contains("penalty") ||
                o.contains("charge") ||
                o.contains("summons");

        boolean isNoFurtherAction = o.contains("no further action");

        if (isEnforcement) {
            if (Boolean.TRUE.equals(linked)) {
                return OutcomeCategory.SUCCESS;
            } else {
                return OutcomeCategory.PARTIAL_SUCCESS;
            }
        } else if (isNoFurtherAction) {
            return OutcomeCategory.UNSUCCESSFUL;
        }

        return OutcomeCategory.OTHER;
    }

    // ================= Feature D =================

    public TopLegislationResult findTopLegislationByMonth(int year, int month, boolean onlySuccessful) {
        Map<String, List<StopSearchRecord>> byLegislation = new HashMap<>();

        for (StopSearchRecord r : records) {
            LocalDateTime dt = r.getDateTime();
            if (dt == null) continue;
            if (dt.getYear() == year && dt.getMonthValue() == month) {
                if (onlySuccessful) {
                    if (classifyOutcome(r) != OutcomeCategory.SUCCESS) {
                        continue;
                    }
                }
                String leg = r.getLegislation();
                if (leg == null || leg.isBlank()) leg = "UNKNOWN";

                byLegislation.computeIfAbsent(leg, k -> new ArrayList<>()).add(r);
            }
        }

        TopLegislationResult result = new TopLegislationResult();
        result.legislation = null;
        result.count = 0;
        result.records = new ArrayList<>();

        for (var entry : byLegislation.entrySet()) {
            int c = entry.getValue().size();
            if (c > result.count) {
                result.count = c;
                result.legislation = entry.getKey();
                result.records = entry.getValue();
            }
        }

        return result;
    }

    // ================= Feature E =================

    // E.i – based on month + police force
    public TopEthnicityResult findTopEthnicityByMonthAndForce(int year, int month, String force) {
        Map<String, List<StopSearchRecord>> byEth = new HashMap<>();

        for (StopSearchRecord r : records) {
            LocalDateTime dt = r.getDateTime();
            if (dt == null) continue;
            if (!force.equalsIgnoreCase(r.getPoliceForce())) continue;
            if (dt.getYear() == year && dt.getMonthValue() == month) {
                String eth = r.getSelfDefinedEthnicity();
                if (eth == null || eth.isBlank()) eth = "UNKNOWN";
                byEth.computeIfAbsent(eth, k -> new ArrayList<>()).add(r);
            }
        }

        TopEthnicityResult result = new TopEthnicityResult();
        result.ethnicity = null;
        result.count = 0;
        result.records = new ArrayList<>();

        for (var entry : byEth.entrySet()) {
            int c = entry.getValue().size();
            if (c > result.count) {
                result.count = c;
                result.ethnicity = entry.getKey();
                result.records = entry.getValue();
            }
        }

        return result;
    }

    // E.ii – based on legislation
    public TopEthnicityResult findTopEthnicityByLegislation(String legislation) {
        Map<String, List<StopSearchRecord>> byEth = new HashMap<>();

        for (StopSearchRecord r : records) {
            String leg = r.getLegislation();
            if (leg == null) continue;
            if (!leg.equalsIgnoreCase(legislation)) continue;

            String eth = r.getSelfDefinedEthnicity();
            if (eth == null || eth.isBlank()) eth = "UNKNOWN";
            byEth.computeIfAbsent(eth, k -> new ArrayList<>()).add(r);
        }

        TopEthnicityResult result = new TopEthnicityResult();
        result.ethnicity = null;
        result.count = 0;
        result.records = new ArrayList<>();

        for (var entry : byEth.entrySet()) {
            int c = entry.getValue().size();
            if (c > result.count) {
                result.count = c;
                result.ethnicity = entry.getKey();
                result.records = entry.getValue();
            }
        }

        return result;
    }

    // ================= Feature F =================

    public List<StopSearchRecord> sortRecordsByDateDescending(List<StopSearchRecord> input) {
        List<StopSearchRecord> copy = new ArrayList<>(input);
        copy.sort((a, b) -> {
            LocalDateTime da = a.getDateTime();
            LocalDateTime db = b.getDateTime();
            if (da == null && db == null) return 0;
            if (da == null) return 1; // nulls last
            if (db == null) return -1;
            return db.compareTo(da);  // descending
        });
        return copy;
    }

    // ================= Feature G (showcase) =================
    // Hotspot for given object + month: find force with most such searches,
    // and within that force, the most common self-defined ethnicity.

    public HotspotResult findHotspotForObjectAndMonth(String objectOfSearch, int year, int month) {
        List<StopSearchRecord> filtered = new ArrayList<>();

        if (objectOfSearch == null) return null;
        String targetObj = objectOfSearch.trim().toLowerCase();

        for (StopSearchRecord r : records) {
            LocalDateTime dt = r.getDateTime();
            if (dt == null) continue;
            if (dt.getYear() == year && dt.getMonthValue() == month) {
                String obj = r.getObjectOfSearch();
                if (obj != null && obj.trim().toLowerCase().equals(targetObj)) {
                    filtered.add(r);
                }
            }
        }

        if (filtered.isEmpty()) return null;

        // counts per force
        Map<String, List<StopSearchRecord>> byForce = new HashMap<>();
        for (StopSearchRecord r : filtered) {
            String force = r.getPoliceForce();
            if (force == null || force.isBlank()) force = "UNKNOWN";
            byForce.computeIfAbsent(force, k -> new ArrayList<>()).add(r);
        }

        String bestForce = null;
        List<StopSearchRecord> bestForceRecords = new ArrayList<>();
        int bestCount = 0;

        for (var entry : byForce.entrySet()) {
            int c = entry.getValue().size();
            if (c > bestCount) {
                bestCount = c;
                bestForce = entry.getKey();
                bestForceRecords = entry.getValue();
            }
        }

        // within that force, top ethnicity
        Map<String, Integer> ethCounts = new HashMap<>();
        for (StopSearchRecord r : bestForceRecords) {
            String eth = r.getSelfDefinedEthnicity();
            if (eth == null || eth.isBlank()) eth = "UNKNOWN";
            ethCounts.put(eth, ethCounts.getOrDefault(eth, 0) + 1);
        }

        String bestEth = null;
        int bestEthCount = 0;
        for (var entry : ethCounts.entrySet()) {
            if (entry.getValue() > bestEthCount) {
                bestEthCount = entry.getValue();
                bestEth = entry.getKey();
            }
        }

        HotspotResult result = new HotspotResult();
        result.objectOfSearch = objectOfSearch;
        result.year = year;
        result.month = month;
        result.topForce = bestForce;
        result.forceCount = bestCount;
        result.topEthnicityInForce = bestEth;
        result.records = bestForceRecords;
        return result;
    }

    // Helper: get distinct forces (useful in menu)
    public Set<String> listDistinctForces() {
        Set<String> forces = new HashSet<>();
        for (StopSearchRecord r : records) {
            String f = r.getPoliceForce();
            if (f != null && !f.isBlank()) forces.add(f);
        }
        return forces;
    }

    public Set<String> listDistinctLegislations() {
        Set<String> legs = new HashSet<>();
        for (StopSearchRecord r : records) {
            String l = r.getLegislation();
            if (l != null && !l.isBlank()) legs.add(l);
        }
        return legs;
    }
}
