// #12
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Scanner;
import java.util.Set;
import java.util.TreeMap;

public class P12_Social_Media_App {
    static final class User {
        int id;
        String username;
        String displayName;
        String bio;
        Set<Integer> following = new LinkedHashSet<>();
        Set<Integer> followers = new LinkedHashSet<>();
        Set<Integer> blocked = new HashSet<>();
        Set<Integer> muted = new HashSet<>();
        int[] followerGrowth = new int[7];

        User(int id, String username, String displayName, String bio) {
            this.id = id;
            this.username = username;
            this.displayName = displayName;
            this.bio = bio;
        }
    }

    static final class Comment {
        int userId;
        String text;

        Comment(int userId, String text) {
            this.userId = userId;
            this.text = text;
        }
    }

    static final class Post {
        int id;
        int authorId;
        String text;
        double createdHour;
        int hourOfDay;
        Set<Integer> likes = new LinkedHashSet<>();
        List<Comment> comments = new ArrayList<>();
        int shares;
        boolean removed;
        boolean flagged;

        Post(int id, int authorId, String text, double createdHour, int hourOfDay) {
            this.id = id;
            this.authorId = authorId;
            this.text = text;
            this.createdHour = createdHour;
            this.hourOfDay = hourOfDay;
        }

        List<String> hashtags() {
            List<String> tags = new ArrayList<>();
            for (String word : text.split("\\s+")) {
                if (word.startsWith("#") && word.length() > 1) {
                    tags.add(word.substring(1).replaceAll("[^A-Za-z0-9_]", "").toLowerCase(Locale.ROOT));
                }
            }
            return tags;
        }

        List<String> mentions() {
            List<String> names = new ArrayList<>();
            for (String word : text.split("\\s+")) {
                if (word.startsWith("@") && word.length() > 1) {
                    names.add(word.substring(1).replaceAll("[^A-Za-z0-9_]", "").toLowerCase(Locale.ROOT));
                }
            }
            return names;
        }

        int engagement() {
            return likes.size() * 2 + comments.size() * 3 + shares * 4;
        }
    }

    static final class Story {
        int userId;
        String text;
        double expiresHour;

        Story(int userId, String text, double expiresHour) {
            this.userId = userId;
            this.text = text;
            this.expiresHour = expiresHour;
        }
    }

    static final class Notification {
        int userId;
        String type;
        String text;
        boolean read;

        Notification(int userId, String type, String text) {
            this.userId = userId;
            this.type = type;
            this.text = text;
        }
    }

    static final class Message {
        int fromId;
        int toId;
        String text;

        Message(int fromId, int toId, String text) {
            this.fromId = fromId;
            this.toId = toId;
            this.text = text;
        }
    }

    static final class Report {
        int postId;
        int reporterId;
        String reason;
        String status = "OPEN";

        Report(int postId, int reporterId, String reason) {
            this.postId = postId;
            this.reporterId = reporterId;
            this.reason = reason;
        }
    }

    static final class ScoredPost {
        Post post;
        double total;
        double recency;
        double engagementScore;
        double affinityScore;
        double followedBoost;

        String explain() {
            return String.format(Locale.ROOT,
                    "score %.2f = recency %.2f + engagement %.2f + affinity %.2f + followed boost %.2f",
                    total, recency, engagementScore, affinityScore, followedBoost);
        }
    }

    static final class Suggestion {
        User user;
        int mutual;
        int distance;
    }

    static final class SocialNetwork {
        Map<Integer, User> users = new LinkedHashMap<>();
        Map<String, Integer> byUsername = new HashMap<>();
        Map<Integer, Post> posts = new LinkedHashMap<>();
        List<Story> stories = new ArrayList<>();
        List<Notification> notifications = new ArrayList<>();
        List<Message> messages = new ArrayList<>();
        List<Report> reports = new ArrayList<>();
        Map<String, Integer> affinity = new HashMap<>();
        double nowHour = 10000.0;
        int nextUserId = 1;
        int nextPostId = 1;
        static final String[] PROFANITY = {"damn", "hell", "stupid", "idiot", "hateyou"};

        User addUser(String username, String displayName, String bio) {
            String key = username.toLowerCase(Locale.ROOT);
            if (byUsername.containsKey(key)) {
                return null;
            }
            User user = new User(nextUserId++, key, displayName, bio);
            users.put(user.id, user);
            byUsername.put(key, user.id);
            return user;
        }

        User user(String username) {
            Integer id = byUsername.get(username.toLowerCase(Locale.ROOT).replace("@", ""));
            return id == null ? null : users.get(id);
        }

        void bumpAffinity(int fromId, int toId, int amount) {
            if (fromId == toId) {
                return;
            }
            String key = fromId + "->" + toId;
            affinity.put(key, affinity.getOrDefault(key, 0) + amount);
        }

        int affinityOf(int fromId, int toId) {
            return affinity.getOrDefault(fromId + "->" + toId, 0);
        }

        void notifyUser(int userId, String type, String text) {
            if (users.containsKey(userId)) {
                notifications.add(new Notification(userId, type, text));
            }
        }

        boolean follow(int fromId, int toId) {
            User from = users.get(fromId);
            User to = users.get(toId);
            if (from == null || to == null || fromId == toId || from.blocked.contains(toId)
                    || to.blocked.contains(fromId) || from.following.contains(toId)) {
                return false;
            }
            from.following.add(toId);
            to.followers.add(fromId);
            bumpAffinity(fromId, toId, 2);
            notifyUser(toId, "follow", "@" + from.username + " started following you");
            return true;
        }

