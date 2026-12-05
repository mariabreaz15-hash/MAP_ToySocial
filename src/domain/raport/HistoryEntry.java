package domain.raport;
import java.time.LocalDateTime;

/**
 * Represents an event in a user's social network history.
 */
public record HistoryEntry(LocalDateTime date,String type,String otherUser,String status) {
}
