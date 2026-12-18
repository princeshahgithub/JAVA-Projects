// #11
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class P11_AI_Chatbot {
    static final Set<String> STOPWORDS = new HashSet<>(Arrays.asList(
        "a", "an", "the", "to", "of", "for", "me", "i", "you", "please", "can", "could",
        "do", "does", "is", "are", "in", "on", "and", "or", "my", "it", "this", "that",
        "with", "about", "tell", "give", "show", "what", "how", "why", "when", "which"));
    static final Map<String, Integer> SENTIMENT = buildSentiment();
    static final Map<String, String> CONCEPTS = buildConcepts();
    static final String[][] PROJECTS = {
        {"To-Do List", "Basic", "menu-driven task list with ArrayList CRUD and validated input", "complete"},
        {"Number Guessing Game", "Basic", "guess a number from 1 to 100 with hints and replay", "complete"},
        {"Temperature Converter", "Basic", "Celsius, Fahrenheit, and Kelvin conversion with absolute-zero checks", "complete"},
        {"Tic-Tac-Toe Game", "Intermediate", "two-player Swing GUI game with win detection", "complete"},
        {"Hospital Management System", "Intermediate", "patients, doctors, appointments, billing, dashboard, console and Swing GUI", "complete"},
        {"Chat Application", "Intermediate+", "socket client-server chat with threads, private messages, and logging", "complete"},
        {"Weather App", "Advanced", "city search, forecasts, unit toggle, alerts, sample data with optional live API", "complete"},
        {"E-commerce System", "Advanced", "catalog, cart, coupons, GST checkout, orders, inventory, and statistics", "complete"},
        {"Face Recognition Attendance", "Advanced+", "synthetic face preprocessing, 128-dimension embeddings, calibration, liveness, attendance analytics", "complete"},
        {"Hotel Booking System", "Advanced+", "dynamic pricing, revenue forecast, smart allocation, loyalty, housekeeping, channels, 3D building demo", "complete"},
        {"AI Chatbot", "Expert", "NLP pipeline, TF-IDF, Naive Bayes intent classification, dialogue context, teachable fallback", "complete"},
        {"Social Media App", "Expert+", "users, posts, likes, comments, follows, feed generation, notifications", "upcoming"}
    };
    static final String[] JOKES = {
        "Why do Java developers wear glasses? Because they do not C sharp.",
        "There are only 10 types of people: those who understand binary and those who do not.",
        "Why did the developer go broke? He used up all his cache."
    };

    static Map<String, Integer> buildSentiment() {
        Map<String, Integer> map = new HashMap<>();
        for (String word : new String[]{"good", "great", "awesome", "excellent", "love", "happy", "nice", "cool", "amazing", "best", "thanks", "thank"}) {
            map.put(word, 1);
        }
        for (String word : new String[]{"bad", "terrible", "awful", "hate", "sad", "angry", "worst", "boring", "stupid", "broken", "fail"}) {
            map.put(word, -1);
        }
        return map;
    }

    static Map<String, String> buildConcepts() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("oop", "OOP organizes code around objects that bundle state and behavior. Java supports encapsulation, inheritance, polymorphism, and abstraction.");
        map.put("inheritance", "Inheritance lets a class reuse and extend another class with extends. P5 uses it: Patient, Doctor, and Staff extend Person.");
        map.put("polymorphism", "Polymorphism lets one reference type behave differently at runtime through method overriding, so a Person reference can act as a Patient or Doctor.");
        map.put("encapsulation", "Encapsulation hides fields behind private access and exposes controlled methods, protecting invariants like a valid age or price.");
        map.put("abstraction", "Abstraction shows what an object does and hides how, using abstract classes and interfaces such as the hotel repository interface in P10.");
        map.put("exception", "Exceptions separate error handling from normal flow with try, catch, and finally. Checked exceptions must be handled or declared.");
        map.put("thread", "A thread is an independent path of execution. P6 uses a thread pool so each chat client is handled concurrently.");
        map.put("collection", "Collections store groups of objects: ArrayList for ordered lists, HashMap for key lookup, HashSet for uniqueness.");
        map.put("interface", "An interface declares behavior without implementation. Classes implement it, which keeps code loosely coupled and testable.");
        map.put("generics", "Generics add compile-time type safety to collections, so List<String> rejects non-String values before runtime.");
        map.put("stream", "Streams process collections declaratively with filter, map, and collect, replacing manual loops for data pipelines.");
        map.put("lambda", "A lambda is a compact anonymous function, used with functional interfaces for sorting, filtering, and event handling.");
        map.put("jvm", "The JVM runs compiled bytecode on any platform, handling memory management, garbage collection, and just-in-time compilation.");
        return map;
    }

    static String stem(String word) {
        String w = word;
        if (w.length() > 4 && w.endsWith("ies")) {
            w = w.substring(0, w.length() - 3) + "y";
        } else if (w.length() > 5 && w.endsWith("ing")) {
            w = w.substring(0, w.length() - 3);
            if (w.length() > 3 && w.charAt(w.length() - 1) == w.charAt(w.length() - 2)) {
                w = w.substring(0, w.length() - 1);
            }
        } else if (w.length() > 4 && w.endsWith("ed")) {
            w = w.substring(0, w.length() - 2);
        } else if (w.length() > 4 && w.endsWith("es")) {
            w = w.substring(0, w.length() - 2);
        } else if (w.length() > 3 && w.endsWith("s") && !w.endsWith("ss")) {
            w = w.substring(0, w.length() - 1);
        }
        return w;
    }

    static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        for (String raw : text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (!raw.isEmpty() && !STOPWORDS.contains(raw)) {
                tokens.add(stem(raw));
            }
        }
        return tokens;
    }

    static List<String> features(String text) {
        List<String> tokens = tokenize(text);
        List<String> feats = new ArrayList<>(tokens);
        for (int i = 0; i + 1 < tokens.size(); i++) {
            feats.add(tokens.get(i) + "_" + tokens.get(i + 1));
        }
        return feats;
    }

    static class Example {
        final String intent;
        final String text;
        Example(String intent, String text) {
            this.intent = intent;
            this.text = text;
        }
    }

    static class Prediction {
        final String intent;
        final double confidence;
        final List<Map.Entry<String, Double>> ranked;
        Prediction(String intent, double confidence, List<Map.Entry<String, Double>> ranked) {
            this.intent = intent;
            this.confidence = confidence;
            this.ranked = ranked;
        }
    }

    static class Classifier {
        final List<Example> training = new ArrayList<>();
        final Map<String, Double> idf = new HashMap<>();
        final Map<String, Map<String, Double>> featureTotals = new HashMap<>();
        final Map<String, Double> classTotals = new HashMap<>();
        final Map<String, Integer> classCounts = new HashMap<>();
        int vocabSize;

        void add(String intent, String text) {
            training.add(new Example(intent, text));
        }

        void train() {
            idf.clear();
            featureTotals.clear();
            classTotals.clear();
            classCounts.clear();
            Map<String, Integer> docFreq = new HashMap<>();
            List<List<String>> docs = new ArrayList<>();
            for (Example ex : training) {
                List<String> feats = features(ex.text);
                docs.add(feats);
                for (String f : new HashSet<>(feats)) {
                    docFreq.merge(f, 1, Integer::sum);
                }
                classCounts.merge(ex.intent, 1, Integer::sum);
            }
            int n = training.size();
            for (Map.Entry<String, Integer> e : docFreq.entrySet()) {
                idf.put(e.getKey(), Math.log((1.0 + n) / (1.0 + e.getValue())) + 1.0);
            }
            vocabSize = idf.size();
            for (int i = 0; i < training.size(); i++) {
                String intent = training.get(i).intent;
                Map<String, Double> totals = featureTotals.computeIfAbsent(intent, k -> new HashMap<>());
                for (String f : docs.get(i)) {
                    double weight = idf.getOrDefault(f, 1.0);
                    totals.merge(f, weight, Double::sum);
                    classTotals.merge(intent, weight, Double::sum);
                }
            }
        }

        Prediction predict(String text) {
            Map<String, Double> counts = new HashMap<>();
            for (String f : features(text)) {
                counts.merge(f, idf.getOrDefault(f, Math.log(1.0 + training.size()) + 1.0), Double::sum);
            }
            Map<String, Double> scores = new HashMap<>();
            double alpha = 0.1;
            for (String intent : classCounts.keySet()) {
                double score = Math.log((double) classCounts.get(intent) / training.size());
                double denom = classTotals.getOrDefault(intent, 0.0) + alpha * Math.max(1, vocabSize);
                Map<String, Double> totals = featureTotals.getOrDefault(intent, new HashMap<>());
                for (Map.Entry<String, Double> e : counts.entrySet()) {
                    double theta = (totals.getOrDefault(e.getKey(), 0.0) + alpha) / denom;
                    score += e.getValue() * Math.log(theta);
                }
                scores.put(intent, score);
            }
            double max = scores.values().stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
            Map<String, Double> probs = new HashMap<>();
            double sum = 0.0;
            for (Map.Entry<String, Double> e : scores.entrySet()) {
                double p = Math.exp(e.getValue() - max);
                probs.put(e.getKey(), p);
                sum += p;
            }
            List<Map.Entry<String, Double>> ranked = new ArrayList<>();
            for (Map.Entry<String, Double> e : probs.entrySet()) {
                ranked.add(Map.entry(e.getKey(), e.getValue() / sum));
            }
            ranked.sort(Map.Entry.<String, Double>comparingByValue().reversed());
            return new Prediction(ranked.get(0).getKey(), ranked.get(0).getValue(), ranked);
        }
    }

    static void addCorpus(Classifier c) {
        String[][] corpus = {
            {"greeting", "hello", "hi there", "hey", "good morning", "good evening", "hello chatbot", "hi how are you", "hey friend", "greetings", "hello there bot"},
            {"goodbye", "goodbye", "bye", "see you later", "good night", "bye bye", "see you soon", "i am leaving", "farewell", "talk later", "exit chat"},
            {"help", "help", "what can you do", "show commands", "how do i use this", "list features", "help me", "options menu", "what commands exist", "guide me", "capabilities"},
            {"java_concept", "explain inheritance in java", "what is polymorphism", "define encapsulation", "how do threads work", "explain collections", "what is an interface", "generics explained", "lambda expressions", "streams in java", "exception handling", "what is oop", "abstraction concept"},
            {"project_info", "tell me about project p8", "what is p5 hospital", "describe p10 hotel booking", "details of p9 face recognition", "project p3 temperature", "what does p6 chat do", "info about p12 social media", "explain p7 weather app", "p11 chatbot project details", "show p1 todo list"},
            {"recommendation", "which project should i learn next", "recommend a project for beginner", "suggest next project advanced", "what should i build after basics", "project recommendation expert level", "learning path suggestion", "which project suits intermediate", "recommend something to practice", "next step in roadmap", "suggest a challenging project"},
            {"weather", "how is the weather today", "will it rain tomorrow", "weather forecast please", "is it hot outside", "temperature today", "sunny or cloudy", "weather in mumbai", "rain prediction", "climate today", "forecast for weekend"},
            {"joke", "tell me a joke", "make me laugh", "funny joke please", "another joke", "joke about java", "say something funny", "humor me", "crack a joke", "funny line", "entertain me"},
            {"thanks", "thank you", "thanks a lot", "that was helpful thanks", "appreciate it", "great thanks", "thank you so much", "thanks bot", "helpful answer thanks", "many thanks", "grateful"},
            {"memory_name", "my name is prince", "what is my name", "remember my name", "i am called alex", "do you know my name", "call me sam", "my name please", "who am i", "name memory check", "remember me"},
            {"time_date", "what time is it", "current date today", "tell me the time", "what day is today", "date and time now", "clock time please", "today date", "current time", "day of week", "timestamp now"},
            {"calculate", "calculate 12 plus 8", "what is 45 divided by 9", "compute 7 times 6", "solve 100 minus 37", "calculate (3+4)*5", "math 15 percent of 200", "add numbers 22 and 18", "multiply 9 by 9", "evaluate expression 2+3*4", "arithmetic sum"}
        };
        for (String[] row : corpus) {
            for (int i = 1; i < row.length; i++) {
                c.add(row[0], row[i]);
            }
        }
    }

    static List<Example> heldOut() {
        List<Example> list = new ArrayList<>();
        String[][] rows = {
            {"greeting", "hello bot good to see you", "hi friend how goes it", "hey there"},
            {"goodbye", "bye for now see you", "goodbye friend", "leaving now farewell"},
            {"help", "show me your features", "commands list please", "how can you help me"},
            {"java_concept", "explain polymorphism with example", "what are java threads", "inheritance meaning in java"},
            {"project_info", "describe project p10", "what is the p8 ecommerce project", "details about p9"},
            {"recommendation", "suggest a project for advanced learner", "which project next for beginner", "recommend my next build"},
            {"weather", "forecast for tomorrow rain", "how hot is it today weather", "weather update please"},
            {"joke", "tell a funny joke", "make me laugh with humor", "another funny one"},
            {"thanks", "thank you very much", "thanks that helped", "appreciate your help thanks"},
            {"memory_name", "what name did i tell you", "remember what my name is", "who am i again"},
            {"time_date", "tell current time", "what is today date", "day and time now"},
            {"calculate", "calculate 6 times 7", "what is 90 divided by 10", "compute 25 plus 17"}
        };
        for (String[] row : rows) {
            for (int i = 1; i < row.length; i++) {
                list.add(new Example(row[0], row[i]));
            }
        }
        return list;
    }

    static class Entities {
        Integer project;
        String level;
        String name;
        final List<Double> numbers = new ArrayList<>();
    }

    static Entities extract(String text) {
        Entities e = new Entities();
        String lower = text.toLowerCase(Locale.ROOT);
        Matcher pm = Pattern.compile("\\bp\\s?(1[0-2]|[1-9])\\b").matcher(lower);
        if (pm.find()) {
            e.project = Integer.parseInt(pm.group(1));
        }
        for (String level : new String[]{"beginner", "basic", "intermediate", "advanced", "expert"}) {
            if (lower.contains(level)) {
                e.level = level.equals("beginner") ? "basic" : level;
                break;
            }
        }
        Matcher nm = Pattern.compile("(?:my name is|call me|i am called)\\s+([a-zA-Z]+)").matcher(lower);
        if (nm.find()) {
            String raw = nm.group(1);
            e.name = raw.substring(0, 1).toUpperCase(Locale.ROOT) + raw.substring(1);
        }
        Matcher num = Pattern.compile("-?\\d+(?:\\.\\d+)?").matcher(lower);
        while (num.find()) {
            try {
                e.numbers.add(Double.parseDouble(num.group()));
            } catch (NumberFormatException ignored) {
                e.numbers.size();
            }
        }
        return e;
    }

    static int sentimentScore(String text) {
        int score = 0;
        for (String raw : text.toLowerCase(Locale.ROOT).split("[^a-z]+")) {
            score += SENTIMENT.getOrDefault(raw, 0);
        }
        return score;
    }

    static class Calculator {
        private final String expr;
        private int pos;
        Calculator(String expr) {
            this.expr = expr;
        }
        double parse() {
            double value = parseExpr();
            skip();
            if (pos != expr.length()) {
                throw new IllegalArgumentException("Unexpected character at " + pos);
            }
            return value;
        }
        private void skip() {
            while (pos < expr.length() && expr.charAt(pos) == ' ') {
                pos++;
            }
        }
        private boolean eat(char ch) {
            skip();
            if (pos < expr.length() && expr.charAt(pos) == ch) {
                pos++;
                return true;
            }
            return false;
        }
        private double parseExpr() {
            double value = parseTerm();
            while (true) {
                if (eat('+')) {
                    value += parseTerm();
                } else if (eat('-')) {
                    value -= parseTerm();
                } else {
                    return value;
                }
            }
        }
        private double parseTerm() {
            double value = parseFactor();
            while (true) {
                if (eat('*')) {
                    value *= parseFactor();
                } else if (eat('/')) {
                    double divisor = parseFactor();
                    if (divisor == 0.0) {
                        throw new IllegalArgumentException("Division by zero");
                    }
                    value /= divisor;
                } else if (eat('%')) {
                    double divisor = parseFactor();
                    if (divisor == 0.0) {
                        throw new IllegalArgumentException("Modulo by zero");
                    }
                    value %= divisor;
                } else {
                    return value;
                }
            }
        }
        private double parseFactor() {
            if (eat('+')) {
                return parseFactor();
            }
            if (eat('-')) {
                return -parseFactor();
            }
            if (eat('(')) {
                double value = parseExpr();
                if (!eat(')')) {
                    throw new IllegalArgumentException("Missing closing parenthesis");
                }
                return value;
            }
            skip();
            int start = pos;
            while (pos < expr.length() && (Character.isDigit(expr.charAt(pos)) || expr.charAt(pos) == '.')) {
                pos++;
            }
            if (start == pos) {
                throw new IllegalArgumentException("Expected a number at " + pos);
            }
            return Double.parseDouble(expr.substring(start, pos));
        }
    }

    static String extractExpression(String text) {
        String lower = text.toLowerCase(Locale.ROOT)
            .replace("plus", "+").replace("minus", "-")
            .replace("times", "*").replace("multiplied by", "*")
            .replace("divided by", "/").replace("percent of", "*0.01*");
        StringBuilder sb = new StringBuilder();
        for (char ch : lower.toCharArray()) {
            if (Character.isDigit(ch) || ".+-*/%() ".indexOf(ch) >= 0) {
                sb.append(ch);
            }
        }
        return sb.toString().trim();
    }

    static String formatNumber(double value) {
        if (value == Math.rint(value) && Math.abs(value) < 1e15) {
            return String.valueOf((long) value);
        }
        return String.format(Locale.ROOT, "%.4f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    static class Bot {
        final Classifier classifier = new Classifier();
        final Map<String, String> learned = new LinkedHashMap<>();
        final Path learnedFile;
        String userName;
        String userLevel;
        String interest;
        Integer lastProject;
        String lastConcept;
        String lastIntent;
        String pendingFirst;
        String pendingSecond;
        boolean awaitingLevel;
        boolean debug;
        int jokeIndex;
        int turns;
        int fallbacks;

        Bot(Path learnedFile) {
            this.learnedFile = learnedFile;
            addCorpus(classifier);
            classifier.train();
            loadLearned();
        }

        void loadLearned() {
            if (learnedFile == null || !Files.exists(learnedFile)) {
                return;
            }
            try (BufferedReader reader = Files.newBufferedReader(learnedFile, StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] parts = line.split("\t", 2);
                    if (parts.length == 2) {
                        learned.put(parts[0], parts[1]);
                    }
                }
            } catch (IOException e) {
                System.out.println("Could not load learned answers: " + e.getMessage());
            }
        }

        void saveLearned() {
            if (learnedFile == null) {
                return;
            }
            try (BufferedWriter writer = Files.newBufferedWriter(learnedFile, StandardCharsets.UTF_8)) {
                for (Map.Entry<String, String> e : learned.entrySet()) {
                    writer.write(e.getKey().replace("\t", " ") + "\t" + e.getValue().replace("\t", " "));
                    writer.newLine();
                }
            } catch (IOException e) {
                System.out.println("Could not save learned answers: " + e.getMessage());
            }
        }

        String normalize(String text) {
            return String.join(" ", tokenize(text));
        }

        String learnedAnswer(String text) {
            String key = normalize(text);
            if (learned.containsKey(key)) {
                return learned.get(key);
            }
            Set<String> mine = new HashSet<>(tokenize(text));
            for (Map.Entry<String, String> e : learned.entrySet()) {
                Set<String> theirs = new HashSet<>(Arrays.asList(e.getKey().split(" ")));
                Set<String> inter = new HashSet<>(mine);
                inter.retainAll(theirs);
                Set<String> union = new HashSet<>(mine);
                union.addAll(theirs);
                if (!union.isEmpty() && (double) inter.size() / union.size() >= 0.8) {
                    return e.getValue();
                }
            }
            return null;
        }

        String projectText(int rank) {
            String[] p = PROJECTS[rank - 1];
            return "P" + rank + " " + p[0] + " (" + p[1] + ", " + p[3] + "): " + p[2] + ".";
        }

        String recommend(String level) {
            if (level == null) {
                awaitingLevel = true;
                return "What is your current level: basic, intermediate, advanced, or expert?";
            }
            userLevel = level;
            awaitingLevel = false;
            switch (level) {
                case "basic":
                    lastProject = 2;
                    return "Start with P1 To-Do List, then P2 Number Guessing Game for loops and conditionals. Say yes for details on P2.";
                case "intermediate":
                    lastProject = 6;
                    return "Try P5 Hospital Management for OOP depth, then P6 Chat Application for sockets and threads. Say yes for details on P6.";
                case "advanced":
                    lastProject = 9;
                    return "P8 E-commerce System builds domain modeling, then P9 Face Recognition Attendance adds embeddings and calibration. Say yes for details on P9.";
                default:
                    lastProject = 11;
                    return "You are ready for P11 AI Chatbot, this very program, then the P12 Social Media App finale. Say yes for details on P11.";
            }
        }

        String respondIntent(String intent, String text, Entities e) {
            lastIntent = intent;
            switch (intent) {
                case "greeting":
                    return "Hello" + (userName != null ? " " + userName : "") + ". Ask me about Java concepts, projects P1 to P12, or say help.";
                case "goodbye":
                    return "Goodbye" + (userName != null ? " " + userName : "") + ". Keep building one project at a time.";
                case "help":
                    return "I can explain Java concepts, describe projects P1 to P12, recommend your next project, calculate, tell jokes, remember your name, and learn from /teach. Commands: /help /stats /eval /teach question => answer /train intent | example /debug /quit.";
                case "java_concept": {
                    String lower = text.toLowerCase(Locale.ROOT);
                    for (Map.Entry<String, String> entry : CONCEPTS.entrySet()) {
                        if (lower.contains(entry.getKey())) {
                            lastConcept = entry.getKey();
                            interest = entry.getKey();
                            return entry.getValue();
                        }
                    }
                    return "Ask about a specific concept: OOP, inheritance, polymorphism, encapsulation, abstraction, exceptions, threads, collections, interfaces, generics, streams, lambdas, or the JVM.";
                }
                case "project_info": {
                    int rank = e.project != null ? e.project : (lastProject != null ? lastProject : 11);
                    lastProject = rank;
                    return projectText(rank);
                }
                case "recommendation":
                    return recommend(e.level != null ? e.level : userLevel);
                case "weather":
                    return "I do not fetch live weather. P7 Weather App does city search and forecasts on labeled sample data, with optional OpenWeatherMap fetching when an API key is set.";
                case "joke":
                    return JOKES[jokeIndex++ % JOKES.length];
                case "thanks":
                    return "You are welcome" + (userName != null ? " " + userName : "") + ". Happy to help with the next project.";
                case "memory_name": {
                    if (e.name != null) {
                        userName = e.name;
                        return "Nice to meet you, " + userName + ". I will remember your name in this session.";
                    }
                    if (userName != null) {
                        return "Your name is " + userName + ".";
                    }
                    return "You have not told me yet. Say: my name is <your name>.";
                }
                case "time_date":
                    return "It is " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy, HH:mm:ss")) + ".";
                case "calculate": {
                    String expr = extractExpression(text);
                    if (expr.isEmpty() || !expr.matches(".*\\d.*")) {
                        return "Give me an expression like: calculate (12 + 8) * 3";
                    }
                    try {
                        return expr.replace(" ", "") + " = " + formatNumber(new Calculator(expr).parse());
                    } catch (RuntimeException ex) {
                        return "I could not calculate that: " + ex.getMessage();
                    }
                }
                default:
                    return fallback(text);
            }
        }

        String fallback(String text) {
            fallbacks++;
            return "I am not sure about that yet. Teach me with: /teach " + text + " => <your answer>. Or ask about Java concepts or projects P1 to P12.";
        }

        String reply(String raw) {
            String text = raw.trim();
            turns++;
            if (text.isEmpty()) {
                return "Say something, or type /help.";
            }
            String lower = text.toLowerCase(Locale.ROOT);
            Entities e = extract(text);
            if (e.name != null) {
                userName = e.name;
            }
            if (pendingFirst != null) {
                String first = pendingFirst;
                String second = pendingSecond;
                pendingFirst = null;
                pendingSecond = null;
                if (lower.equals("1") || lower.equals("yes") || lower.contains(first.replace("_", " "))) {
                    return respondIntent(first, text, e);
                }
                if (lower.equals("2") || lower.contains(second.replace("_", " "))) {
                    return respondIntent(second, text, e);
                }
            }
            if (awaitingLevel && e.level != null) {
                return recommend(e.level);
            }
            if (lower.equals("yes") && lastProject != null) {
                return projectText(lastProject);
            }
            if (lower.contains("tell me more") || lower.equals("more")) {
                if (lastConcept != null) {
                    return CONCEPTS.get(lastConcept) + " In this repository, look for it in the project demos and code linked from the showcase.";
                }
                if (lastProject != null) {
                    return projectText(lastProject) + " It has a live demo on the showcase unless it is the upcoming finale.";
                }
                return "Tell me more about what: a Java concept, or a project like P8?";
            }
            if (lower.startsWith("what about") && e.project != null) {
                lastProject = e.project;
                lastIntent = "project_info";
                return projectText(e.project);
            }
            String learnedHit = learnedAnswer(text);
            if (learnedHit != null) {
                lastIntent = "learned";
                return learnedHit;
            }
            boolean anyKnown = false;
            for (String token : tokenize(text)) {
                if (classifier.idf.containsKey(token)) {
                    anyKnown = true;
                    break;
                }
            }
            if (!anyKnown) {
                return fallback(text);
            }
            Prediction pred = classifier.predict(text);
            if (debug) {
                System.out.printf(Locale.ROOT, "[debug] intent=%s confidence=%.1f%% second=%s %.1f%% sentiment=%d%n",
                    pred.intent, pred.confidence * 100,
                    pred.ranked.size() > 1 ? pred.ranked.get(1).getKey() : "none",
                    pred.ranked.size() > 1 ? pred.ranked.get(1).getValue() * 100 : 0.0,
                    sentimentScore(text));
            }
            if (pred.confidence < 0.40 && pred.ranked.size() > 1) {
                pendingFirst = pred.ranked.get(0).getKey();
                pendingSecond = pred.ranked.get(1).getKey();
                return "I am not fully sure. Did you mean 1) " + pendingFirst.replace("_", " ")
                    + " or 2) " + pendingSecond.replace("_", " ") + "? Reply 1 or 2.";
            }
            if (pred.confidence < 0.25) {
                return fallback(text);
            }
            return respondIntent(pred.intent, text, e);
        }

        String teach(String question, String answer) {
            learned.put(normalize(question), answer.trim());
            saveLearned();
            return "Learned. Ask me \"" + question.trim() + "\" again and I will recall it.";
        }

        String trainExample(String intent, String example) {
            if (!classifier.classCounts.containsKey(intent)) {
                return "Unknown intent " + intent + ". Known intents: " + String.join(", ", new TreeMap<>(classifier.classCounts).keySet());
            }
            classifier.add(intent, example);
            classifier.train();
            return "Added training example to " + intent + " and retrained. Corpus now " + classifier.training.size() + " examples.";
        }

        String stats() {
            return "Corpus " + classifier.training.size() + " examples, vocabulary " + classifier.vocabSize
                + " features, intents " + classifier.classCounts.size() + ", learned answers " + learned.size()
                + ", turns " + turns + ", fallbacks " + fallbacks
                + ", memory name=" + (userName == null ? "unknown" : userName)
                + " level=" + (userLevel == null ? "unknown" : userLevel)
                + " interest=" + (interest == null ? "none" : interest) + ".";
        }

        String evaluate() {
            List<Example> test = heldOut();
            Map<String, int[]> perIntent = new TreeMap<>();
            Map<String, Integer> confusions = new HashMap<>();
            int correct = 0;
            for (Example ex : test) {
                String predicted = classifier.predict(ex.text).intent;
                perIntent.computeIfAbsent(ex.intent, k -> new int[3]);
                perIntent.computeIfAbsent(predicted, k -> new int[3]);
                if (predicted.equals(ex.intent)) {
                    correct++;
                    perIntent.get(ex.intent)[0]++;
                } else {
                    perIntent.get(ex.intent)[2]++;
                    perIntent.get(predicted)[1]++;
                    confusions.merge(ex.intent + " -> " + predicted, 1, Integer::sum);
                }
            }
            StringBuilder sb = new StringBuilder();
            sb.append(String.format(Locale.ROOT, "Held-out accuracy %d/%d = %.1f%%%n", correct, test.size(), 100.0 * correct / test.size()));
            for (Map.Entry<String, int[]> entry : perIntent.entrySet()) {
                int tp = entry.getValue()[0];
                int fp = entry.getValue()[1];
                int fn = entry.getValue()[2];
                double precision = tp + fp == 0 ? 0.0 : (double) tp / (tp + fp);
                double recall = tp + fn == 0 ? 0.0 : (double) tp / (tp + fn);
                sb.append(String.format(Locale.ROOT, "%s precision %.2f recall %.2f%n", entry.getKey(), precision, recall));
            }
            if (confusions.isEmpty()) {
                sb.append("Confusion pairs: none");
            } else {
                List<Map.Entry<String, Integer>> sorted = new ArrayList<>(confusions.entrySet());
                sorted.sort(Map.Entry.<String, Integer>comparingByValue().reversed());
                sb.append("Top confusion pairs: ");
                for (int i = 0; i < Math.min(3, sorted.size()); i++) {
                    if (i > 0) {
                        sb.append(", ");
                    }
                    sb.append(sorted.get(i).getKey()).append(" x").append(sorted.get(i).getValue());
                }
            }
            return sb.toString();
        }
    }

    static void check(boolean condition, String label, int[] counters) {
        counters[1]++;
        if (condition) {
            counters[0]++;
            System.out.println("PASS " + label);
        } else {
            System.out.println("FAIL " + label);
        }
    }

    static int selftest() throws IOException {
        int[] counters = {0, 0};
        check(tokenize("Hello, Projects!").equals(Arrays.asList("hello", "project")), "tokenizer lowercases, strips punctuation, stems", counters);
        check(stem("learning").equals("learn") && stem("classes").equals("class") && stem("studies").equals("study"), "stemmer suffix rules", counters);
        check(features("java threads").contains("java_thread"), "bigram feature generated", counters);
        Bot bot = new Bot(null);
        check(bot.classifier.predict("hello there friend").intent.equals("greeting"), "classifier greeting", counters);
        check(bot.classifier.predict("explain inheritance in java").intent.equals("java_concept"), "classifier java concept", counters);
        check(bot.classifier.predict("tell me about project p8").intent.equals("project_info"), "classifier project info", counters);
        check(bot.classifier.predict("calculate 6 times 7").intent.equals("calculate"), "classifier calculate", counters);
        check(bot.reply("calculate (12 + 8) * 3").contains("= 60"), "calculator parentheses exact", counters);
        check(bot.reply("what is 45 divided by 9").contains("= 5"), "calculator word operators", counters);
        Entities e = extract("what about P10 for advanced level");
        check(e.project != null && e.project == 10 && "advanced".equals(e.level), "entity project and level", counters);
        check(sentimentScore("great awesome work") == 2 && sentimentScore("bad terrible") == -2, "sentiment lexicon score", counters);
        bot.reply("my name is Prince");
        check(bot.reply("what is my name").contains("Prince"), "context remembers name", counters);
        String rec = bot.reply("which project should i learn next");
        check(rec.contains("level"), "recommendation asks level slot", counters);
        check(bot.reply("advanced").contains("P8"), "follow-up level fills slot", counters);
        check(bot.reply("yes").contains("P9"), "yes follow-up expands recommendation", counters);
        check(bot.reply("what about p8").contains("E-commerce"), "what about project follow-up", counters);
        check(bot.reply("explain polymorphism").contains("Polymorphism"), "concept answer", counters);
        check(bot.reply("tell me more").contains("repository"), "tell me more uses last concept", counters);
        Path temp = Files.createTempFile("chatbot-learned", ".csv");
        Bot learner = new Bot(temp);
        learner.teach("what is the capital of mars colony", "Olympus City, in our fictional roadmap.");
        Bot reloaded = new Bot(temp);
        check(reloaded.reply("what is the capital of mars colony").contains("Olympus"), "learned answer persists and recalls", counters);
        Files.deleteIfExists(temp);
        String eval = bot.evaluate();
        System.out.println(eval);
        check(eval.contains("Held-out accuracy"), "evaluation reports accuracy", counters);
        double accuracy = 0.0;
        Matcher m = Pattern.compile("= ([0-9.]+)%").matcher(eval);
        if (m.find()) {
            accuracy = Double.parseDouble(m.group(1));
        }
        check(accuracy >= 70.0, "held-out accuracy at least 70 percent, actual " + accuracy, counters);
        check(bot.reply("zxqv blorp fnord").length() > 10, "gibberish gets clarification or fallback", counters);
        System.out.println("Selftest " + counters[0] + "/" + counters[1] + " passed");
        return counters[0] == counters[1] ? 0 : 1;
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 0 && args[0].equals("selftest")) {
            System.exit(selftest());
        }
        Bot bot = new Bot(Path.of("chatbot-learned.csv"));
        System.out.println("P11 AI Chatbot. Trained intent classifier plus dialogue manager, pure Java NLP and machine learning core.");
        System.out.println("Honest scope: TF-IDF and Multinomial Naive Bayes trained on a built-in corpus. No TensorFlow, no large language model, no network.");
        System.out.println("Type /help for commands, /quit to exit.");
        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            while (true) {
                System.out.print("You: ");
                if (!scanner.hasNextLine()) {
                    System.out.println();
                    System.out.println("Input closed. Exiting.");
                    break;
                }
                String line = scanner.nextLine().trim();
                String lower = line.toLowerCase(Locale.ROOT);
                if (lower.equals("/quit") || lower.equals("quit")) {
                    System.out.println("Bot: Goodbye. Keep building.");
                    break;
                } else if (lower.equals("/help")) {
                    System.out.println("Bot: " + bot.respondIntent("help", line, extract(line)));
                } else if (lower.equals("/stats")) {
                    System.out.println("Bot: " + bot.stats());
                } else if (lower.equals("/eval")) {
                    System.out.println(bot.evaluate());
                } else if (lower.equals("/debug")) {
                    bot.debug = !bot.debug;
                    System.out.println("Bot: Debug " + (bot.debug ? "on, intent confidence and sentiment shown." : "off."));
                } else if (lower.startsWith("/teach ")) {
                    String body = line.substring(7);
                    int split = body.indexOf("=>");
                    if (split < 0) {
                        System.out.println("Bot: Usage: /teach question => answer");
                    } else {
                        System.out.println("Bot: " + bot.teach(body.substring(0, split), body.substring(split + 2)));
                    }
                } else if (lower.startsWith("/train ")) {
                    String body = line.substring(7);
                    int split = body.indexOf('|');
                    if (split < 0) {
                        System.out.println("Bot: Usage: /train intent | example sentence");
                    } else {
                        System.out.println("Bot: " + bot.trainExample(body.substring(0, split).trim(), body.substring(split + 1).trim()));
                    }
                } else {
                    System.out.println("Bot: " + bot.reply(line));
                }
            }
        }
    }
}
