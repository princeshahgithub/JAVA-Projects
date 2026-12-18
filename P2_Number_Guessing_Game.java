// #2
import java.util.Random;
import java.util.Scanner;

public class P2_Number_Guessing_Game {
    private static String readLine(Scanner scanner) {
        if (!scanner.hasNextLine()) {
            return null;
        }
        return scanner.nextLine();
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        Random random = new Random();
        boolean playAgain = true;

        while (playAgain) {
            int randomNumber = random.nextInt(100) + 1;
            int attempts = 0;
            boolean guessed = false;
            boolean inputClosed = false;

            System.out.println("\nWelcome to the Number Guessing Game!");
            System.out.println("I have chosen a number between 1 and 100. Try to guess it!");

            while (!guessed) {
                System.out.print("Enter your guess: ");
                String line = readLine(scanner);
                if (line == null) {
                    inputClosed = true;
                    break;
                }
                int guess;
                try {
                    guess = Integer.parseInt(line.trim());
                } catch (NumberFormatException e) {
                    System.out.println("Invalid input! Please enter a whole number between 1 and 100.");
                    continue;
                }
                if (guess < 1 || guess > 100) {
                    System.out.println("Out of range! Please guess a number between 1 and 100.");
                    continue;
                }
                attempts++;
                if (guess < randomNumber) {
                    System.out.println("Too low! Try again.");
                } else if (guess > randomNumber) {
                    System.out.println("Too high! Try again.");
                } else {
                    guessed = true;
                }
            }

            if (inputClosed) {
                System.out.println("\nInput closed. Thanks for playing! Goodbye.");
                break;
            }

            System.out.println("Correct! You guessed the number in " + attempts + " attempts.");
            System.out.print("\nDo you want to play again? (yes/no): ");
            String response = readLine(scanner);
            if (response == null) {
                System.out.println("\nInput closed. Thanks for playing! Goodbye.");
                break;
            }
            playAgain = response.trim().equalsIgnoreCase("yes");
        }

        if (!playAgain) {
            System.out.println("Thanks for playing! Goodbye.");
        }
        scanner.close();
    }
}