        boolean unfollow(int fromId, int toId) {
            User from = users.get(fromId);
            User to = users.get(toId);
            if (from == null || to == null || !from.following.remove(toId)) {
                return false;
            }
            to.followers.remove(fromId);
            return true;
        }

        String filterProfanity(String text) {
            String cleaned = text;
            for (String bad : PROFANITY) {
                cleaned = cleaned.replaceAll("(?i)\\b" + bad + "\\b", "***");
            }
            return cleaned;
        }

        boolean containsProfanity(String text) {
            String lower = text.toLowerCase(Locale.ROOT);
            for (String bad : PROFANITY) {
                if (lower.matches(".*\\b" + bad + "\\b.*")) {
                    return true;
                }
            }
            return false;
        }

        Post createPost(int authorId, String rawText, double ageHours, int hourOfDay) {
            User author = users.get(authorId);
            if (author == null || rawText == null || rawText.isBlank()) {
                return null;
            }
            boolean flagged = containsProfanity(rawText);
            Post post = new Post(nextPostId++, authorId, filterProfanity(rawText.trim()),
                    nowHour - ageHours, hourOfDay);
            post.flagged = flagged;
            posts.put(post.id, post);
            if (flagged) {
                reports.add(new Report(post.id, 0, "automatic profanity filter"));
            }
            for (String mention : post.mentions()) {
                User target = user(mention);
                if (target != null && target.id != authorId) {
                    notifyUser(target.id, "mention",
                            "@" + author.username + " mentioned you in post " + post.id);
                    bumpAffinity(authorId, target.id, 1);
                }
            }
            return post;
        }

        boolean like(int userId, int postId) {
            Post post = posts.get(postId);
            if (post == null || post.removed || !post.likes.add(userId)) {
                return false;
            }
            bumpAffinity(userId, post.authorId, 1);
            if (post.authorId != userId) {
                notifyUser(post.authorId, "like",
                        "@" + users.get(userId).username + " liked your post " + postId);
            }
            return true;
        }

        boolean comment(int userId, int postId, String text) {
            Post post = posts.get(postId);
            if (post == null || post.removed || text == null || text.isBlank()) {
                return false;
            }
            post.comments.add(new Comment(userId, filterProfanity(text.trim())));
            bumpAffinity(userId, post.authorId, 2);
            if (post.authorId != userId) {
                notifyUser(post.authorId, "comment",
                        "@" + users.get(userId).username + " commented on your post " + postId);
            }
            return true;
        }

        boolean share(int userId, int postId) {
            Post post = posts.get(postId);
            if (post == null || post.removed) {
                return false;
            }
            post.shares++;
            bumpAffinity(userId, post.authorId, 2);
            if (post.authorId != userId) {
                notifyUser(post.authorId, "share",
                        "@" + users.get(userId).username + " shared your post " + postId);
            }
            return true;
        }

        ScoredPost score(int viewerId, Post post) {
            User viewer = users.get(viewerId);
            double ageHours = Math.max(0.0, nowHour - post.createdHour);
            ScoredPost scored = new ScoredPost();
            scored.post = post;
            scored.recency = 40.0 * Math.exp(-ageHours / 24.0);
            scored.engagementScore = Math.min(30.0, post.engagement() * 1.5);
            scored.affinityScore = Math.min(20.0, affinityOf(viewerId, post.authorId) * 2.0);
            scored.followedBoost = viewer.following.contains(post.authorId) ? 25.0 : 0.0;
            scored.total = scored.recency + scored.engagementScore + scored.affinityScore + scored.followedBoost;
            return scored;
        }

        List<ScoredPost> feed(int viewerId, int limit) {
            User viewer = users.get(viewerId);
            List<ScoredPost> ranked = new ArrayList<>();
            for (Post post : posts.values()) {
                if (post.removed || post.authorId == viewerId
                        || viewer.blocked.contains(post.authorId)
                        || viewer.muted.contains(post.authorId)
                        || users.get(post.authorId).blocked.contains(viewerId)) {
                    continue;
                }
                ranked.add(score(viewerId, post));
            }
            ranked.sort(Comparator.comparingDouble((ScoredPost s) -> s.total).reversed()
                    .thenComparingInt(s -> s.post.id));
            return ranked.subList(0, Math.min(limit, ranked.size()));
        }

        List<ScoredPost> explore(int viewerId, int limit) {
            List<ScoredPost> all = feed(viewerId, Integer.MAX_VALUE);
            all.sort(Comparator.comparingDouble((ScoredPost s) -> s.engagementScore + s.recency).reversed()
                    .thenComparingInt(s -> s.post.id));
            return all.subList(0, Math.min(limit, all.size()));
        }

        Map<Integer, Integer> graphDistances(int startId) {
            Map<Integer, Integer> distance = new HashMap<>();
            Queue<Integer> queue = new ArrayDeque<>();
            distance.put(startId, 0);
            queue.add(startId);
            while (!queue.isEmpty()) {
                int current = queue.remove();
                for (int next : users.get(current).following) {
                    if (!distance.containsKey(next)) {
                        distance.put(next, distance.get(current) + 1);
                        queue.add(next);
                    }
                }
            }
            return distance;
        }

