// #3
import java.util.Scanner;

public class P3_Temperature_Converter {
    private static String readLine(Scanner scanner) {
        if (!scanner.hasNextLine()) {
            return null;
        }
        return scanner.nextLine();
    }

    private static double minimumFor(int choice) {
        if (choice == 1 || choice == 2) {
            return -273.15;
        }
        if (choice == 3 || choice == 4) {
            return -459.67;
        }
        return 0.0;
    }

    private static String sourceUnitFor(int choice) {
        if (choice == 1 || choice == 2) {
            return "Celsius";
        }
        if (choice == 3 || choice == 4) {
            return "Fahrenheit";
        }
        return "Kelvin";
    }

    private static double convert(int choice, double temp) {
        switch (choice) {
            case 1:
                return (temp * 9 / 5) + 32;
            case 2:
                return temp + 273.15;
            case 3:
                return (temp - 32) * 5 / 9;
            case 4:
                return (temp - 32) * 5 / 9 + 273.15;
            case 5:
                return temp - 273.15;
            default:
                return (temp - 273.15) * 9 / 5 + 32;
        }
    }

    private static String targetSymbolFor(int choice) {
        if (choice == 1 || choice == 6) {
            return "°F";
        }
        if (choice == 2 || choice == 4) {
            return "K";
        }
        return "°C";
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        while (running) {
            System.out.println("\nTemperature Converter");
            System.out.println("1. Celsius to Fahrenheit");
            System.out.println("2. Celsius to Kelvin");
            System.out.println("3. Fahrenheit to Celsius");
            System.out.println("4. Fahrenheit to Kelvin");
            System.out.println("5. Kelvin to Celsius");
            System.out.println("6. Kelvin to Fahrenheit");
            System.out.println("7. Exit");
            System.out.print("Enter your choice: ");
            String choiceLine = readLine(scanner);
            if (choiceLine == null) {
                System.out.println("\nInput closed. Exiting... Thank you for using the Temperature Converter.");
                break;
            }
            int choice;
            try {
                choice = Integer.parseInt(choiceLine.trim());
            } catch (NumberFormatException e) {
                System.out.println("Invalid input! Please enter a number between 1 and 7.");
                continue;
            }

            if (choice == 7) {
                System.out.println("Exiting... Thank you for using the Temperature Converter.");
                running = false;
            } else if (choice >= 1 && choice <= 6) {
                System.out.print("Enter temperature value: ");
                String tempLine = readLine(scanner);
                if (tempLine == null) {
                    System.out.println("\nInput closed. Exiting... Thank you for using the Temperature Converter.");
                    break;
                }
                double temp;
                try {
                    temp = Double.parseDouble(tempLine.trim());
                } catch (NumberFormatException e) {
                    System.out.println("Invalid input! Please enter a numeric temperature value.");
                    continue;
                }
                if (!Double.isFinite(temp)) {
                    System.out.println("Invalid input! Please enter a finite temperature value.");
                } else if (temp < minimumFor(choice)) {
                    System.out.printf("Invalid temperature! %s cannot go below %.2f (absolute zero).%n",
                            sourceUnitFor(choice), minimumFor(choice));
                } else {
                    System.out.printf("Converted Temperature: %.2f %s%n",
                            convert(choice, temp), targetSymbolFor(choice));
                }
            } else {
                System.out.println("Invalid choice! Please try again.");
            }
        }

        scanner.close();
    }
}
