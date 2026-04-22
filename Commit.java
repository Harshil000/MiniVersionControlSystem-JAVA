import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// OOP: Commit is a model class that encapsulates commit-related data and behavior.
class Commit {
    // OOP: encapsulation + immutability with private final fields.
    private final String commitId;
    private final String message;
    private final LocalDateTime timestamp;

    // OOP: constructor initializes object state at creation time.
    Commit(String commitId, String message, LocalDateTime timestamp) {
        this.commitId = commitId;
        this.message = message;
        this.timestamp = timestamp;
    }

    // OOP: getter provides controlled read access to private state (encapsulation).
    String getCommitId() {
        return commitId;
    }

    // OOP: behavior method belongs to the model object, combining its own data into a log representation.
    String toLogEntry() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return commitId + " | " + formatter.format(timestamp) + " | " + message;
    }
}