        List<Suggestion> suggestions(int viewerId, int limit) {
            User viewer = users.get(viewerId);
            Map<Integer, Integer> distances = graphDistances(viewerId);
            List<Suggestion> result = new ArrayList<>();
            for (User candidate : users.values()) {
                if (candidate.id == viewerId || viewer.following.contains(candidate.id)
                        || viewer.blocked.contains(candidate.id)
                        || candidate.blocked.contains(viewerId)) {
                    continue;
                }
                int mutual = 0;
                for (int followed : viewer.following) {
                    if (candidate.followers.contains(followed)) {
                        mutual++;
                    }
                }
                Suggestion suggestion = new Suggestion();
                suggestion.user = candidate;
                suggestion.mutual = mutual;
                suggestion.distance = distances.getOrDefault(candidate.id, 99);
                result.add(suggestion);
            }
            result.sort(Comparator.comparingInt((Suggestion s) -> s.mutual).reversed()
                    .thenComparingInt(s -> s.distance)
                    .thenComparingInt(s -> s.user.id));
            return result.subList(0, Math.min(limit, result.size()));
        }

        List<Map.Entry<String, Integer>> trendingHashtags(int limit) {
            Map<String, Integer> counts = new HashMap<>();
            for (Post post : posts.values()) {
                if (post.removed || nowHour - post.createdHour > 72.0) {
                    continue;
                }
                for (String tag : new HashSet<>(post.hashtags())) {
                    counts.merge(tag, 1 + post.engagement() / 10, Integer::sum);
                }
            }
            List<Map.Entry<String, Integer>> ranked = new ArrayList<>(counts.entrySet());
            ranked.sort(Map.Entry.<String, Integer>comparingByValue().reversed()
                    .thenComparing(Map.Entry.comparingByKey()));
            return ranked.subList(0, Math.min(limit, ranked.size()));
        }

        void addStory(int userId, String text, double hoursUntilExpiry) {
            stories.add(new Story(userId, filterProfanity(text), nowHour + hoursUntilExpiry));
        }

        List<Story> activeStories(int viewerId) {
            User viewer = users.get(viewerId);
            List<Story> active = new ArrayList<>();
            for (Story story : stories) {
                if (story.expiresHour > nowHour && !viewer.blocked.contains(story.userId)
                        && !viewer.muted.contains(story.userId)) {
                    active.add(story);
                }
            }
            return active;
        }

        boolean sendMessage(int fromId, int toId, String text) {
            User from = users.get(fromId);
            User to = users.get(toId);
            if (from == null || to == null || text == null || text.isBlank()
                    || to.blocked.contains(fromId) || from.blocked.contains(toId)) {
                return false;
            }
            messages.add(new Message(fromId, toId, filterProfanity(text.trim())));
            bumpAffinity(fromId, toId, 1);
            notifyUser(toId, "message", "@" + from.username + " sent you a message");
            return true;
        }

        List<User> searchUsers(String query) {
            String needle = query.toLowerCase(Locale.ROOT);
            List<User> found = new ArrayList<>();
            for (User user : users.values()) {
                if (user.username.contains(needle)
                        || user.displayName.toLowerCase(Locale.ROOT).contains(needle)
                        || user.bio.toLowerCase(Locale.ROOT).contains(needle)) {
                    found.add(user);
                }
            }
            return found;
        }

        List<Post> searchPosts(String query) {
            String needle = query.toLowerCase(Locale.ROOT).replace("#", "");
            List<Post> found = new ArrayList<>();
            for (Post post : posts.values()) {
                if (!post.removed && (post.text.toLowerCase(Locale.ROOT).contains(needle)
                        || post.hashtags().contains(needle))) {
                    found.add(post);
                }
            }
            return found;
        }

        boolean reportPost(int reporterId, int postId, String reason) {
            Post post = posts.get(postId);
            if (post == null || post.removed) {
                return false;
            }
            reports.add(new Report(postId, reporterId, reason));
            return true;
        }

        int moderate(int postId, boolean remove) {
            int updated = 0;
            for (Report report : reports) {
                if (report.postId == postId && report.status.equals("OPEN")) {
                    report.status = remove ? "REMOVED" : "APPROVED";
                    updated++;
                }
            }
            if (remove && posts.containsKey(postId)) {
                posts.get(postId).removed = true;
            }
            return updated;
        }

        double engagementRate(int userId) {
            User user = users.get(userId);
            int ownPosts = 0;
            int total = 0;
            for (Post post : posts.values()) {
                if (post.authorId == userId && !post.removed) {
                    ownPosts++;
                    total += post.likes.size() + post.comments.size() + post.shares;
                }
            }
            if (ownPosts == 0 || user.followers.isEmpty()) {
                return 0.0;
            }
            return 100.0 * total / (ownPosts * (double) user.followers.size());
        }

        List<Post> topPosts(int limit) {
            List<Post> ranked = new ArrayList<>();
            for (Post post : posts.values()) {
                if (!post.removed) {
                    ranked.add(post);
                }
            }
            ranked.sort(Comparator.comparingInt(Post::engagement).reversed()
                    .thenComparingInt(p -> p.id));
            return ranked.subList(0, Math.min(limit, ranked.size()));
        }

        Map<Integer, Integer> activeHours() {
            Map<Integer, Integer> hours = new TreeMap<>();
            for (Post post : posts.values()) {
                if (!post.removed) {
                    hours.merge(post.hourOfDay, 1, Integer::sum);
                }
            }
            return hours;
        }

        String esc(String text) {
            return text.replace("\\", "\\\\").replace("|", "\\p").replace("\n", " ");
        }

