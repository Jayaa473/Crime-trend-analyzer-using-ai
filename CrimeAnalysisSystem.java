import java.util.*;
import java.util.stream.*;

// =============================================================
//  MODEL : Crime
// =============================================================
class Crime {
    private static int idCounter = 1000;

    private final int    id;
    private final String type;
    private final String location;
    private final String day;       // dd
    private final String month;     // MM  (used for trend)
    private final String year;      // YYYY (used for trend)
    private final String severity;  // LOW | MEDIUM | HIGH
    private final String description;
    private       String status;    // OPEN | CLOSED | UNDER INVESTIGATION

    public Crime(String type, String location,
                 String day, String month, String year,
                 String severity, String description) {
        this.id          = ++idCounter;
        this.type        = type.trim().toUpperCase();
        this.location    = location.trim();
        this.day         = day.trim();
        this.month       = month.trim();
        this.year        = year.trim();
        this.severity    = severity.trim().toUpperCase();
        this.description = description.trim();
        this.status      = "OPEN";
    }

    // ── Getters ──────────────────────────────────────
    public int    getId()          { return id; }
    public String getType()        { return type; }
    public String getLocation()    { return location; }
    public String getDay()         { return day; }
    public String getMonth()       { return month; }
    public String getYear()        { return year; }
    public String getDate()        { return day + "-" + month + "-" + year; }
    public String getSeverity()    { return severity; }
    public String getDescription() { return description; }
    public String getStatus()      { return status; }
    public void   setStatus(String s) { this.status = s.trim().toUpperCase(); }

    // month number -> name
    public String getMonthName() {
        String[] names = {"","JAN","FEB","MAR","APR","MAY","JUN",
                              "JUL","AUG","SEP","OCT","NOV","DEC"};
        try {
            int m = Integer.parseInt(month);
            return (m >= 1 && m <= 12) ? names[m] : month;
        } catch (Exception e) { return month; }
    }

    @Override
    public String toString() {
        return String.format(
            "+--------------------------------------------------+\n" +
            "|  ID          : %-33d|\n" +
            "|  Type        : %-33s|\n" +
            "|  Location    : %-33s|\n" +
            "|  Date        : %-33s|\n" +
            "|  Severity    : %-33s|\n" +
            "|  Status      : %-33s|\n" +
            "|  Description : %-33s|\n" +
            "+--------------------------------------------------+",
            id, type, location, getDate(), severity, status, description);
    }
}

// =============================================================
//  REPOSITORY : In-memory storage
// =============================================================
class CrimeRepository {
    private final List<Crime> crimes = new ArrayList<>();

    public void          add(Crime c)       { crimes.add(c); }
    public int           size()             { return crimes.size(); }
    public List<Crime>   getAll()           { return Collections.unmodifiableList(crimes); }

    public Optional<Crime> findById(int id) {
        return crimes.stream().filter(c -> c.getId() == id).findFirst();
    }

    public List<Crime> findByLocation(String loc) {
        String key = loc.toLowerCase();
        return crimes.stream()
                .filter(c -> c.getLocation().toLowerCase().contains(key))
                .collect(Collectors.toList());
    }

    public List<Crime> findByType(String type) {
        String key = type.toLowerCase();
        return crimes.stream()
                .filter(c -> c.getType().toLowerCase().contains(key))
                .collect(Collectors.toList());
    }

    public List<Crime> findByYear(String year) {
        return crimes.stream()
                .filter(c -> c.getYear().equals(year))
                .collect(Collectors.toList());
    }

    public List<Crime> findByMonthYear(String month, String year) {
        return crimes.stream()
                .filter(c -> c.getMonth().equals(month) && c.getYear().equals(year))
                .collect(Collectors.toList());
    }
}

// =============================================================
//  ANALYTICS ENGINE
// =============================================================
class CrimeAnalytics {

    // ── Frequency maps ────────────────────────────────────────
    public static Map<String, Long> byType(List<Crime> list) {
        return list.stream().collect(
            Collectors.groupingBy(Crime::getType, Collectors.counting()));
    }

    public static Map<String, Long> byLocation(List<Crime> list) {
        return list.stream().collect(
            Collectors.groupingBy(Crime::getLocation, Collectors.counting()));
    }

    public static Map<String, Long> bySeverity(List<Crime> list) {
        return list.stream().collect(
            Collectors.groupingBy(Crime::getSeverity, Collectors.counting()));
    }

