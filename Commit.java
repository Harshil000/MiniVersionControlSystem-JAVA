import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

class Commit {
    private final String commitId;
    private final String message;
    private final LocalDateTime timestamp;

    Commit(String commitId, String message, LocalDateTime timestamp) {
        this.commitId = commitId;
        this.message = message;
        this.timestamp = timestamp;
    }

    String getCommitId() {
        return commitId;
    }

    String toLogEntry() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return commitId + " | " + formatter.format(timestamp) + " | " + message;
    }
}