        String unesc(String text) {
            return text.replace("\\p", "|").replace("\\\\", "\\");
        }

        String joinIds(Set<Integer> ids) {
            StringBuilder builder = new StringBuilder();
            for (int id : ids) {
                if (builder.length() > 0) {
                    builder.append(",");
                }
                builder.append(id);
            }
            return builder.toString();
        }

        void parseIds(String text, Set<Integer> target) {
            target.clear();
            if (text == null || text.isBlank()) {
                return;
            }
            for (String part : text.split(",")) {
                target.add(Integer.parseInt(part.trim()));
            }
        }

        void save(Path file) throws IOException {
            try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                writer.write("VERSION|1|" + nowHour + "|" + nextUserId + "|" + nextPostId);
                writer.newLine();
                for (User user : users.values()) {
                    StringBuilder growth = new StringBuilder();
                    for (int i = 0; i < user.followerGrowth.length; i++) {
                        if (i > 0) {
                            growth.append(",");
                        }
                        growth.append(user.followerGrowth[i]);
                    }
                    writer.write("USER|" + user.id + "|" + esc(user.username) + "|" + esc(user.displayName)
                            + "|" + esc(user.bio) + "|" + joinIds(user.following) + "|" + joinIds(user.blocked)
                            + "|" + joinIds(user.muted) + "|" + growth);
                    writer.newLine();
                }
                for (Post post : posts.values()) {
                    writer.write("POST|" + post.id + "|" + post.authorId + "|" + post.createdHour + "|"
                            + post.hourOfDay + "|" + post.shares + "|" + post.removed + "|" + post.flagged
                            + "|" + joinIds(post.likes) + "|" + esc(post.text));
                    writer.newLine();
                    for (Comment comment : post.comments) {
                        writer.write("COMMENT|" + post.id + "|" + comment.userId + "|" + esc(comment.text));
                        writer.newLine();
                    }
                }
                for (Story story : stories) {
                    writer.write("STORY|" + story.userId + "|" + story.expiresHour + "|" + esc(story.text));
                    writer.newLine();
                }
                for (Message message : messages) {
                    writer.write("MESSAGE|" + message.fromId + "|" + message.toId + "|" + esc(message.text));
                    writer.newLine();
                }
                for (Notification note : notifications) {
                    writer.write("NOTIFY|" + note.userId + "|" + esc(note.type) + "|" + note.read
                            + "|" + esc(note.text));
                    writer.newLine();
                }
                for (Report report : reports) {
                    writer.write("REPORT|" + report.postId + "|" + report.reporterId + "|" + report.status
                            + "|" + esc(report.reason));
                    writer.newLine();
                }
                for (Map.Entry<String, Integer> entry : affinity.entrySet()) {
                    writer.write("AFFINITY|" + entry.getKey() + "|" + entry.getValue());
                    writer.newLine();
                }
            }
        }

