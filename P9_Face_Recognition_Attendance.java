import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;
import java.util.Set;
import java.util.TreeMap;

public class P9_Face_Recognition_Attendance {
    static final int DIMENSIONS = 16;

    enum MarkResult { MARKED_PRESENT, MARKED_LATE, ALREADY_MARKED, UNKNOWN_PERSON }

    static final class Person {
        final int id;
        final String name;
        final String department;
        final List<double[]> samples = new ArrayList<>();

        Person(int id, String name, String department, double[] firstSample) {
            this.id = id;
            this.name = name;
            this.department = department;
            samples.add(firstSample.clone());
        }

        double[] template() {
            double[] average = new double[DIMENSIONS];
            for (double[] sample : samples) {
                for (int i = 0; i < DIMENSIONS; i++) {
                    average[i] += sample[i] / samples.size();
                }
            }
            return average;
        }
    }

    static final class Match {
        final Person person;
        final double distance;
        final double cosine;
        final double confidence;

        Match(Person person, double distance, double cosine) {
            this.person = person;
            this.distance = distance;
            this.cosine = cosine;
            this.confidence = Math.max(0.0, Math.min(100.0, cosine * 100.0));
        }
    }

    static final class AttendanceRecord {
        final int personId;
        final LocalDate date;
        final LocalTime time;
        final boolean late;
        final double confidence;

        AttendanceRecord(int personId, LocalDate date, LocalTime time, boolean late, double confidence) {
            this.personId = personId;
            this.date = date;
            this.time = time;
            this.late = late;
            this.confidence = confidence;
        }
    }

    static final class FacePatterns {
        static double[] fromSeed(long seed) {
            Random random = new Random(seed);
            double[] vector = new double[DIMENSIONS];
            for (int i = 0; i < DIMENSIONS; i++) {
                vector[i] = random.nextDouble() * 2.0 - 1.0;
            }
            return vector;
        }

        static double[] noisyCopy(double[] base, double noise, long seed) {
            Random random = new Random(seed);
            double[] vector = new double[DIMENSIONS];
            for (int i = 0; i < DIMENSIONS; i++) {
                vector[i] = clamp(base[i] + random.nextGaussian() * noise);
            }
            return vector;
        }

        static double clamp(double value) {
            return Math.max(-1.0, Math.min(1.0, value));
        }

        static double euclidean(double[] a, double[] b) {
            double sum = 0.0;
            for (int i = 0; i < DIMENSIONS; i++) {
                double diff = a[i] - b[i];
                sum += diff * diff;
            }
            return Math.sqrt(sum);
        }

        static double cosine(double[] a, double[] b) {
            double dot = 0.0;
            double normA = 0.0;
            double normB = 0.0;
            for (int i = 0; i < DIMENSIONS; i++) {
                dot += a[i] * b[i];
                normA += a[i] * a[i];
                normB += b[i] * b[i];
            }
            if (normA == 0.0 || normB == 0.0) {
                return 0.0;
            }
            return dot / (Math.sqrt(normA) * Math.sqrt(normB));
        }
    }

    static final class AttendanceSystem {
        final Map<Integer, Person> people = new LinkedHashMap<>();
        final Map<LocalDate, Map<Integer, AttendanceRecord>> records = new TreeMap<>();
        final Set<LocalDate> sessionDates = new LinkedHashSet<>();
        double confidenceThreshold = 85.0;
        LocalTime lateCutoff = LocalTime.of(9, 30);

        boolean enroll(Person person) {
            if (people.containsKey(person.id)) {
                return false;
            }
            people.put(person.id, person);
            return true;
        }

        List<Match> rankMatches(double[] scan) {
            List<Match> matches = new ArrayList<>();
            for (Person person : people.values()) {
                double[] template = person.template();
                matches.add(new Match(person, FacePatterns.euclidean(scan, template),
                        FacePatterns.cosine(scan, template)));
            }
            matches.sort(Comparator.comparingDouble((Match m) -> m.confidence).reversed());
            return matches;
        }

        Match recognize(double[] scan) {
            List<Match> ranked = rankMatches(scan);
            if (ranked.isEmpty() || ranked.get(0).confidence < confidenceThreshold) {
                return null;
            }
            return ranked.get(0);
        }