    public static Map<String, Long> byStatus(List<Crime> list) {
        return list.stream().collect(
            Collectors.groupingBy(Crime::getStatus, Collectors.counting()));
    }

    // ── Trend : crimes per month within a year ────────────────
    public static Map<String, Long> monthlyTrend(List<Crime> list, String year) {
        return list.stream()
                .filter(c -> c.getYear().equals(year))
                .collect(Collectors.groupingBy(Crime::getMonthName, Collectors.counting()));
    }

    // ── Trend : crimes per year ───────────────────────────────
    public static Map<String, Long> yearlyTrend(List<Crime> list) {
        return list.stream().collect(
            Collectors.groupingBy(Crime::getYear, Collectors.counting()));
    }

    // ── Trend : crime type over months in a year ─────────────
    public static Map<String, Map<String, Long>> crimeTypeTrendByMonth(
            List<Crime> list, String year) {
        return list.stream()
                .filter(c -> c.getYear().equals(year))
                .collect(Collectors.groupingBy(Crime::getType,
                    Collectors.groupingBy(Crime::getMonthName, Collectors.counting())));
    }

    // ── Hotspots ──────────────────────────────────────────────
    public static List<Map.Entry<String, Long>> topHotspots(List<Crime> list, int n) {
        return byLocation(list).entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(n)
                .collect(Collectors.toList());
    }

    // ── Most common crime ─────────────────────────────────────
    public static String mostCommonCrime(List<Crime> list) {
        return byType(list).entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("N/A");
    }

    // ── Sorted desc helper ────────────────────────────────────
    public static List<Map.Entry<String, Long>> sortedDesc(Map<String, Long> map) {
        return map.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .collect(Collectors.toList());
    }

    // ── Trend direction : UP / DOWN / STABLE ─────────────────
    public static String trendDirection(Map<String, Long> monthlyMap) {
        List<Long> vals = new ArrayList<>(monthlyMap.values());
        if (vals.size() < 2) return "INSUFFICIENT DATA";
        long first = vals.get(0);
        long last  = vals.get(vals.size() - 1);
        if      (last > first) return "RISING  [!]";
        else if (last < first) return "FALLING [OK]";
        else                   return "STABLE  [--]";
    }
}

// =============================================================
//  REPORT GENERATOR
// =============================================================
class ReportGenerator {

    private static final String THICK =
        "======================================================";
    private static final String THIN  =
        "------------------------------------------------------";

    // ── ASCII bar ─────────────────────────────────────────────
    private static void bar(String label, long count, long maxCount) {
        int filled = (maxCount == 0) ? 0 : (int)Math.round((count * 25.0) / maxCount);
        String b   = "[" + "#".repeat(filled) + ".".repeat(25 - filled) + "]";
        System.out.printf("  %-22s %s %d%n", label, b, count);
    }

    // ── Full summary report ───────────────────────────────────
    public static void fullReport(CrimeRepository repo) {
        List<Crime> all = new ArrayList<>(repo.getAll());
        if (all.isEmpty()) { System.out.println("  No data to report."); return; }

        long maxLoc  = CrimeAnalytics.byLocation(all).values().stream().max(Long::compare).orElse(1L);
        long maxType = CrimeAnalytics.byType(all).values().stream().max(Long::compare).orElse(1L);

        System.out.println("\n" + THICK);
        System.out.println("          ***  CRIME ANALYSIS REPORT  ***");
        System.out.println(THICK);
        System.out.printf("  Total Records : %d%n", all.size());

        // Crime type
        System.out.println("\n  [1] CRIME TYPE FREQUENCY");
        System.out.println("  " + THIN);
        CrimeAnalytics.sortedDesc(CrimeAnalytics.byType(all))
            .forEach(e -> bar(e.getKey(), e.getValue(), maxType));

        // Hotspots
        System.out.println("\n  [2] CRIME HOTSPOTS");
        System.out.println("  " + THIN);
        CrimeAnalytics.topHotspots(all, 5)
            .forEach(e -> bar(e.getKey(), e.getValue(), maxLoc));

        // Severity
        System.out.println("\n  [3] SEVERITY BREAKDOWN");
        System.out.println("  " + THIN);
        long maxSev = CrimeAnalytics.bySeverity(all).values().stream().max(Long::compare).orElse(1L);
        CrimeAnalytics.sortedDesc(CrimeAnalytics.bySeverity(all))
            .forEach(e -> bar(e.getKey(), e.getValue(), maxSev));

        // Status
        System.out.println("\n  [4] STATUS BREAKDOWN");
        System.out.println("  " + THIN);
        long maxStat = CrimeAnalytics.byStatus(all).values().stream().max(Long::compare).orElse(1L);
        CrimeAnalytics.sortedDesc(CrimeAnalytics.byStatus(all))
            .forEach(e -> bar(e.getKey(), e.getValue(), maxStat));

        System.out.println("\n  Most Common Crime : " + CrimeAnalytics.mostCommonCrime(all));
        System.out.println(THICK + "\n");
    }

