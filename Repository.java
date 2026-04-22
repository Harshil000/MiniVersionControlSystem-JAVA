import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// OOP: Repository is a domain class that encapsulates all repository state and version-control operations.
class Repository {

    // OOP: encapsulation + immutability via private final fields.
    private final Path projectRoot;
    private final Path vcsDirectory;
    private final Path commitsDirectory;
    private final Path logFile;
    private final Path ignoreFile;

    // OOP: constructor-based initialization ensures every Repository has valid internal state.
    Repository(Path projectRoot) {
        this.projectRoot = projectRoot;
        this.vcsDirectory = projectRoot.resolve(".vcs");
        this.commitsDirectory = vcsDirectory.resolve("commits");
        this.logFile = vcsDirectory.resolve("log.txt");
        this.ignoreFile = projectRoot.resolve(".vcsignore");
    }

    // OOP: public behavior of Repository abstraction for setting up repository structure.
    String initialize() {
        try {
            FileManager.createDirectoryIfMissing(vcsDirectory);
            FileManager.createDirectoryIfMissing(commitsDirectory);
            FileManager.createFileIfMissing(logFile);
            boolean ignoreFileCreated = Files.notExists(ignoreFile);
            FileManager.createFileIfMissing(ignoreFile);
            if (ignoreFileCreated) {
                Files.writeString(
                        ignoreFile,
                        ".vcs\n.vcsignore\n.class\n",
                        StandardCharsets.UTF_8,
                        StandardOpenOption.APPEND
                );
            }
            if (Files.size(logFile) == 0L) {
                Files.writeString(logFile, "MiniVCS repository log\n", StandardCharsets.UTF_8, StandardOpenOption.APPEND);
            }
            return "Repository initialized successfully at: " + vcsDirectory.toAbsolutePath();
        } catch (IOException exception) {
            return "Failed to initialize repository: " + exception.getMessage();
        }
    }

    // OOP: behavior method exposing repository status while hiding implementation details.
    String status() {
        if (!isInitialized()) {
            return "Repository is not initialized. Choose option 1 first.";
        }

        List<Path> files = listWorkingDirectoryFiles();
        Path latestCommit = getLatestCommitDirectory();
        StringBuilder builder = new StringBuilder();
        builder.append("Repository status\n");
        builder.append("- Initialized: yes\n");
        builder.append("- Repository folder: ").append(vcsDirectory.toAbsolutePath()).append('\n');
        builder.append("- Commits folder: ").append(commitsDirectory.toAbsolutePath()).append('\n');
        builder.append("- Log file: ").append(logFile.toAbsolutePath()).append('\n');
        builder.append("- Tracked working files available: ").append(files.size()).append('\n');
        builder.append("- Pending changes: ").append(hasChangesSinceLastCommit(files) ? "yes" : "no").append('\n');
        builder.append("- Latest commit: ").append(latestCommit == null ? "none" : latestCommit.getFileName()).append('\n');
        if (!files.isEmpty()) {
            builder.append("- Files:\n");
            for (Path file : files) {
                builder.append("  - ").append(file.getFileName()).append('\n');
            }
        }
        return builder.toString().trim();
    }

    // OOP: behavior method that returns tracked files; filtering rules stay encapsulated inside Repository.
    List<Path> listWorkingDirectoryFiles() {
        if (!Files.exists(projectRoot)) {
            return List.of();
        }

        List<Path> files = new ArrayList<>();
        try {
            List<String> ignorePatterns = getIgnorePatterns();
            for (Path entry : FileManager.listFiles(projectRoot)) {
                String entryName = entry.getFileName().toString();
                if (shouldIgnore(entryName, ignorePatterns)) {
                    continue;
                }
                if (Files.isRegularFile(entry)) {
                    files.add(entry);
                }
            }
        } catch (IOException exception) {
            return List.of();
        }
        return files;
    }

    // OOP: behavior method implementing commit use case through collaboration with Commit and FileManager classes.
    String createCommit(String message) {
        if (!isInitialized()) {
            return "Repository is not initialized. Choose option 1 first.";
        }

        String trimmedMessage = message == null ? "" : message.trim();
        if (trimmedMessage.isEmpty()) {
            return "Commit message cannot be empty.";
        }

        List<Path> files = listWorkingDirectoryFiles();
        if (files.isEmpty()) {
            return "No files available to commit.";
        }

        if (!hasChangesSinceLastCommit(files)) {
            return "No changes detected. Commit skipped.";
        }

        LocalDateTime now = LocalDateTime.now();
        String commitId = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS").format(now);
        Commit commit = new Commit(commitId, trimmedMessage, now);
        Path commitSnapshot = commitsDirectory.resolve(commit.getCommitId());

        try {
            FileManager.createDirectoryIfMissing(commitSnapshot);

            int copiedFiles = 0;
            for (Path file : files) {
                Path target = commitSnapshot.resolve(file.getFileName().toString());
                Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
                copiedFiles++;
            }

            Files.writeString(
                    logFile,
                    commit.toLogEntry() + "\n",
                    StandardCharsets.UTF_8,
                    StandardOpenOption.APPEND
            );

            return "Commit created successfully: " + commit.getCommitId() + " (" + copiedFiles + " files snapshot saved)";
        } catch (IOException exception) {
            return "Failed to create commit: " + exception.getMessage();
        }
    }