        MarkResult markAttendance(int personId, LocalDate date, LocalTime time, double confidence) {
            if (!people.containsKey(personId)) {
                return MarkResult.UNKNOWN_PERSON;
            }
            sessionDates.add(date);
            Map<Integer, AttendanceRecord> day = records.computeIfAbsent(date, d -> new LinkedHashMap<>());
            if (day.containsKey(personId)) {
                return MarkResult.ALREADY_MARKED;
            }
            boolean late = time.isAfter(lateCutoff);
            day.put(personId, new AttendanceRecord(personId, date, time, late, confidence));
            return late ? MarkResult.MARKED_LATE : MarkResult.MARKED_PRESENT;
        }

        List<Person> absentOn(LocalDate date) {
            Map<Integer, AttendanceRecord> day = records.getOrDefault(date, Map.of());
            List<Person> absent = new ArrayList<>();
            for (Person person : people.values()) {
                if (!day.containsKey(person.id)) {
                    absent.add(person);
                }
            }
            return absent;
        }

        int presentCountInMonth(int personId, int year, int month) {
            int count = 0;
            for (Map.Entry<LocalDate, Map<Integer, AttendanceRecord>> entry : records.entrySet()) {
                LocalDate date = entry.getKey();
                if (date.getYear() == year && date.getMonthValue() == month
                        && entry.getValue().containsKey(personId)) {
                    count++;
                }
            }
            return count;
        }

        int sessionDaysInMonth(int year, int month) {
            int count = 0;
            for (LocalDate date : sessionDates) {
                if (date.getYear() == year && date.getMonthValue() == month) {
                    count++;
                }
            }
            return count;
        }

        double monthlyPercentage(int personId, int year, int month) {
            int sessions = sessionDaysInMonth(year, month);
            if (sessions == 0) {
                return 0.0;
            }
            return presentCountInMonth(personId, year, month) * 100.0 / sessions;
        }
    }

    static AttendanceSystem seededSystem() {
        AttendanceSystem system = new AttendanceSystem();
        Object[][] seedPeople = {
            {101, "Asha Verma", "Engineering"},
            {102, "Rohan Mehta", "Engineering"},
            {103, "Meera Nair", "Design"},
            {104, "Karan Singh", "Sales"},
            {105, "Priya Sharma", "Human Resources"},
            {106, "Arjun Patel", "Engineering"},
            {107, "Sneha Reddy", "Design"},
            {108, "Vikram Rao", "Sales"}
        };
        for (Object[] row : seedPeople) {
            int id = (Integer) row[0];
            Person person = new Person(id, (String) row[1], (String) row[2],
                    FacePatterns.fromSeed(id * 7919L));
            person.samples.add(FacePatterns.noisyCopy(person.template(), 0.05, id * 104729L));
            system.enroll(person);
        }
        LocalDate today = LocalDate.now();
        Random random = new Random(20261217L);
        int seededDays = 0;
        LocalDate cursor = today.minusDays(1);
        while (seededDays < 10) {
            if (cursor.getDayOfWeek().getValue() <= 5) {
                system.sessionDates.add(cursor);
                for (Person person : system.people.values()) {
                    if (random.nextDouble() < 0.88) {
                        int minute = 8 * 60 + 45 + random.nextInt(75);
                        LocalTime time = LocalTime.of(minute / 60, minute % 60);
                        system.markAttendance(person.id, cursor, time, 92.0 + random.nextDouble() * 7.0);
                    }
                }
                seededDays++;
            }
            cursor = cursor.minusDays(1);
        }
        return system;
    }

    static final class InputClosed extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    static final class Console {
        final Scanner scanner = new Scanner(System.in);