    // ── Monthly trend report ──────────────────────────────────
    public static void monthlyTrendReport(List<Crime> all, String year) {
        Map<String, Long> trend = CrimeAnalytics.monthlyTrend(all, year);
        if (trend.isEmpty()) {
            System.out.println("  No data found for year: " + year); return;
        }
        long max = trend.values().stream().max(Long::compare).orElse(1L);

        String[] order = {"JAN","FEB","MAR","APR","MAY","JUN",
                          "JUL","AUG","SEP","OCT","NOV","DEC"};

        System.out.println("\n" + THICK);
        System.out.println("    MONTHLY CRIME TREND  ---  YEAR : " + year);
        System.out.println(THICK);
        for (String m : order) {
            long cnt = trend.getOrDefault(m, 0L);
            bar(m, cnt, max);
        }
        System.out.println("\n  Trend Direction : " + CrimeAnalytics.trendDirection(trend));
        System.out.println(THICK + "\n");
    }

    // ── Yearly trend report ───────────────────────────────────
    public static void yearlyTrendReport(List<Crime> all) {
        Map<String, Long> trend = CrimeAnalytics.yearlyTrend(all);
        if (trend.isEmpty()) { System.out.println("  No data."); return; }
        long max = trend.values().stream().max(Long::compare).orElse(1L);

        System.out.println("\n" + THICK);
        System.out.println("         YEARLY CRIME TREND");
        System.out.println(THICK);
        trend.entrySet().stream()
             .sorted(Map.Entry.comparingByKey())
             .forEach(e -> bar(e.getKey(), e.getValue(), max));
        System.out.println("\n  Trend Direction : " + CrimeAnalytics.trendDirection(trend));
        System.out.println(THICK + "\n");
    }

    // ── Crime-type trend per month in a year ──────────────────
    public static void crimeTypeTrendReport(List<Crime> all, String year) {
        Map<String, Map<String, Long>> data =
            CrimeAnalytics.crimeTypeTrendByMonth(all, year);
        if (data.isEmpty()) {
            System.out.println("  No data for year: " + year); return;
        }
        String[] order = {"JAN","FEB","MAR","APR","MAY","JUN",
                          "JUL","AUG","SEP","OCT","NOV","DEC"};

        System.out.println("\n" + THICK);
        System.out.println("  CRIME TYPE TREND BY MONTH  ---  YEAR : " + year);
        System.out.println(THICK);

        for (Map.Entry<String, Map<String, Long>> entry : data.entrySet()) {
            System.out.println("\n  >> " + entry.getKey());
            System.out.println("  " + THIN);
            for (String m : order) {
                long cnt = entry.getValue().getOrDefault(m, 0L);
                if (cnt > 0) bar(m, cnt, entry.getValue().values().stream()
                                              .max(Long::compare).orElse(1L));
            }
        }
        System.out.println("\n" + THICK + "\n");
    }
}

// =============================================================
//  MAIN APPLICATION   <-- must be "Main" for online compilers
// =============================================================
public class Main {

    private static final Scanner         sc   = new Scanner(System.in);
    private static final CrimeRepository repo = new CrimeRepository();

    // ── Helpers ──────────────────────────────────────────────
    private static String prompt(String msg) {
        System.out.print("  " + msg + " : ");
        return sc.nextLine().trim();
    }

    private static void pause() {
        System.out.print("\n  Press ENTER to continue...");
        sc.nextLine();
    }

    private static void header(String title) {
        System.out.println("\n+====================================================+");
        System.out.printf( "|  %-50s|%n", title);
        System.out.println("+====================================================+");
    }

