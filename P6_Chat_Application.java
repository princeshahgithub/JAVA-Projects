// #6
import java.io.BufferedReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class P6_Chat_Application {
    private static final int DEFAULT_PORT = 12345;
    private static final String DEFAULT_HOST = "localhost";

    public static void main(String[] args) {
        if (args.length == 0) {
            runMenu();
            return;
        }
        String mode = args[0].toLowerCase();
        if (mode.equals("server")) {
            int port = args.length > 1 ? parsePort(args[1]) : DEFAULT_PORT;
            if (port < 0) {
                printUsage();
                return;
            }
            new ChatServer(port).start();
        } else if (mode.equals("client")) {
            String host = args.length > 1 ? args[1] : DEFAULT_HOST;
            int port = args.length > 2 ? parsePort(args[2]) : DEFAULT_PORT;
            if (port < 0) {
                printUsage();
                return;
            }
            new ChatClient(host, port).start();
        } else {
            printUsage();
        }
    }

    private static void runMenu() {
        BufferedReader console = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        System.out.println("P6 Chat Application");
        System.out.println("1. Start server on port " + DEFAULT_PORT);
        System.out.println("2. Join chat as client on " + DEFAULT_HOST + ":" + DEFAULT_PORT);
        System.out.println("3. Exit");
        while (true) {
            System.out.print("Enter your choice: ");
            String line = readConsoleLine(console);
            if (line == null) {
                System.out.println("Input closed. Exiting.");
                return;
            }
            String choice = line.trim();
            if (choice.equals("1")) {
                new ChatServer(DEFAULT_PORT).start();
                return;
            }
            if (choice.equals("2")) {
                new ChatClient(DEFAULT_HOST, DEFAULT_PORT).start();
                return;
            }
            if (choice.equals("3")) {
                System.out.println("Goodbye.");
                return;
            }
            System.out.println("Invalid choice. Enter 1, 2, or 3.");
        }
    }

    private static String readConsoleLine(BufferedReader console) {
        try {
            return console.readLine();
        } catch (IOException e) {
            return null;
        }
    }

    private static int parsePort(String text) {
        try {
            int port = Integer.parseInt(text.trim());
            if (port < 1 || port > 65535) {
                System.out.println("Port must be between 1 and 65535.");
                return -1;
            }
            return port;
        } catch (NumberFormatException e) {
            System.out.println("Port must be a number between 1 and 65535.");
            return -1;
        }
    }

    private static void printUsage() {
        System.out.println("Usage:");
        System.out.println("  java P6_Chat_Application server [port]");
        System.out.println("  java P6_Chat_Application client [host] [port]");
        System.out.println("  java P6_Chat_Application");
    }

    static final class UserManager {
        private static final ConcurrentHashMap<String, PrintWriter> USERS = new ConcurrentHashMap<>();

        private UserManager() {
        }

        static boolean addUser(String username, PrintWriter out) {
            return USERS.putIfAbsent(username, out) == null;
        }

        static void removeUser(String username) {
            if (username != null) {
                USERS.remove(username);
            }
        }

        static boolean userExists(String username) {
            return USERS.containsKey(username);
        }

        static boolean sendMessageTo(String username, String message) {
            PrintWriter out = USERS.get(username);
            if (out == null) {
                return false;
            }
            out.println(message);
            return true;
        }

        static void broadcast(String message) {
            for (PrintWriter out : USERS.values()) {
                out.println(message);
            }
        }

        static List<String> userNames() {
            List<String> names = new ArrayList<>(USERS.keySet());
            Collections.sort(names);
            return names;
        }

        static int userCount() {
            return USERS.size();
        }
    }

    static final class ChatLog {
        private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
        private static final Path LOG_FILE = Path.of("logs", "chat_log.txt");
        private static boolean loggingFailed;

        private ChatLog() {
        }

        static synchronized void log(String message) {
            String stamped = "[" + LocalTime.now().format(TIME_FORMAT) + "] " + message;
            System.out.println(stamped);
            if (loggingFailed) {
                return;
            }
            try {
                Files.createDirectories(LOG_FILE.getParent());
                try (FileWriter writer = new FileWriter(LOG_FILE.toFile(), StandardCharsets.UTF_8, true)) {
                    writer.write(stamped + System.lineSeparator());
                }
            } catch (IOException e) {
                loggingFailed = true;
                System.out.println("Chat file logging disabled: " + e.getMessage());
            }
        }
    }

    static final class ChatServer {
        private final int port;
        private final ExecutorService pool = Executors.newFixedThreadPool(50);

        ChatServer(int port) {
            this.port = port;
        }

        void start() {
            System.out.println("Chat server starting on port " + port + ". Press Ctrl+C to stop.");
            try (ServerSocket serverSocket = new ServerSocket(port)) {
                ChatLog.log("Chat server started on port " + port + ".");
                while (true) {
                    Socket client = serverSocket.accept();
                    pool.execute(new ClientHandler(client));
                }
            } catch (IOException e) {
                System.out.println("Server error: " + e.getMessage());
            } finally {
                pool.shutdownNow();
            }
        }
    }

    static final class ClientHandler implements Runnable {
        private final Socket socket;
        private PrintWriter out;
        private String username;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            boolean joined = false;
            try {
                BufferedReader in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                if (!register(in)) {
                    return;
                }
                joined = true;
                out.println("NAME_ACCEPTED");
                out.println("[System] Welcome, " + username + ". Type /help for commands.");
                UserManager.broadcast("[System] " + username + " joined the chat.");
                ChatLog.log("[JOIN] " + username + " (" + UserManager.userCount() + " online)");
                String message;
                while ((message = in.readLine()) != null) {
                    if (!handleMessage(message.trim())) {
                        break;
                    }
                }
            } catch (IOException e) {
                if (username != null) {
                    ChatLog.log("Connection lost for " + username + ": " + e.getMessage());
                }
            } finally {
                if (joined) {
                    UserManager.removeUser(username);
                    UserManager.broadcast("[System] " + username + " left the chat.");
                    ChatLog.log("[LEAVE] " + username + " (" + UserManager.userCount() + " online)");
                }
                closeQuietly();
            }
        }

        private boolean register(BufferedReader in) throws IOException {
            while (true) {
                out.println("SUBMIT_NAME");
                String candidate = in.readLine();
                if (candidate == null) {
                    return false;
                }
                candidate = candidate.trim();
                if (!isValidUsername(candidate) || !UserManager.addUser(candidate, out)) {
                    out.println("INVALID_NAME");
                    continue;
                }
                username = candidate;
                return true;
            }
        }

        private boolean isValidUsername(String candidate) {
            if (candidate.isEmpty() || candidate.length() > 20) {
                return false;
            }
            for (int i = 0; i < candidate.length(); i++) {
                char c = candidate.charAt(i);
                if (!Character.isLetterOrDigit(c) && c != '_' && c != '-') {
                    return false;
                }
            }
            return true;
        }

        private boolean handleMessage(String message) {
            if (message.isEmpty()) {
                return true;
            }
            if (message.equals("/quit")) {
                out.println("[System] Goodbye, " + username + ".");
                return false;
            }
            if (message.equals("/help")) {
                out.println("[System] Commands: /pm <user> <message>, /users, /help, /quit");
                return true;
            }
            if (message.equals("/users")) {
                out.println("[System] Online (" + UserManager.userCount() + "): "
                        + String.join(", ", UserManager.userNames()));
                return true;
            }
            if (message.startsWith("/pm ")) {
                handlePrivateMessage(message);
                return true;
            }
            if (message.startsWith("/")) {
                out.println("[System] Unknown command. Type /help for commands.");
                return true;
            }
            ChatLog.log(username + ": " + message);
            UserManager.broadcast(username + ": " + message);
            return true;
        }

        private void handlePrivateMessage(String message) {
            String[] parts = message.split(" ", 3);
            if (parts.length < 3 || parts[2].isBlank()) {
                out.println("[System] Usage: /pm <user> <message>");
                return;
            }
            String target = parts[1];
            String text = parts[2].trim();
            if (target.equals(username)) {
                out.println("[System] You cannot send a private message to yourself.");
                return;
            }
            if (!UserManager.sendMessageTo(target, "[PM from " + username + "] " + text)) {
                out.println("[System] User " + target + " is not online.");
                return;
            }
            out.println("[PM to " + target + "] " + text);
            ChatLog.log("[PM] " + username + " -> " + target);
        }

        private void closeQuietly() {
            try {
                socket.close();
            } catch (IOException ignored) {
                return;
            }
        }
    }

    static final class ChatClient {
        private final String host;
        private final int port;

        ChatClient(String host, int port) {
            this.host = host;
            this.port = port;
        }

        void start() {
            BufferedReader console = new BufferedReader(
                    new InputStreamReader(System.in, StandardCharsets.UTF_8));
            try (Socket socket = new Socket(host, port)) {
                BufferedReader in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                if (!handshake(in, out, console)) {
                    return;
                }
                Thread reader = new Thread(() -> readServerMessages(in));
                reader.setDaemon(true);
                reader.start();
                sendConsoleMessages(out, console);
            } catch (IOException e) {
                System.out.println("Could not connect to " + host + ":" + port + " - " + e.getMessage());
                System.out.println("Start the server first: java P6_Chat_Application server");
            }
        }

        private boolean handshake(BufferedReader in, PrintWriter out, BufferedReader console)
                throws IOException {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.equals("SUBMIT_NAME")) {
                    System.out.print("Enter username: ");
                    String name = readConsoleLine(console);
                    if (name == null) {
                        System.out.println("Input closed. Exiting.");
                        return false;
                    }
                    out.println(name.trim());
                } else if (line.equals("INVALID_NAME")) {
                    System.out.println("That username is invalid or already taken. Try another.");
                } else if (line.equals("NAME_ACCEPTED")) {
                    return true;
                } else {
                    System.out.println(line);
                }
            }
            System.out.println("Server closed the connection.");
            return false;
        }

        private void readServerMessages(BufferedReader in) {
            try {
                String line;
                while ((line = in.readLine()) != null) {
                    System.out.println(line);
                }
            } catch (IOException e) {
                System.out.println("Connection to server lost.");
            }
        }

        private void sendConsoleMessages(PrintWriter out, BufferedReader console) {
            String line;
            while ((line = readConsoleLine(console)) != null) {
                out.println(line);
                if (line.trim().equals("/quit")) {
                    return;
                }
            }
            out.println("/quit");
        }
    }
}
