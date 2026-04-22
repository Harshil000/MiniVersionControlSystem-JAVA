import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Scanner;

// OOP: Main acts as a controller class that coordinates interactions between user input and Repository behavior.
public class Main {
    // OOP: static shared member used by all static methods in this class.
    private static final Scanner SCANNER = new Scanner(System.in);

    public static void main(String[] args) {
        Path projectRoot = Paths.get(System.getProperty("user.dir"));
        // OOP: object creation and class collaboration (Main uses Repository object).
        Repository repository = new Repository(projectRoot);

        System.out.println("Mini Version Control System - Phase 4");
        System.out.println("Working directory: " + projectRoot.toAbsolutePath());

        boolean running = true;
        while (running) {
            showMenu();
            String choice = SCANNER.nextLine().trim();

            switch (choice) {
                case "1" -> System.out.println(repository.initialize());
                case "2" -> printFileList(repository.listWorkingDirectoryFiles());
                case "3" -> System.out.println(repository.status());
                case "4" -> {
                    System.out.print("Enter commit message: ");
                    String message = SCANNER.nextLine();
                    System.out.println(repository.createCommit(message));
                }
                case "5" -> System.out.println(repository.getCommitHistory());
                case "6" -> {
                    System.out.println(repository.listCommitIds());
                    System.out.print("Enter commit ID to restore (press Enter for latest): ");
                    String commitId = SCANNER.nextLine();
                    System.out.println(repository.restoreCommit(commitId));
                }
                case "7" -> System.out.println(repository.listCommitIds());
                case "0" -> running = false;
                default -> System.out.println("Invalid option. Please try again.");
            }
        }

        System.out.println("Exiting Mini VCS.");
    }

    // OOP: method abstraction - menu display logic is encapsulated in its own method.
    private static void showMenu() {
        System.out.println();
        System.out.println("1. Initialize repository");
        System.out.println("2. List files in working directory");
        System.out.println("3. Show repository status");
        System.out.println("4. Create commit");
        System.out.println("5. View commit history");
        System.out.println("6. Restore commit");
        System.out.println("7. List available commit IDs");
        System.out.println("0. Exit");
        System.out.print("Choose an option: ");
    }

    // OOP: method abstraction - file-list rendering is separated from main flow for cleaner design.
    private static void printFileList(List<Path> files) {
        if (files.isEmpty()) {
            System.out.println("No files found in the working directory.");
            return;
        }

        System.out.println("Files in working directory:");
        for (Path file : files) {
            System.out.println("- " + file.getFileName());
        }
    }
}