    private static void printList(List<Crime> list) {
        if (list.isEmpty()) {
            System.out.println("  [!] No records found.");
        } else {
            System.out.println("  Found " + list.size() + " record(s):\n");
            list.forEach(System.out::println);
        }
    }

    // ── FEATURE 1 : Add Crime ─────────────────────────────────
    private static void addCrime() {
        header("ADD CRIME RECORD");
        System.out.println("  Crime Types  : THEFT | ROBBERY | ASSAULT | MURDER");
        System.out.println("                 FRAUD | VANDALISM | BURGLARY | DRUG");
        String type = prompt("Crime Type");
        String loc  = prompt("Location (e.g. Downtown, Elm Street)");

        System.out.println("  Enter Date Parts:");
        String day   = prompt("  Day   (dd)");
        String month = prompt("  Month (MM)  e.g. 01=Jan, 12=Dec");
        String year  = prompt("  Year  (YYYY)");

        System.out.println("  Severity     : LOW | MEDIUM | HIGH");
        String sev  = prompt("Severity");
        String desc = prompt("Brief Description");

        Crime c = new Crime(type, loc, day, month, year, sev, desc);
        repo.add(c);
        System.out.println("\n  [OK] Crime recorded!  Assigned ID : " + c.getId());
    }

    // ── FEATURE 2 : View All ──────────────────────────────────
    private static void viewAll() {
        header("ALL CRIME RECORDS  [" + repo.size() + " total]");
        printList(new ArrayList<>(repo.getAll()));
    }

    // ── FEATURE 3 : Search by Location ───────────────────────
    private static void searchByLocation() {
        header("SEARCH BY LOCATION");
        String loc = prompt("Enter Location (partial match OK)");
        printList(repo.findByLocation(loc));
    }

    // ── FEATURE 4 : Search by Crime Type ─────────────────────
    private static void searchByCrimeType() {
        header("SEARCH BY CRIME TYPE");
        String type = prompt("Enter Crime Type (partial match OK)");
        printList(repo.findByType(type));
    }

    // ── FEATURE 5 : Crime Hotspots ────────────────────────────
    private static void findHotspots() {
        header("CRIME HOTSPOTS");
        List<Crime> all = new ArrayList<>(repo.getAll());
        if (all.isEmpty()) { System.out.println("  No data yet."); return; }

        System.out.println("  Rank   Location                       Crimes");
        System.out.println("  ----   --------                       ------");
        List<Map.Entry<String, Long>> spots = CrimeAnalytics.topHotspots(all, 10);
        int rank = 1;
        for (Map.Entry<String, Long> e : spots) {
            System.out.printf("  #%-5d %-32s %d%n", rank++, e.getKey(), e.getValue());
        }
        System.out.println("\n  >> Highest Hotspot : " + spots.get(0).getKey()
                           + " (" + spots.get(0).getValue() + " crimes)");
    }

    // ── FEATURE 6 : Detect Common Crimes ─────────────────────
    private static void detectCommonCrimes() {
        header("DETECT COMMON CRIMES");
        List<Crime> all = new ArrayList<>(repo.getAll());
        if (all.isEmpty()) { System.out.println("  No data yet."); return; }

        System.out.println("  Crime Type           Cases    Share");
        System.out.println("  ----------           -----    -----");
        int total = all.size();
        CrimeAnalytics.byType(all).entrySet().stream()
            .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
            .forEach(e -> {
                double pct = (e.getValue() * 100.0) / total;
                System.out.printf("  %-20s  %-7d  %.1f%%%n",
                                  e.getKey(), e.getValue(), pct);
            });
        System.out.println("\n  [*] Most Common Crime : " + CrimeAnalytics.mostCommonCrime(all));
    }

    // ── FEATURE 7 : Full Report ───────────────────────────────
    private static void fullReport() {
        ReportGenerator.fullReport(repo);
    }