        static SocialNetwork load(Path file) throws IOException {
            SocialNetwork net = new SocialNetwork();
            try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] parts = line.split("\\|", -1);
                    switch (parts[0]) {
                        case "VERSION" -> {
                            net.nowHour = Double.parseDouble(parts[2]);
                            net.nextUserId = Integer.parseInt(parts[3]);
                            net.nextPostId = Integer.parseInt(parts[4]);
                        }
                        case "USER" -> {
                            User user = new User(Integer.parseInt(parts[1]), net.unesc(parts[2]),
                                    net.unesc(parts[3]), net.unesc(parts[4]));
                            net.parseIds(parts[5], user.following);
                            net.parseIds(parts[6], user.blocked);
                            net.parseIds(parts[7], user.muted);
                            String[] growth = parts[8].split(",");
                            for (int i = 0; i < Math.min(growth.length, user.followerGrowth.length); i++) {
                                user.followerGrowth[i] = Integer.parseInt(growth[i]);
                            }
                            net.users.put(user.id, user);
                            net.byUsername.put(user.username, user.id);
                        }
                        case "POST" -> {
                            Post post = new Post(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]),
                                    net.unesc(parts[9]), Double.parseDouble(parts[3]),
                                    Integer.parseInt(parts[4]));
                            post.shares = Integer.parseInt(parts[5]);
                            post.removed = Boolean.parseBoolean(parts[6]);
                            post.flagged = Boolean.parseBoolean(parts[7]);
                            net.parseIds(parts[8], post.likes);
                            net.posts.put(post.id, post);
                        }
                        case "COMMENT" -> {
                            Post post = net.posts.get(Integer.parseInt(parts[1]));
                            if (post != null) {
                                post.comments.add(new Comment(Integer.parseInt(parts[2]), net.unesc(parts[3])));
                            }
                        }
                        case "STORY" -> net.stories.add(new Story(Integer.parseInt(parts[1]),
                                net.unesc(parts[3]), Double.parseDouble(parts[2])));
                        case "MESSAGE" -> net.messages.add(new Message(Integer.parseInt(parts[1]),
                                Integer.parseInt(parts[2]), net.unesc(parts[3])));
                        case "NOTIFY" -> {
                            Notification note = new Notification(Integer.parseInt(parts[1]),
                                    net.unesc(parts[2]), net.unesc(parts[4]));
                            note.read = Boolean.parseBoolean(parts[3]);
                            net.notifications.add(note);
                        }
                        case "REPORT" -> {
                            Report report = new Report(Integer.parseInt(parts[1]),
                                    Integer.parseInt(parts[2]), net.unesc(parts[4]));
                            report.status = parts[3];
                            net.reports.add(report);
                        }
                        case "AFFINITY" -> net.affinity.put(parts[1], Integer.parseInt(parts[2]));
                        default -> {
                        }
                    }
                }
            }
            for (User user : net.users.values()) {
                for (int followed : user.following) {
                    User target = net.users.get(followed);
                    if (target != null) {
                        target.followers.add(user.id);
                    }
                }
            }
            return net;
        }
    }

    static SocialNetwork seed() {
        SocialNetwork net = new SocialNetwork();
        String[][] people = {
                {"prince", "Prince Shah", "Building twelve Java projects in public"},
                {"asha", "Asha Verma", "Backend engineer, sockets and threads"},
                {"rohan", "Rohan Mehta", "Frontend and Three.js visualizations"},
                {"meera", "Meera Nair", "Data structures and algorithms"},
                {"karan", "Karan Singh", "Android and Kotlin learner"},
                {"priya", "Priya Sharma", "Machine learning enthusiast"},
                {"arjun", "Arjun Patel", "Competitive programmer"},
                {"sneha", "Sneha Reddy", "UI designer who codes"},
                {"vikram", "Vikram Rao", "Systems and databases"},
                {"isha", "Isha Kapoor", "Open source contributor"}
        };
        for (String[] person : people) {
            net.addUser(person[0], person[1], person[2]);
        }
        int[][] follows = {
                {1, 2}, {1, 3}, {1, 4}, {1, 6}, {2, 1}, {2, 4}, {2, 9}, {3, 1}, {3, 8},
                {4, 1}, {4, 7}, {5, 1}, {5, 4}, {6, 1}, {6, 9}, {7, 4}, {7, 2},
                {8, 3}, {8, 10}, {9, 2}, {9, 6}, {10, 8}, {10, 1}, {10, 6}
        };
        for (int[] edge : follows) {
            net.follow(edge[0], edge[1]);
        }
        net.notifications.clear();
        int[][] growth = {
                {2, 3, 3, 4, 4, 5, 5}, {1, 2, 2, 2, 3, 3, 3}, {0, 1, 1, 1, 2, 2, 2},
                {1, 1, 2, 2, 3, 3, 3}, {0, 0, 1, 1, 1, 1, 1}, {0, 1, 1, 2, 2, 3, 3},
                {0, 0, 0, 1, 1, 1, 1}, {0, 1, 1, 1, 2, 2, 2}, {0, 0, 1, 1, 1, 2, 2},
                {0, 0, 0, 0, 1, 1, 1}
        };
        for (int i = 0; i < growth.length; i++) {
            net.users.get(i + 1).followerGrowth = growth[i];
        }
        Post p1 = net.createPost(2, "Shipped a thread pool chat server today. Sockets finally feel natural. #java #buildinpublic", 2, 10);
        Post p2 = net.createPost(3, "The 3D ranking pillars now swing gently instead of spinning edge-on. Small motion, big readability. #threejs #java", 5, 14);
        Post p3 = net.createPost(4, "Hash tables in one line: trade memory for average O(1) lookup. #algorithms #java", 9, 9);
        Post p4 = net.createPost(6, "Naive Bayes hit 91.7 percent held-out accuracy on our chatbot corpus. Confusion pairs are the interesting part. #machinelearning #nlp", 14, 19);
        Post p5 = net.createPost(9, "Dynamic pricing needs explained factors, not magic numbers. Demand, lead time, stay length, loyalty. #systems", 26, 11);
        Post p6 = net.createPost(8, "Rank badges on every demo so visitors see where each project sits in the ladder. #design #buildinpublic", 30, 16);
        Post p7 = net.createPost(7, "Graph BFS found my next follow suggestions through mutual connections. #algorithms", 48, 8);
        Post p8 = net.createPost(10, "First open source pull request merged. Review comments taught me more than the code. #opensource #java", 60, 20);
        Post p9 = net.createPost(5, "Kotlin coroutines versus Java threads, day three of notes. #android", 80, 13);
        Post p10 = net.createPost(1, "P12 finale in progress: feed ranking with recency decay, engagement, and affinity. Thanks @asha @rohan #java #buildinpublic", 1, 21);
        int[][] likes = {
                {1, p1.id}, {4, p1.id}, {7, p1.id}, {1, p2.id}, {8, p2.id}, {1, p3.id},
                {2, p3.id}, {7, p3.id}, {1, p4.id}, {9, p4.id}, {10, p4.id}, {2, p5.id},
                {3, p6.id}, {10, p6.id}, {4, p7.id}, {8, p8.id}, {1, p8.id}, {2, p10.id}, {3, p10.id}
        };
        for (int[] like : likes) {
            net.like(like[0], like[1]);
        }
        net.comment(1, p1.id, "The unique username handshake was the tricky part.");
        net.comment(4, p3.id, "Worst case still matters for interviews.");
        net.comment(1, p4.id, "Gibberish fallback saved us from false confidence.");
        net.comment(3, p10.id, "Graph view for the demo, obviously.");
        net.share(1, p4.id);
        net.share(8, p2.id);
        net.addStory(2, "Deploying the chat demo", 20);
        net.addStory(8, "New badge sketches", 12);
        net.addStory(5, "Expired story from yesterday", -2);
        net.sendMessage(2, 1, "P12 feed ranking weights look sensible.");
        net.sendMessage(3, 1, "I can add the social graph visualization.");
        net.notifications.removeIf(note -> !note.type.equals("mention") && !note.type.equals("message"));
        return net;
    }

    static String readLine(Scanner scanner, String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            return null;
        }
        return scanner.nextLine().trim();
    }

    static Integer readInt(Scanner scanner, String prompt) {
        String line = readLine(scanner, prompt);
        if (line == null) {
            return null;
        }
        try {
            return Integer.parseInt(line);
        } catch (NumberFormatException ex) {
            System.out.println("Please enter a whole number.");
            return -1;
        }
    }

    static void printPost(SocialNetwork net, Post post) {
        User author = net.users.get(post.authorId);
        double age = Math.max(0, net.nowHour - post.createdHour);
        System.out.printf(Locale.ROOT, "[%d] @%s (%s) %.0fh ago%n  %s%n  likes %d comments %d shares %d%n",
                post.id, author.username, author.displayName, age, post.text,
                post.likes.size(), post.comments.size(), post.shares);
        for (Comment comment : post.comments) {
            System.out.println("    @" + net.users.get(comment.userId).username + ": " + comment.text);
        }
    }

    static void printProfile(SocialNetwork net, User user) {
        System.out.println("@" + user.username + " " + user.displayName);
        System.out.println("  " + user.bio);
        System.out.println("  followers " + user.followers.size() + " following " + user.following.size());
        for (Post post : net.posts.values()) {
            if (post.authorId == user.id && !post.removed) {
                printPost(net, post);
            }
        }
    }

    static void runConsole() {
        SocialNetwork net;
        Path dataFile = Path.of("social-data.csv");
        try {
            if (Files.exists(dataFile)) {
                net = SocialNetwork.load(dataFile);
                System.out.println("Loaded saved community from social-data.csv");
            } else {
                net = seed();
            }
        } catch (IOException ex) {
            System.out.println("Could not load social-data.csv, starting with seeded community.");
            net = seed();
        }
        Scanner scanner = new Scanner(System.in);
        int currentId = 1;
        System.out.println("P12 Social Media App");
        System.out.println("Java core logic with a React demo frontend. No Spring Boot, database server, or live network claim.");
        System.out.println("Acting as @" + net.users.get(currentId).username);
        while (true) {
            System.out.println();
            System.out.println("1 Timeline  2 Explore and trending  3 Compose post  4 Like/comment/share");
            System.out.println("5 Follow/unfollow  6 Suggestions  7 Profile/search  8 Notifications");
            System.out.println("9 Messages  10 Stories  11 Block/mute/report/moderate  12 Analytics");
            System.out.println("13 Switch user  14 Save  0 Exit");
            Integer choice = readInt(scanner, "Choice: ");
            if (choice == null) {
                System.out.println("Input closed. Exiting.");
                return;
            }
            switch (choice) {
                case 0 -> {
                    System.out.println("Goodbye.");
                    return;
                }
                case 1 -> {
                    for (ScoredPost scored : net.feed(currentId, 10)) {
                        printPost(net, scored.post);
                        System.out.println("  " + scored.explain());
                    }
                }
                case 2 -> {
                    System.out.println("Trending hashtags:");
                    for (Map.Entry<String, Integer> entry : net.trendingHashtags(8)) {
                        System.out.println("  #" + entry.getKey() + " weight " + entry.getValue());
                    }
                    for (ScoredPost scored : net.explore(currentId, 8)) {
                        printPost(net, scored.post);
                    }
                }
                case 3 -> {
                    String text = readLine(scanner, "Post text with #hashtags and @mentions: ");
                    if (text == null) {
                        System.out.println("Input closed. Exiting.");
                        return;
                    }
                    Post post = net.createPost(currentId, text, 0, 12);
                    System.out.println(post == null ? "Post cannot be empty."
                            : "Posted as [" + post.id + "]" + (post.flagged ? " and flagged for moderation." : "."));
                }
                case 4 -> {
                    Integer postId = readInt(scanner, "Post id: ");
                    String action = readLine(scanner, "Action like/comment/share: ");
                    if (postId == null || action == null) {
                        System.out.println("Input closed. Exiting.");
                        return;
                    }
                    boolean done;
                    if (action.equalsIgnoreCase("like")) {
                        done = net.like(currentId, postId);
                    } else if (action.equalsIgnoreCase("share")) {
                        done = net.share(currentId, postId);
                    } else if (action.equalsIgnoreCase("comment")) {
                        String text = readLine(scanner, "Comment: ");
                        if (text == null) {
                            System.out.println("Input closed. Exiting.");
                            return;
                        }
                        done = net.comment(currentId, postId, text);
                    } else {
                        done = false;
                    }
                    System.out.println(done ? "Done." : "Could not complete that action.");
                }
                case 5 -> {
                    String username = readLine(scanner, "Username: ");
                    String action = readLine(scanner, "Action follow/unfollow: ");
                    if (username == null || action == null) {
                        System.out.println("Input closed. Exiting.");
                        return;
                    }
                    User target = net.user(username);
                    boolean done = target != null && (action.equalsIgnoreCase("follow")
                            ? net.follow(currentId, target.id) : net.unfollow(currentId, target.id));
                    System.out.println(done ? "Done." : "Could not complete that action.");
                }
                case 6 -> {
                    for (Suggestion suggestion : net.suggestions(currentId, 5)) {
                        System.out.println("  @" + suggestion.user.username + " " + suggestion.user.displayName
                                + " mutual " + suggestion.mutual + " graph distance "
                                + (suggestion.distance >= 99 ? "unreachable" : suggestion.distance));
                    }
                }
                case 7 -> {
                    String query = readLine(scanner, "Search users, posts, or #hashtag: ");
                    if (query == null) {
                        System.out.println("Input closed. Exiting.");
                        return;
                    }
                    User exact = net.user(query);
                    if (exact != null) {
                        printProfile(net, exact);
                    }
                    for (User found : net.searchUsers(query)) {
                        System.out.println("  user @" + found.username + " " + found.displayName);
                    }
                    for (Post found : net.searchPosts(query)) {
                        printPost(net, found);
                    }
                }
                case 8 -> {
                    int shown = 0;
                    for (Notification note : net.notifications) {
                        if (note.userId == currentId) {
                            System.out.println("  [" + note.type + "] " + note.text + (note.read ? "" : " (new)"));
                            note.read = true;
                            shown++;
                        }
                    }
                    if (shown == 0) {
                        System.out.println("  No notifications.");
                    }
                }
                case 9 -> {
                    for (Message message : net.messages) {
                        if (message.fromId == currentId || message.toId == currentId) {
                            System.out.println("  @" + net.users.get(message.fromId).username + " -> @"
                                    + net.users.get(message.toId).username + ": " + message.text);
                        }
                    }
                    String username = readLine(scanner, "Send to username, blank to skip: ");
                    if (username == null) {
                        System.out.println("Input closed. Exiting.");
                        return;
                    }
                    if (!username.isBlank()) {
                        String text = readLine(scanner, "Message: ");
                        if (text == null) {
                            System.out.println("Input closed. Exiting.");
                            return;
                        }
                        User target = net.user(username);
                        System.out.println(target != null && net.sendMessage(currentId, target.id, text)
                                ? "Message sent." : "Message blocked or user not found.");
                    }
                }
                case 10 -> {
                    for (Story story : net.activeStories(currentId)) {
                        System.out.println("  @" + net.users.get(story.userId).username + ": " + story.text
                                + " expires in " + String.format(Locale.ROOT, "%.0f", story.expiresHour - net.nowHour) + "h");
                    }
                    String text = readLine(scanner, "New story text, blank to skip: ");
                    if (text == null) {
                        System.out.println("Input closed. Exiting.");
                        return;
                    }
                    if (!text.isBlank()) {
                        net.addStory(currentId, text, 24);
                        System.out.println("Story posted for 24 hours.");
                    }
                }
                case 11 -> {
                    String action = readLine(scanner, "Action block/mute/report/moderate: ");
                    if (action == null) {
                        System.out.println("Input closed. Exiting.");
                        return;
                    }
                    if (action.equalsIgnoreCase("block") || action.equalsIgnoreCase("mute")) {
                        String username = readLine(scanner, "Username: ");
                        if (username == null) {
                            System.out.println("Input closed. Exiting.");
                            return;
                        }
                        User target = net.user(username);
                        if (target == null) {
                            System.out.println("User not found.");
                        } else if (action.equalsIgnoreCase("block")) {
                            net.users.get(currentId).blocked.add(target.id);
                            System.out.println("Blocked @" + target.username + ". Their posts and messages are hidden.");
                        } else {
                            net.users.get(currentId).muted.add(target.id);
                            System.out.println("Muted @" + target.username + ".");
                        }
                    } else if (action.equalsIgnoreCase("report")) {
                        Integer postId = readInt(scanner, "Post id: ");
                        String reason = readLine(scanner, "Reason: ");
                        if (postId == null || reason == null) {
                            System.out.println("Input closed. Exiting.");
                            return;
                        }
                        System.out.println(net.reportPost(currentId, postId, reason)
                                ? "Report queued for moderation." : "Post not found.");
                    } else if (action.equalsIgnoreCase("moderate")) {
                        for (Report report : net.reports) {
                            System.out.println("  post " + report.postId + " status " + report.status
                                    + " reason " + report.reason);
                        }
                        Integer postId = readInt(scanner, "Post id to moderate: ");
                        String decision = readLine(scanner, "Decision remove/approve: ");
                        if (postId == null || decision == null) {
                            System.out.println("Input closed. Exiting.");
                            return;
                        }
                        int updated = net.moderate(postId, decision.equalsIgnoreCase("remove"));
                        System.out.println("Updated " + updated + " report(s).");
                    } else {
                        System.out.println("Unknown action.");
                    }
                }
                case 12 -> {
                    User me = net.users.get(currentId);
                    System.out.printf(Locale.ROOT, "Engagement rate for @%s: %.2f%%%n",
                            me.username, net.engagementRate(currentId));
                    System.out.print("Follower growth last 7 days:");
                    for (int value : me.followerGrowth) {
                        System.out.print(" " + value);
                    }
                    System.out.println();
                    System.out.println("Top posts:");
                    for (Post post : net.topPosts(5)) {
                        System.out.println("  [" + post.id + "] engagement " + post.engagement()
                                + " @" + net.users.get(post.authorId).username + " " + post.text);
                    }
                    System.out.println("Active hours: " + net.activeHours());
                }
                case 13 -> {
                    for (User user : net.users.values()) {
                        System.out.println("  @" + user.username + " " + user.displayName);
                    }
                    String username = readLine(scanner, "Act as username: ");
                    if (username == null) {
                        System.out.println("Input closed. Exiting.");
                        return;
                    }
                    User target = net.user(username);
                    if (target == null) {
                        System.out.println("User not found.");
                    } else {
                        currentId = target.id;
                        System.out.println("Acting as @" + target.username);
                    }
                }
                case 14 -> {
                    try {
                        net.save(dataFile);
                        System.out.println("Saved community to social-data.csv");
                    } catch (IOException ex) {
                        System.out.println("Save failed: " + ex.getMessage());
                    }
                }
                default -> System.out.println("Choose a number from the menu.");
            }
        }
    }

    static int checks;
    static int failures;

    static void check(boolean condition, String label) {
        checks++;
        if (condition) {
            System.out.println("PASS " + label);
        } else {
            failures++;
            System.out.println("FAIL " + label);
        }
    }

    static void selftest() {
        SocialNetwork net = new SocialNetwork();
        User viewer = net.addUser("viewer", "Viewer", "test");
        User followed = net.addUser("followed", "Followed", "test");
        User stranger = net.addUser("stranger", "Stranger", "test");
        User quiet = net.addUser("quiet", "Quiet", "test");
        net.follow(viewer.id, followed.id);
        Post freshFollowed = net.createPost(followed.id, "fresh followed #java", 1, 10);
        Post oldViral = net.createPost(stranger.id, "old viral #java #trending", 24, 10);
        Post freshStranger = net.createPost(quiet.id, "fresh stranger", 1, 10);
        for (int i = 0; i < 5; i++) {
            User fan = net.addUser("fan" + i, "Fan " + i, "test");
            net.like(fan.id, oldViral.id);
            net.comment(fan.id, oldViral.id, "great");
            net.share(fan.id, oldViral.id);
        }
        List<ScoredPost> feed = net.feed(viewer.id, 10);
        check(feed.get(0).post.id == freshFollowed.id, "feed ranking puts fresh followed post first");
        check(feed.get(1).post.id == oldViral.id, "feed ranking puts old viral post second");
        check(feed.get(2).post.id == freshStranger.id, "feed ranking puts fresh stranger third");
        check(feed.get(0).explain().contains("followed boost 25.00"), "score explanation shows followed boost");
        check(net.trendingHashtags(1).get(0).getKey().equals("java"), "trending hashtag java first");

        SocialNetwork graph = new SocialNetwork();
        User a = graph.addUser("a", "A", "x");
        User b = graph.addUser("b", "B", "x");
        User c = graph.addUser("c", "C", "x");
        User d = graph.addUser("d", "D", "x");
        User e = graph.addUser("e", "E", "x");
        graph.follow(a.id, b.id);
        graph.follow(a.id, c.id);
        graph.follow(b.id, d.id);
        graph.follow(c.id, d.id);
        graph.follow(b.id, e.id);
        List<Suggestion> suggestions = graph.suggestions(a.id, 5);
        check(suggestions.get(0).user.id == d.id && suggestions.get(0).mutual == 2
                && suggestions.get(0).distance == 2, "suggestion mutual count and BFS distance");
        check(suggestions.get(1).user.id == e.id && suggestions.get(1).mutual == 1,
                "suggestion second by mutual count");

        int before = net.notifications.size();
        net.createPost(followed.id, "hello @viewer #java", 0, 11);
        check(net.notifications.size() == before + 1
                && net.notifications.get(net.notifications.size() - 1).type.equals("mention"),
                "mention generates notification");
        viewer.blocked.add(stranger.id);
        check(net.feed(viewer.id, 10).stream().noneMatch(s -> s.post.authorId == stranger.id),
                "blocked author hidden from feed");
        check(!net.sendMessage(stranger.id, viewer.id, "hi"), "blocked sender cannot message");
        net.addStory(followed.id, "live story", 5);
        net.addStory(followed.id, "dead story", -1);
        check(net.activeStories(viewer.id).size() == 1, "story expiry simulation");
        Post rude = net.createPost(quiet.id, "you stupid idiot", 0, 12);
        check(rude.flagged && rude.text.contains("***") && !rude.text.contains("stupid"),
                "profanity filter masks and flags");
        check(net.reports.stream().anyMatch(r -> r.postId == rude.id && r.status.equals("OPEN")),
                "flagged post enters moderation queue");
        net.moderate(rude.id, true);
        check(rude.removed, "moderation removal");

        try {
            Path temp = Files.createTempFile("social-selftest", ".csv");
            net.save(temp);
            SocialNetwork loaded = SocialNetwork.load(temp);
            check(loaded.users.size() == net.users.size() && loaded.posts.size() == net.posts.size()
                    && loaded.users.get(viewer.id).following.contains(followed.id)
                    && loaded.users.get(followed.id).followers.contains(viewer.id)
                    && loaded.notifications.size() == net.notifications.size(),
                    "persistence roundtrip users posts graph notifications");
            Files.deleteIfExists(temp);
        } catch (IOException ex) {
            check(false, "persistence roundtrip threw " + ex.getMessage());
        }
        SocialNetwork seeded = seed();
        check(seeded.users.size() == 10 && seeded.posts.size() == 10, "seeded community size");
        check(seeded.feed(1, 10).size() >= 5, "seeded feed populated");
        System.out.println("Selftest: " + (checks - failures) + "/" + checks + " checks passed");
        if (failures > 0) {
            System.exit(1);
        }
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("selftest")) {
            selftest();
            return;
        }
        runConsole();
    }
}