    // OOP: behavior method for restoring repository state; input validation is encapsulated here.
    String restoreCommit(String commitId) {
        if (!isInitialized()) {
            return "Repository is not initialized. Choose option 1 first.";
        }

        String trimmedCommitId = commitId == null ? "" : commitId.trim();
        Path commitSnapshot;

        if (trimmedCommitId.isEmpty()) {
            commitSnapshot = getLatestCommitDirectory();
            if (commitSnapshot == null) {
                return "No commits available to restore.";
            }
        } else {
            if (!trimmedCommitId.matches("\\d+")) {
                return "Invalid commit ID. Use a numeric commit ID from the history.";
            }

            commitSnapshot = commitsDirectory.resolve(trimmedCommitId);
            if (!Files.isDirectory(commitSnapshot)) {
                return "Commit not found. Check the commit ID and try again.";
            }
        }

        try {
            restoreWorkingDirectory(commitSnapshot);
            return "Repository restored successfully from commit: " + commitSnapshot.getFileName();
        } catch (IOException exception) {
            return "Failed to restore commit: " + exception.getMessage();
        }
    }

    // OOP: behavior method to expose commit history without exposing raw log-file handling to callers.
    String getCommitHistory() {
        if (!isInitialized()) {
            return "Repository is not initialized. Choose option 1 first.";
        }

        try {
            List<String> lines = Files.readAllLines(logFile, StandardCharsets.UTF_8);
            if (lines.size() <= 1) {
                return "No commits yet.";
            }

            StringBuilder history = new StringBuilder("Commit history\n");
            for (int index = 1; index < lines.size(); index++) {
                String line = lines.get(index).trim();
                if (!line.isEmpty()) {
                    history.append("- ").append(line).append('\n');
                }
            }

            String result = history.toString().trim();
            return result.equals("Commit history") ? "No commits yet." : result;
        } catch (IOException exception) {
            return "Failed to read commit history: " + exception.getMessage();
        }
    }

    // OOP: behavior method for listing commit identifiers as part of Repository API.
    String listCommitIds() {
        if (!isInitialized()) {
            return "Repository is not initialized. Choose option 1 first.";
        }

        try {
            List<Path> commits = FileManager.listFiles(commitsDirectory);
            if (commits.isEmpty()) {
                return "No commits available.";
            }

            StringBuilder builder = new StringBuilder("Available commit IDs\n");
            for (Path commitDirectory : commits) {
                if (Files.isDirectory(commitDirectory)) {
                    builder.append("- ").append(commitDirectory.getFileName()).append('\n');
                }
            }

            String result = builder.toString().trim();
            return result.equals("Available commit IDs") ? "No commits available." : result;
        } catch (IOException exception) {
            return "Failed to read commit list: " + exception.getMessage();
        }
    }

    // OOP: behavior method that offers a simple initialized/not-initialized contract to callers.
    boolean isInitialized() {
        return Files.exists(vcsDirectory) && Files.exists(logFile);
    }

    // OOP: private helper method (encapsulation) used only inside Repository.
    private Path getLatestCommitDirectory() {
        if (!isInitialized()) {
            return null;
        }

        try {
            List<Path> commits = FileManager.listFiles(commitsDirectory);
            Path latestCommit = null;
            for (Path commitDirectory : commits) {
                if (Files.isDirectory(commitDirectory)) {
                    latestCommit = commitDirectory;
                }
            }
            return latestCommit;
        } catch (IOException exception) {
            return null;
        }
    }

    // OOP: private helper method that hides change-detection logic inside the class.
    private boolean hasChangesSinceLastCommit(List<Path> currentFiles) {
        Path latestCommit = getLatestCommitDirectory();
        if (latestCommit == null) {
            return true;
        }

        List<Path> snapshotFiles = new ArrayList<>();
        try {
            for (Path entry : FileManager.listFiles(latestCommit)) {
                if (Files.isRegularFile(entry)) {
                    snapshotFiles.add(entry);
                }
            }
        } catch (IOException exception) {
            return true;
        }

        if (currentFiles.size() != snapshotFiles.size()) {
            return true;
        }

        for (Path currentFile : currentFiles) {
            Path snapshotFile = latestCommit.resolve(currentFile.getFileName().toString());
            if (Files.notExists(snapshotFile)) {
                return true;
            }

            try {
                if (!Arrays.equals(Files.readAllBytes(currentFile), Files.readAllBytes(snapshotFile))) {
                    return true;
                }
            } catch (IOException exception) {
                return true;
            }
        }

        return false;
    }

    // OOP: private helper method to keep restore workflow modular and encapsulated.
    private void restoreWorkingDirectory(Path commitSnapshot) throws IOException {
        List<String> ignorePatterns = getIgnorePatterns();
        for (Path entry : FileManager.listFiles(projectRoot)) {
            String entryName = entry.getFileName().toString();
            if (shouldIgnore(entryName, ignorePatterns)) {
                continue;
            }
            FileManager.deleteRecursively(entry);
        }

        for (Path snapshotEntry : FileManager.listFiles(commitSnapshot)) {
            if (!Files.isRegularFile(snapshotEntry)) {
                continue;
            }

            Path target = projectRoot.resolve(snapshotEntry.getFileName().toString());
            Files.copy(snapshotEntry, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    // OOP: private helper method for parsing ignore configuration; internal concern of Repository.
    private List<String> getIgnorePatterns() {
        if (!Files.exists(ignoreFile)) {
            return List.of();
        }

        try {
            List<String> lines = Files.readAllLines(ignoreFile, StandardCharsets.UTF_8);
            List<String> patterns = new ArrayList<>();
            for (String line : lines) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                    patterns.add(trimmed);
                }
            }
            return patterns;
        } catch (IOException exception) {
            return List.of();
        }
    }

    // OOP: private helper method for rule evaluation; supports abstraction of ignore behavior.
    private boolean shouldIgnore(String fileName, List<String> ignorePatterns) {
        for (String pattern : ignorePatterns) {
            if (fileName.endsWith(pattern)) {
                return true;
            }
        }
        return false;
    }
}