    // ── FEATURE 8 : Trend Analysis Menu ──────────────────────
    private static void trendAnalysis() {
        header("CRIME TREND ANALYSIS");
        List<Crime> all = new ArrayList<>(repo.getAll());
        if (all.isEmpty()) { System.out.println("  No data yet."); return; }

        System.out.println("  Trend Options:");
        System.out.println("  [A]  Monthly Trend         (crimes per month in a year)");
        System.out.println("  [B]  Yearly Trend          (crimes per year)");
        System.out.println("  [C]  Crime-Type Trend      (each type across months)");
        System.out.println("  [D]  Location Trend        (crimes per location per year)");
        System.out.println("  [E]  Severity Trend        (severity changes over months)");

        String sub = prompt("Choose Trend Option (A/B/C/D/E)").toUpperCase();

        switch (sub) {

            case "A": {
                String y = prompt("Enter Year (YYYY)");
                ReportGenerator.monthlyTrendReport(all, y);
                break;
            }

            case "B": {
                ReportGenerator.yearlyTrendReport(all);
                break;
            }

            case "C": {
                String y = prompt("Enter Year (YYYY)");
                ReportGenerator.crimeTypeTrendReport(all, y);
                break;
            }

            case "D": {
                String y = prompt("Enter Year (YYYY)");
                header("LOCATION TREND  ---  YEAR : " + y);
                List<Crime> filtered = repo.findByYear(y);
                if (filtered.isEmpty()) {
                    System.out.println("  No records for year: " + y); break;
                }
                long maxLoc = CrimeAnalytics.byLocation(filtered).values()
                                .stream().max(Long::compare).orElse(1L);
                System.out.println("\n  Location crime counts for " + y + ":\n");
                CrimeAnalytics.sortedDesc(CrimeAnalytics.byLocation(filtered))
                    .forEach(e -> {
                        int bars = (int)Math.round((e.getValue() * 25.0) / maxLoc);
                        String b = "[" + "#".repeat(bars) + ".".repeat(25 - bars) + "]";
                        System.out.printf("  %-22s %s %d%n", e.getKey(), b, e.getValue());
                    });
                break;
            }

            case "E": {
                String y = prompt("Enter Year (YYYY)");
                header("SEVERITY TREND BY MONTH  ---  YEAR : " + y);
                String[] months = {"JAN","FEB","MAR","APR","MAY","JUN",
                                   "JUL","AUG","SEP","OCT","NOV","DEC"};
                String[] sev    = {"HIGH","MEDIUM","LOW"};

                System.out.printf("  %-5s  %-8s  %-8s  %-8s%n",
                                  "MONTH","HIGH","MEDIUM","LOW");
                System.out.println("  -----  --------  --------  --------");

                for (String m : months) {
                    String mn = String.valueOf(Arrays.asList(months).indexOf(m) + 1);
                    if (mn.length() == 1) mn = "0" + mn;
                    final String mFinal = mn;
                    List<Crime> sub2 = all.stream()
                        .filter(c -> c.getYear().equals(y) && c.getMonthName().equals(m))
                        .collect(Collectors.toList());
                    if (sub2.isEmpty()) continue;
                    Map<String, Long> sevMap = CrimeAnalytics.bySeverity(sub2);
                    System.out.printf("  %-5s  %-8d  %-8d  %-8d%n", m,
                        sevMap.getOrDefault("HIGH",   0L),
                        sevMap.getOrDefault("MEDIUM", 0L),
                        sevMap.getOrDefault("LOW",    0L));
                }
                break;
            }

            default:
                System.out.println("  [!] Invalid option.");
        }
    }

    // ── FEATURE 9 : Update Case Status ───────────────────────
    private static void updateStatus() {
        header("UPDATE CASE STATUS");
        String input = prompt("Enter Crime ID");
        try {
            int id = Integer.parseInt(input);
            Optional<Crime> opt = repo.findById(id);
            if (!opt.isPresent()) {
                System.out.println("  [!] Crime ID not found."); return;
            }
            Crime c = opt.get();
            System.out.println("\n" + c);
            System.out.println("\n  Status Options : OPEN | CLOSED | UNDER INVESTIGATION");
            c.setStatus(prompt("New Status"));
            System.out.println("  [OK] Status updated to : " + c.getStatus());
        } catch (NumberFormatException ex) {
            System.out.println("  [!] Invalid ID format.");
        }
    }

    // ── FEATURE 10 : Search by Crime ID ──────────────────────
    private static void searchById() {
        header("SEARCH BY CRIME ID");
        String input = prompt("Enter Crime ID");
        try {
            int id = Integer.parseInt(input);
            Optional<Crime> opt = repo.findById(id);
            if (opt.isPresent()) {
                System.out.println(opt.get());
            } else {
                System.out.println("  [!] No record found for ID: " + id);
            }
        } catch (NumberFormatException ex) {
            System.out.println("  [!] Invalid ID.");
        }
    }

