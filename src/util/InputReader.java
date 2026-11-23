package util;

import java.util.Scanner;

public class InputReader {

    private final Scanner scanner;

    public InputReader() {
        scanner = new Scanner(System.in);
    }

    public InputReader(Scanner scanner) {
        this.scanner = scanner;
    }

    public String readLine() {
        return scanner.nextLine().trim();
    }

    public String readRequiredLine(String message) {

        while (true) {

            System.out.print(message);

            String value = readLine();

            if (!value.isEmpty()) {
                return value;
            }

            System.out.println("Input cannot be empty.");
        }
    }

    public int readInt(String message) {

        while (true) {

            System.out.print(message);

            String value = readLine();

            try {
                return Integer.parseInt(value);

            } catch (NumberFormatException e) {

                System.out.println(
                        "Please enter a valid number."
                );
            }
        }
    }

    public long readLong(String message) {

        while (true) {

            System.out.print(message);

            String value = readLine();

            try {
                return Long.parseLong(value);

            } catch (NumberFormatException e) {

                System.out.println(
                        "Please enter a valid number."
                );
            }
        }
    }
}