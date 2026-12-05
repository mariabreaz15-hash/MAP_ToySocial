package repository;
import domain.CererePrietenie;
import domain.FriendRequestStatus;
import java.util.List;

/**
 * Defines persistence operations specific to friend reuqests.
 */
public interface CererePrietenieRepository extends Repository<Long,CererePrietenie>{
    /**
     * Returns the requests received by a user.
     *
     * @param userId the recipient identifier
     * @return the received requests
     */
    List<CererePrietenie> findReceived(Long userId);
    /**
     * Checks whether a pending requests exist in either direction.
     *
     * @param from the sender identifier
     * @param to the recipient identifier
     * @return true if a pending request exists
     */
    boolean existsPending(Long from,Long to);
    /**
     * Resolves a pending requests atomically and creates
     * a friendships is the request is approved.
     *
     * @param requestId the request identifier
     * @param recipientId the recipient identifier
     * @param status the final request status
     */
    void resolvedRequest(Long requestId,Long recipientId,FriendRequestStatus status);
}