        String line(String prompt) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) {
                throw new InputClosed();
            }
            return scanner.nextLine().trim();
        }

        int integer(String prompt, int min, int max) {
            while (true) {
                String text = line(prompt);
                try {
                    int value = Integer.parseInt(text);
                    if (value >= min && value <= max) {
                        return value;
                    }
                } catch (NumberFormatException ignored) {
                    System.out.println("Enter a whole number between " + min + " and " + max + ".");
                    continue;
                }
                System.out.println("Enter a whole number between " + min + " and " + max + ".");
            }
        }

        double decimal(String prompt, double min, double max) {
            while (true) {
                String text = line(prompt);
                try {
                    double value = Double.parseDouble(text);
                    if (value >= min && value <= max) {
                        return value;
                    }
                } catch (NumberFormatException ignored) {
                    System.out.println("Enter a number between " + min + " and " + max + ".");
                    continue;
                }
                System.out.println("Enter a number between " + min + " and " + max + ".");
            }
        }
    }

    static String fmt(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    static void printPattern(double[] vector) {
        String shades = " .:-=+*#%@";
        for (int row = 0; row < 4; row++) {
            StringBuilder line = new StringBuilder("    ");
            for (int col = 0; col < 4; col++) {
                double value = vector[row * 4 + col];
                int index = (int) Math.round((value + 1.0) / 2.0 * (shades.length() - 1));
                line.append(shades.charAt(index)).append(' ');
            }
            System.out.println(line);
        }
    }

    static void handleScan(AttendanceSystem system, double[] scan, String label) {
        List<Match> ranked = system.rankMatches(scan);
        System.out.println(label);
        printPattern(scan);
        System.out.println("Top matches:");
        for (int i = 0; i < Math.min(3, ranked.size()); i++) {
            Match match = ranked.get(i);
            System.out.println("  " + (i + 1) + ". " + match.person.name + " (" + match.person.department
                    + ") confidence " + fmt(match.confidence) + "% distance " + fmt(match.distance)
                    + " cosine " + fmt(match.cosine));
        }
        Match best = system.recognize(scan);
        if (best == null) {
            System.out.println("Result: UNKNOWN face. Best confidence is below the "
                    + fmt(system.confidenceThreshold) + "% threshold. Attendance not marked.");
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        MarkResult result = system.markAttendance(best.person.id, now.toLocalDate(), now.toLocalTime(),
                best.confidence);
        switch (result) {
            case MARKED_PRESENT -> System.out.println("Result: recognized " + best.person.name
                    + ". Attendance marked PRESENT at " + now.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")) + ".");
            case MARKED_LATE -> System.out.println("Result: recognized " + best.person.name
                    + ". Attendance marked LATE at " + now.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))
                    + " (cutoff " + system.lateCutoff + ").");
            case ALREADY_MARKED -> System.out.println("Result: recognized " + best.person.name
                    + ". Attendance was already marked today, duplicate prevented.");
            case UNKNOWN_PERSON -> System.out.println("Result: unknown person record.");
        }
    }

    static void printPeople(AttendanceSystem system) {
        System.out.println("Enrolled people: " + system.people.size());
        for (Person person : system.people.values()) {
            System.out.println("  " + person.id + " | " + person.name + " | " + person.department
                    + " | samples " + person.samples.size());
        }
    }

    static void printToday(AttendanceSystem system) {
        LocalDate today = LocalDate.now();
        Map<Integer, AttendanceRecord> day = system.records.getOrDefault(today, Map.of());
        System.out.println("Attendance for " + today + ": " + day.size() + " present, "
                + system.absentOn(today).size() + " absent");
        for (AttendanceRecord record : day.values()) {
            Person person = system.people.get(record.personId);
            System.out.println("  PRESENT " + person.name + " at "
                    + record.time.format(DateTimeFormatter.ofPattern("HH:mm"))
                    + (record.late ? " LATE" : "") + " confidence " + fmt(record.confidence) + "%");
        }
        for (Person person : system.absentOn(today)) {
            System.out.println("  ABSENT " + person.name + " (" + person.department + ")");
        }
    }

    static void printReports(AttendanceSystem system) {
        LocalDate today = LocalDate.now();
        int year = today.getYear();
        int month = today.getMonthValue();
        System.out.println("Monthly report for " + today.getMonth() + " " + year
                + " across " + system.sessionDaysInMonth(year, month) + " session days:");
        Map<String, double[]> departments = new TreeMap<>();
        for (Person person : system.people.values()) {
            int present = system.presentCountInMonth(person.id, year, month);
            double percentage = system.monthlyPercentage(person.id, year, month);
            System.out.println("  " + person.name + " | " + person.department + " | present " + present
                    + " | " + fmt(percentage) + "%");
            double[] totals = departments.computeIfAbsent(person.department, d -> new double[2]);
            totals[0] += percentage;
            totals[1] += 1;
        }
        System.out.println("Department averages:");
        for (Map.Entry<String, double[]> entry : departments.entrySet()) {
            System.out.println("  " + entry.getKey() + ": " + fmt(entry.getValue()[0] / entry.getValue()[1]) + "%");
        }
    }

    static void printCsv(AttendanceSystem system) {
        System.out.println("date,person_id,name,department,time,status,confidence_percent");
        for (Map.Entry<LocalDate, Map<Integer, AttendanceRecord>> entry : system.records.entrySet()) {
            for (AttendanceRecord record : entry.getValue().values()) {
                Person person = system.people.get(record.personId);
                System.out.println(entry.getKey() + "," + person.id + "," + person.name + ","
                        + person.department + "," + record.time.format(DateTimeFormatter.ofPattern("HH:mm"))
                        + "," + (record.late ? "LATE" : "PRESENT") + "," + fmt(record.confidence));
            }
        }
    }

    static void printStatistics(AttendanceSystem system) {
        int trials = 0;
        int correct = 0;
        for (Person person : system.people.values()) {
            for (int i = 0; i < 25; i++) {
                double[] scan = FacePatterns.noisyCopy(person.template(), 0.08,
                        person.id * 100000L + i * 31L);
                Match match = system.recognize(scan);
                trials++;
                if (match != null && match.person.id == person.id) {
                    correct++;
                }
            }
        }
        int unknownTrials = 50;
        int rejected = 0;
        for (int i = 0; i < unknownTrials; i++) {
            double[] scan = FacePatterns.fromSeed(900000L + i * 15485863L);
            if (system.recognize(scan) == null) {
                rejected++;
            }
        }
        System.out.println("Recognition statistics on simulated scans (noise 0.08):");
        System.out.println("  Enrolled people: " + system.people.size());
        System.out.println("  Known-face trials: " + trials + ", correct: " + correct
                + " (" + fmt(correct * 100.0 / trials) + "%)");
        System.out.println("  Unknown-face trials: " + unknownTrials + ", rejected: " + rejected
                + " (" + fmt(rejected * 100.0 / unknownTrials) + "%)");
        System.out.println("  Confidence threshold: " + fmt(system.confidenceThreshold) + "%");
        System.out.println("  Session days recorded: " + system.sessionDates.size());
    }

    static void runMenu() {
        AttendanceSystem system = seededSystem();
        Console console = new Console();
        System.out.println("P9 Face Recognition Attendance");
        System.out.println("Face patterns are 16-dimension feature vectors that stand in for extracted");
        System.out.println("face embeddings. This program has no camera and does not use OpenCV.");
        System.out.println("Sample data loaded: " + system.people.size() + " people, "
                + system.sessionDates.size() + " seeded session days.");
        try {
            while (true) {
                System.out.println();
                System.out.println("1 Enroll person");
                System.out.println("2 Add face sample to person");
                System.out.println("3 Scan simulated face of enrolled person");
                System.out.println("4 Scan unknown face");
                System.out.println("5 View enrolled people and pattern");
                System.out.println("6 Today attendance");
                System.out.println("7 Monthly and department reports");
                System.out.println("8 Export attendance CSV");
                System.out.println("9 Threshold settings");
                System.out.println("10 Recognition statistics");
                System.out.println("0 Exit");
                int choice = console.integer("Choice: ", 0, 10);
                switch (choice) {
                    case 0 -> {
                        System.out.println("Goodbye.");
                        return;
                    }
                    case 1 -> {
                        int id = console.integer("Person ID: ", 1, 999999);
                        String name = console.line("Name: ");
                        String department = console.line("Department: ");
                        if (name.isEmpty() || department.isEmpty()) {
                            System.out.println("Name and department must not be empty.");
                        } else if (system.enroll(new Person(id, name, department,
                                FacePatterns.fromSeed(id * 7919L)))) {
                            System.out.println("Enrolled " + name + " with a generated face pattern.");
                            printPattern(system.people.get(id).template());
                        } else {
                            System.out.println("ID " + id + " is already enrolled.");
                        }
                    }
                    case 2 -> {
                        int id = console.integer("Person ID: ", 1, 999999);
                        Person person = system.people.get(id);
                        if (person == null) {
                            System.out.println("No enrolled person with ID " + id + ".");
                        } else {
                            person.samples.add(FacePatterns.noisyCopy(person.template(), 0.05,
                                    System.nanoTime()));
                            System.out.println("Sample added for " + person.name + ". Total samples: "
                                    + person.samples.size() + ". Template is the sample average.");
                        }
                    }
                    case 3 -> {
                        int id = console.integer("Person ID to simulate: ", 1, 999999);
                        Person person = system.people.get(id);
                        if (person == null) {
                            System.out.println("No enrolled person with ID " + id + ".");
                        } else {
                            double noise = console.decimal("Scan noise 0.00 to 0.50: ", 0.0, 0.5);
                            double[] scan = FacePatterns.noisyCopy(person.template(), noise,
                                    System.nanoTime());
                            handleScan(system, scan, "Simulated scan of " + person.name
                                    + " with noise " + fmt(noise) + ":");
                        }
                    }
                    case 4 -> {
                        double[] scan = FacePatterns.fromSeed(System.nanoTime());
                        handleScan(system, scan, "Simulated scan of an unknown face:");
                    }
                    case 5 -> {
                        printPeople(system);
                        int id = console.integer("Person ID for pattern, 0 to skip: ", 0, 999999);
                        Person person = system.people.get(id);
                        if (person != null) {
                            System.out.println("Face pattern template for " + person.name + ":");
                            printPattern(person.template());
                        } else if (id != 0) {
                            System.out.println("No enrolled person with ID " + id + ".");
                        }
                    }
                    case 6 -> printToday(system);
                    case 7 -> printReports(system);
                    case 8 -> printCsv(system);
                    case 9 -> {
                        System.out.println("Current confidence threshold: "
                                + fmt(system.confidenceThreshold) + "%");
                        System.out.println("Current late cutoff: " + system.lateCutoff);
                        system.confidenceThreshold = console.decimal(
                                "New confidence threshold 50 to 99.9: ", 50.0, 99.9);
                        int hour = console.integer("Late cutoff hour 0 to 23: ", 0, 23);
                        int minute = console.integer("Late cutoff minute 0 to 59: ", 0, 59);
                        system.lateCutoff = LocalTime.of(hour, minute);
                        System.out.println("Settings updated: threshold " + fmt(system.confidenceThreshold)
                                + "%, late cutoff " + system.lateCutoff + ".");
                    }
                    case 10 -> printStatistics(system);
                    default -> System.out.println("Unknown choice.");
                }
            }
        } catch (InputClosed e) {
            System.out.println("Input closed. Exiting.");
        }
    }

    static void check(boolean condition, String label) {
        System.out.println((condition ? "PASS " : "FAIL ") + label);
        if (!condition) {
            throw new IllegalStateException("Selftest failed: " + label);
        }
    }

    static void runSelftest() {
        AttendanceSystem system = new AttendanceSystem();
        Person asha = new Person(101, "Asha Verma", "Engineering", FacePatterns.fromSeed(101 * 7919L));
        Person rohan = new Person(102, "Rohan Mehta", "Engineering", FacePatterns.fromSeed(102 * 7919L));
        system.enroll(asha);
        system.enroll(rohan);
        double[] exact = asha.template().clone();
        List<Match> ranked = system.rankMatches(exact);
        check(Math.abs(ranked.get(0).distance) < 1e-9, "exact match distance 0");
        check(Math.abs(ranked.get(0).confidence - 100.0) < 1e-9, "exact match confidence 100");
        check(ranked.get(0).person.id == 101, "exact match identifies Asha");
        double[] noisy = FacePatterns.noisyCopy(asha.template(), 0.08, 424242L);
        Match noisyMatch = system.recognize(noisy);
        check(noisyMatch != null && noisyMatch.person.id == 101, "noisy variant recognized as Asha");
        double[] unknown = FacePatterns.fromSeed(987654321L);
        check(system.recognize(unknown) == null, "unknown face rejected below threshold");
        LocalDate day = LocalDate.of(2026, 12, 17);
        check(system.markAttendance(101, day, LocalTime.of(9, 10), 98.0) == MarkResult.MARKED_PRESENT,
                "on-time scan marked present");
        check(system.markAttendance(101, day, LocalTime.of(9, 12), 97.0) == MarkResult.ALREADY_MARKED,
                "duplicate same-day scan prevented");
        check(system.markAttendance(102, day, LocalTime.of(9, 45), 96.0) == MarkResult.MARKED_LATE,
                "scan after 09:30 cutoff marked late");
        system.markAttendance(101, LocalDate.of(2026, 12, 16), LocalTime.of(9, 5), 98.0);
        system.sessionDates.add(LocalDate.of(2026, 12, 15));
        system.sessionDates.add(LocalDate.of(2026, 12, 14));
        check(system.sessionDaysInMonth(2026, 12) == 4, "four December session days");
        check(Math.abs(system.monthlyPercentage(101, 2026, 12) - 50.0) < 1e-9,
                "Asha monthly percentage exactly 50");
        check(Math.abs(system.monthlyPercentage(102, 2026, 12) - 25.0) < 1e-9,
                "Rohan monthly percentage exactly 25");
        check(system.absentOn(day).isEmpty(), "nobody absent after both marked");
        System.out.println("Selftest complete: all checks passed.");
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("selftest")) {
            runSelftest();
            return;
        }
        runMenu();
    }
}
