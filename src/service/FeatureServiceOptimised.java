package service;

import model.StopSearchRecord;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Optimised implementation of the coursework features.
 * Uses pre-built indexes (hash maps) to reduce repeated O(n) scans.
 */
public class FeatureServiceOptimised {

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

    // Original list (for anything not easily indexed)
    private final List<StopSearchRecord> records;

    // Indexes
    private final Map<String, List<StopSearchRecord>> byObjectOfSearch = new HashMap<>();
    private final Map<String, List<StopSearchRecord>> byLegislation = new HashMap<>();
    private final Map<String, List<StopSearchRecord>> byMonth = new HashMap<>();            // "YYYY-MM" -> list
    private final Map<String, List<StopSearchRecord>> byForceAndMonth = new HashMap<>();    // "force-yyyy-mm" -> list

    public FeatureServiceOptimised(List<StopSearchRecord> records) {
        this.records = new ArrayList<>(records);
        buildIndexes();
    }

    private void buildIndexes() {
        for (StopSearchRecord r : records) {
            // index by object
            String obj = safeKey(r.getObjectOfSearch());
            indexInto(byObjectOfSearch, obj, r);

            // index by legislation
            String leg = safeKey(r.getLegislation());
            indexInto(byLegislation, leg, r);

            // month and force+month
            LocalDateTime dt = r.getDateTime();
            if (dt != null) {
                String ym = dt.getYear() + "-" + String.format("%02d", dt.getMonthValue());
                indexInto(byMonth, ym, r);

                String force = safeKey(r.getPoliceForce());
                String fmKey = force + "-" + ym;
                indexInto(byForceAndMonth, fmKey, r);
            }
        }
    }

    private String safeKey(String s) {
        if (s == null || s.isBlank()) return "UNKNOWN";
        return s.trim().toLowerCase();
    }

    private void indexInto(Map<String, List<StopSearchRecord>> map,
                           String key,
                           StopSearchRecord r) {
        map.computeIfAbsent(key, k -> new ArrayList<>()).add(r);
    }

    // ================= Feature A (still simple) =================

    public Set<String> listDistinctObjectsOfSearch() {
        Set<String> result = new HashSet<>();
        for (StopSearchRecord r : records) {
            String obj = r.getObjectOfSearch();
            if (obj != null && !obj.isBlank()) {
                result.add(obj.trim());
            }
        }
        return result;
    }

    // ================= Feature B (now O(1 + k)) =================

    public List<StopSearchRecord> getSearchesByObjectOfSearch(String objectOfSearch) {
        if (objectOfSearch == null) return Collections.emptyList();
        String key = safeKey(objectOfSearch);
        List<StopSearchRecord> list = byObjectOfSearch.get(key);
        if (list == null) return Collections.emptyList();
        return new ArrayList<>(list);
    }

    // ================= Feature C (still O(n)) =================