    // ── FEATURE 11 : Statistics Summary ──────────────────────
    private static void statistics() {
        header("QUICK STATISTICS");
        List<Crime> all = new ArrayList<>(repo.getAll());
        if (all.isEmpty()) { System.out.println("  No data yet."); return; }

        long high   = all.stream().filter(c -> c.getSeverity().equals("HIGH")).count();
        long medium = all.stream().filter(c -> c.getSeverity().equals("MEDIUM")).count();
        long low    = all.stream().filter(c -> c.getSeverity().equals("LOW")).count();
        long open   = all.stream().filter(c -> c.getStatus().equals("OPEN")).count();
        long closed = all.stream().filter(c -> c.getStatus().equals("CLOSED")).count();
        long invest = all.stream().filter(c -> c.getStatus().equals("UNDER INVESTIGATION")).count();

        Set<String> years     = all.stream().map(Crime::getYear).collect(Collectors.toSet());
        Set<String> locations = all.stream().map(Crime::getLocation).collect(Collectors.toSet());

        System.out.println();
        System.out.println("  Total Records       : " + all.size());
        System.out.println("  Unique Locations    : " + locations.size());
        System.out.println("  Years Covered       : " + years.stream().sorted().collect(Collectors.joining(", ")));
        System.out.println();
        System.out.println("  --- Severity ---");
        System.out.printf ("  HIGH     : %d  (%.1f%%)%n", high,   (high*100.0)/all.size());
        System.out.printf ("  MEDIUM   : %d  (%.1f%%)%n", medium, (medium*100.0)/all.size());
        System.out.printf ("  LOW      : %d  (%.1f%%)%n", low,    (low*100.0)/all.size());
        System.out.println();
        System.out.println("  --- Case Status ---");
        System.out.printf ("  OPEN                : %d%n", open);
        System.out.printf ("  CLOSED              : %d%n", closed);
        System.out.printf ("  UNDER INVESTIGATION : %d%n", invest);
        System.out.println();
        System.out.println("  Most Common Crime   : " + CrimeAnalytics.mostCommonCrime(all));
        System.out.println("  Top Hotspot         : " + CrimeAnalytics.topHotspots(all, 1).get(0).getKey());
    }

