import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// OOP: FileManager is a utility class that abstracts reusable file-system operations.
class FileManager {
    // OOP: private constructor enforces non-instantiable utility-class design.
    private FileManager() {
    }

    // OOP: static behavior method exposed without object state.
    static void createDirectoryIfMissing(Path directory) throws IOException {
        if (Files.notExists(directory)) {
            Files.createDirectories(directory);
        }
    }

    // OOP: static behavior method that encapsulates file-creation details.
    static void createFileIfMissing(Path file) throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            createDirectoryIfMissing(parent);
        }
        if (Files.notExists(file)) {
            Files.createFile(file);
        }
    }

    // OOP: static behavior method returning a sorted list abstraction for callers.
    static List<Path> listFiles(Path directory) throws IOException {
        List<Path> files = new ArrayList<>();
        if (Files.notExists(directory)) {
            return files;
        }

        try (var stream = Files.list(directory)) {
            stream.forEach(files::add);
        }
        files.sort(Comparator.comparing(path -> path.getFileName().toString().toLowerCase()));
        return files;
    }

    // OOP: static behavior method that encapsulates recursive deletion algorithm.
    static void deleteRecursively(Path path) throws IOException {
        if (Files.notExists(path)) {
            return;
        }

        Files.walkFileTree(path, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.deleteIfExists(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path directory, IOException exception) throws IOException {
                if (exception != null) {
                    throw exception;
                }
                Files.deleteIfExists(directory);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}