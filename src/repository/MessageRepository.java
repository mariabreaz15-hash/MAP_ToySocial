package repository;
import domain.Message;
import java.util.List;
import java.util.Optional;
import java.util.Set;
/**
 * Defines persistence operations for messages.
 */
public interface MessageRepository {
    /**
     * Persists a message and its recipients.
     */
    Message save(Message message);
    /**
     * Finds a message by its identifier.
     */
    Optional<Message> findOne(Long id);
    /**
     * Returns the chronological conversation between two users.
     */
    List<Message> findConversation(Long firstId,Long secondId);
    /**
     * Returns the identifiers of users who sent unread messages.
     *
     * @param userId the recipient identifier
     * @return the identifiers of the senders
     */
    Set<Long> findUnreadSenders(Long userId);

    /**
     * Marks received messages from a sender as read.
     *
     * @param userId the recipient identifier
     * @param senderId the sender identifier
     */
    void markAsRead(Long userId, Long senderId);
}