    // ── Seed Data (3 years for trend analysis demo) ───────────
    private static void seedData() {
        // 2022
        repo.add(new Crime("THEFT",     "Downtown",    "05","01","2022","MEDIUM","Pickpocket incident"));
        repo.add(new Crime("ROBBERY",   "Main Street", "10","02","2022","HIGH",  "Armed robbery"));
        repo.add(new Crime("FRAUD",     "City Centre", "15","03","2022","MEDIUM","Credit card fraud"));
        repo.add(new Crime("ASSAULT",   "Park Avenue", "20","04","2022","HIGH",  "Physical attack"));
        repo.add(new Crime("THEFT",     "Elm Street",  "01","05","2022","LOW",   "Bicycle stolen"));
        repo.add(new Crime("BURGLARY",  "North Block", "12","06","2022","HIGH",  "House break-in"));
        repo.add(new Crime("DRUG",      "Downtown",    "18","07","2022","HIGH",  "Drug possession"));
        repo.add(new Crime("VANDALISM", "Park Avenue", "22","08","2022","LOW",   "Property damage"));
        repo.add(new Crime("THEFT",     "Main Street", "09","09","2022","MEDIUM","Shop theft"));
        repo.add(new Crime("FRAUD",     "City Centre", "14","10","2022","HIGH",  "Investment scam"));
        repo.add(new Crime("ASSAULT",   "Downtown",    "25","11","2022","MEDIUM","Bar fight"));
        repo.add(new Crime("MURDER",    "Elm Street",  "30","12","2022","HIGH",  "Homicide case"));

        // 2023
        repo.add(new Crime("THEFT",     "Downtown",    "03","01","2023","LOW",   "Wallet stolen"));
        repo.add(new Crime("ROBBERY",   "North Block", "08","02","2023","HIGH",  "Store robbery"));
        repo.add(new Crime("THEFT",     "Park Avenue", "14","03","2023","MEDIUM","Phone snatched"));
        repo.add(new Crime("BURGLARY",  "Elm Street",  "19","04","2023","HIGH",  "Office broken into"));
        repo.add(new Crime("DRUG",      "Main Street", "21","05","2023","HIGH",  "Drug trafficking"));
        repo.add(new Crime("FRAUD",     "City Centre", "27","06","2023","MEDIUM","Online banking fraud"));
        repo.add(new Crime("ASSAULT",   "Downtown",    "04","07","2023","HIGH",  "Road rage incident"));
        repo.add(new Crime("VANDALISM", "North Block", "11","08","2023","LOW",   "Graffiti"));
        repo.add(new Crime("THEFT",     "Downtown",    "16","09","2023","MEDIUM","Car break-in"));
        repo.add(new Crime("ROBBERY",   "Main Street", "23","10","2023","HIGH",  "Jewellery robbery"));
        repo.add(new Crime("MURDER",    "Park Avenue", "28","11","2023","HIGH",  "Gang-related killing"));
        repo.add(new Crime("FRAUD",     "City Centre", "31","12","2023","HIGH",  "Tax evasion"));

        // 2024
        repo.add(new Crime("THEFT",     "Downtown",    "07","01","2024","MEDIUM","Mobile phone stolen"));
        repo.add(new Crime("ROBBERY",   "Main Street", "12","02","2024","HIGH",  "Armed bank robbery"));
        repo.add(new Crime("ASSAULT",   "Park Avenue", "17","03","2024","HIGH",  "Street fight"));
        repo.add(new Crime("THEFT",     "Downtown",    "22","04","2024","LOW",   "Purse snatched"));
        repo.add(new Crime("FRAUD",     "City Centre", "06","05","2024","MEDIUM","Phishing scam"));
        repo.add(new Crime("BURGLARY",  "Elm Street",  "11","06","2024","HIGH",  "Residential burglary"));
        repo.add(new Crime("VANDALISM", "Park Avenue", "15","07","2024","LOW",   "Car scratched"));
        repo.add(new Crime("DRUG",      "North Block", "20","08","2024","HIGH",  "Drug lab discovered"));
        repo.add(new Crime("THEFT",     "Main Street", "25","09","2024","MEDIUM","Shoplifting"));
        repo.add(new Crime("MURDER",    "Downtown",    "02","10","2024","HIGH",  "Domestic homicide"));
        repo.add(new Crime("FRAUD",     "City Centre", "08","11","2024","HIGH",  "Real estate fraud"));
        repo.add(new Crime("ASSAULT",   "Downtown",    "13","12","2024","MEDIUM","Assault at event"));
    }

    // ── MAIN ─────────────────────────────────────────────────
    public static void main(String[] args) {
        System.out.println();
        System.out.println("  Loading crime database (36 sample records across 2022-2024)...");
        seedData();
        System.out.println("  [OK] Data loaded. Welcome to the Crime Analysis System.\n");

        boolean running = true;
        while (running) {
            System.out.println("+====================================================+");
            System.out.println("|          CRIME ANALYSIS SYSTEM                     |");
            System.out.println("+====================================================+");
            System.out.println("|  [1]   Add Crime Record                            |");
            System.out.println("|  [2]   View All Crimes                             |");
            System.out.println("|  [3]   Search by Location                          |");
            System.out.println("|  [4]   Search by Crime Type                        |");
            System.out.println("|  [5]   Find Crime Hotspots                         |");
            System.out.println("|  [6]   Detect Common Crimes                        |");
            System.out.println("|  [7]   Generate Full Report                        |");
            System.out.println("|  [8]   Crime Trend Analysis                        |");
            System.out.println("|  [9]   Update Case Status                          |");
            System.out.println("|  [10]  Search by Crime ID                          |");
            System.out.println("|  [11]  Quick Statistics                            |");
            System.out.println("|  [0]   Exit                                        |");
            System.out.println("+====================================================+");
            System.out.print("  Choose an option: ");

            String choice = sc.nextLine().trim();
            switch (choice) {
                case "1":  addCrime();          break;
                case "2":  viewAll();           break;
                case "3":  searchByLocation();  break;
                case "4":  searchByCrimeType(); break;
                case "5":  findHotspots();      break;
                case "6":  detectCommonCrimes();break;
                case "7":  fullReport();        break;
                case "8":  trendAnalysis();     break;
                case "9":  updateStatus();      break;
                case "10": searchById();        break;
                case "11": statistics();        break;
                case "0":
                    System.out.println("\n  Goodbye! Stay Safe.\n");
                    running = false;
                    break;
                default:
                    System.out.println("  [!] Invalid option. Please try again.");
            }
            if (running) pause();
        }
    }
}