    public SuccessStats computeSuccessStats() {
        SuccessStats stats = new SuccessStats();

        for (StopSearchRecord r : records) {
            OutcomeCategory cat = classifyOutcome(r);
            switch (cat) {
                case SUCCESS -> {
                    stats.successCount++;
                    stats.successRecords.add(r);
                }
                case PARTIAL_SUCCESS -> {
                    stats.partialSuccessCount++;
                    stats.partialSuccessRecords.add(r);
                }
                case UNSUCCESSFUL -> {
                    stats.unsuccessfulCount++;
                    stats.unsuccessfulRecords.add(r);
                }
                default -> {
                }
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

    // ================= Feature D (use byMonth) =================

    public TopLegislationResult findTopLegislationByMonth(int year, int month, boolean onlySuccessful) {
        String ym = year + "-" + String.format("%02d", month);
        List<StopSearchRecord> monthRecords = byMonth.get(ym);
        if (monthRecords == null || monthRecords.isEmpty()) {
            TopLegislationResult empty = new TopLegislationResult();
            empty.records = new ArrayList<>();
            empty.count = 0;
            empty.legislation = null;
            return empty;
        }

        Map<String, List<StopSearchRecord>> legMap = new HashMap<>();
        for (StopSearchRecord r : monthRecords) {
            if (onlySuccessful && classifyOutcome(r) != OutcomeCategory.SUCCESS) {
                continue;
            }
            String leg = safeKey(r.getLegislation());
            indexInto(legMap, leg, r);
        }

        TopLegislationResult result = new TopLegislationResult();
        result.count = 0;
        result.legislation = null;
        result.records = new ArrayList<>();

        for (var e : legMap.entrySet()) {
            int c = e.getValue().size();
            if (c > result.count) {
                result.count = c;
                result.legislation = e.getKey();
                result.records = e.getValue();
            }
        }
        return result;
    }

    // ================= Feature E =================

    public TopEthnicityResult findTopEthnicityByMonthAndForce(int year, int month, String force) {
        String ym = year + "-" + String.format("%02d", month);
        String fmKey = safeKey(force) + "-" + ym;

        List<StopSearchRecord> subset = byForceAndMonth.get(fmKey);
        if (subset == null || subset.isEmpty()) {
            TopEthnicityResult empty = new TopEthnicityResult();
            empty.ethnicity = null;
            empty.count = 0;
            empty.records = new ArrayList<>();
            return empty;
        }

        Map<String, List<StopSearchRecord>> ethMap = new HashMap<>();
        for (StopSearchRecord r : subset) {
            String eth = r.getSelfDefinedEthnicity();
            if (eth == null || eth.isBlank()) eth = "UNKNOWN";
            indexInto(ethMap, eth, r);
        }

        TopEthnicityResult result = new TopEthnicityResult();
        result.ethnicity = null;
        result.count = 0;
        result.records = new ArrayList<>();

        for (var e : ethMap.entrySet()) {
            int c = e.getValue().size();
            if (c > result.count) {
                result.count = c;
                result.ethnicity = e.getKey();
                result.records = e.getValue();
            }
        }
        return result;
    }

    public TopEthnicityResult findTopEthnicityByLegislation(String legislation) {
        String legKey = safeKey(legislation);
        List<StopSearchRecord> subset = byLegislation.get(legKey);
        if (subset == null || subset.isEmpty()) {
            TopEthnicityResult empty = new TopEthnicityResult();
            empty.ethnicity = null;
            empty.count = 0;
            empty.records = new ArrayList<>();
            return empty;
        }

        Map<String, List<StopSearchRecord>> ethMap = new HashMap<>();
        for (StopSearchRecord r : subset) {
            String eth = r.getSelfDefinedEthnicity();
            if (eth == null || eth.isBlank()) eth = "UNKNOWN";
            indexInto(ethMap, eth, r);
        }

        TopEthnicityResult result = new TopEthnicityResult();
        result.ethnicity = null;
        result.count = 0;
        result.records = new ArrayList<>();

        for (var e : ethMap.entrySet()) {
            int c = e.getValue().size();
            if (c > result.count) {
                result.count = c;
                result.ethnicity = e.getKey();
                result.records = e.getValue();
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
            if (da == null) return 1;
            if (db == null) return -1;
            return db.compareTo(da);
        });
        return copy;
    }

    // ================= Feature G =================

    public HotspotResult findHotspotForObjectAndMonth(String objectOfSearch, int year, int month) {
        if (objectOfSearch == null) return null;
        String ym = year + "-" + String.format("%02d", month);
        List<StopSearchRecord> monthRecords = byMonth.get(ym);
        if (monthRecords == null || monthRecords.isEmpty()) return null;

        String objKey = safeKey(objectOfSearch);
        List<StopSearchRecord> filtered = new ArrayList<>();
        for (StopSearchRecord r : monthRecords) {
            String o = safeKey(r.getObjectOfSearch());
            if (o.equals(objKey)) {
                filtered.add(r);
            }
        }
        if (filtered.isEmpty()) return null;

        Map<String, List<StopSearchRecord>> byForce = new HashMap<>();
        for (StopSearchRecord r : filtered) {
            String f = safeKey(r.getPoliceForce());
            indexInto(byForce, f, r);
        }

        String bestForce = null;
        List<StopSearchRecord> bestForceRecords = new ArrayList<>();
        int bestCount = 0;

        for (var e : byForce.entrySet()) {
            int c = e.getValue().size();
            if (c > bestCount) {
                bestCount = c;
                bestForce = e.getKey();
                bestForceRecords = e.getValue();
            }
        }

        Map<String, Integer> ethCounts = new HashMap<>();
        for (StopSearchRecord r : bestForceRecords) {
            String eth = r.getSelfDefinedEthnicity();
            if (eth == null || eth.isBlank()) eth = "UNKNOWN";
            ethCounts.put(eth, ethCounts.getOrDefault(eth, 0) + 1);
        }

        String bestEth = null;
        int bestEthCount = 0;
        for (var e : ethCounts.entrySet()) {
            if (e.getValue() > bestEthCount) {
                bestEthCount = e.getValue();
                bestEth = e.getKey();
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

    // helpers to show choices in menus
    public Set<String> listDistinctForces() {
        Set<String> forces = new HashSet<>();
        for (StopSearchRecord r : records) {
            String f = r.getPoliceForce();
            if (f != null && !f.isBlank()) {
                forces.add(f);
            }
        }
        return forces;
    }

    public Set<String> listDistinctLegislations() {
        Set<String> legs = new HashSet<>();
        for (StopSearchRecord r : records) {
            String l = r.getLegislation();
            if (l != null && !l.isBlank()) {
                legs.add(l);
            }
        }
        return legs;
    }
}
