// #1
import java.util.ArrayList;
import java.util.Scanner;

public class P1_To_Do_List {
    private static String readLine(Scanner scanner) {
        if (!scanner.hasNextLine()) {
            return null;
        }
        return scanner.nextLine();
    }

    private static Integer readChoice(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = readLine(scanner);
            if (line == null) {
                return null;
            }
            try {
                return Integer.parseInt(line.trim());
            } catch (NumberFormatException e) {
                System.out.println("Invalid input! Please enter a number.");
            }
        }
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        ArrayList<String> tasks = new ArrayList<>();
        boolean running = true;

        while (running) {
            System.out.println("\n===== To-Do List Application =====");
            System.out.println("1. Add Task");
            System.out.println("2. View Tasks");
            System.out.println("3. Remove Task");
            System.out.println("4. Update Task");
            System.out.println("5. Exit");
            Integer choice = readChoice(scanner, "Enter your choice: ");
            if (choice == null) {
                System.out.println("\nInput closed. Exiting... Thank you for using the To-Do List!");
                break;
            }

            switch (choice) {
                case 1: {
                    System.out.print("Enter task: ");
                    String task = readLine(scanner);
                    if (task == null) {
                        System.out.println("\nInput closed. Exiting... Thank you for using the To-Do List!");
                        running = false;
                    } else if (task.trim().isEmpty()) {
                        System.out.println("Task cannot be empty!");
                    } else {
                        tasks.add(task.trim());
                        System.out.println("Task added successfully!");
                    }
                    break;
                }
                case 2: {
                    System.out.println("\nYour To-Do List:");
                    if (tasks.isEmpty()) {
                        System.out.println("No tasks found!");
                    } else {
                        for (int i = 0; i < tasks.size(); i++) {
                            System.out.println((i + 1) + ". " + tasks.get(i));
                        }
                    }
                    break;
                }
                case 3: {
                    Integer number = readChoice(scanner, "Enter task number to remove: ");
                    if (number == null) {
                        System.out.println("\nInput closed. Exiting... Thank you for using the To-Do List!");
                        running = false;
                    } else if (number >= 1 && number <= tasks.size()) {
                        tasks.remove(number - 1);
                        System.out.println("Task removed successfully!");
                    } else {
                        System.out.println("Invalid task number!");
                    }
                    break;
                }
                case 4: {
                    Integer number = readChoice(scanner, "Enter task number to update: ");
                    if (number == null) {
                        System.out.println("\nInput closed. Exiting... Thank you for using the To-Do List!");
                        running = false;
                    } else if (number >= 1 && number <= tasks.size()) {
                        System.out.print("Enter new task description: ");
                        String updated = readLine(scanner);
                        if (updated == null) {
                            System.out.println("\nInput closed. Exiting... Thank you for using the To-Do List!");
                            running = false;
                        } else if (updated.trim().isEmpty()) {
                            System.out.println("Task cannot be empty!");
                        } else {
                            tasks.set(number - 1, updated.trim());
                            System.out.println("Task updated successfully!");
                        }
                    } else {
                        System.out.println("Invalid task number!");
                    }
                    break;
                }
                case 5: {
                    System.out.println("Exiting... Thank you for using the To-Do List!");
                    running = false;
                    break;
                }
                default: {
                    System.out.println("Invalid choice! Please try again.");
                    break;
                }
            }
        }

        scanner.close();
    }
}
