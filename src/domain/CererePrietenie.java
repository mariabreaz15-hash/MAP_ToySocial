package domain;
import java.time.LocalDateTime;

/**
 * Represents a friend request sent between two users.
 */
public class CererePrietenie extends Entity<Long>{
    private final Long from;
    private final Long to;
    private final FriendRequestStatus status;
    private final LocalDateTime date;
    /**
     * Creates a friend request.
     *
     * @param id request identifier
     * @param from sender identifier
     * @param to recipient identifier
     * @param status request status
     * @param date creation date
     */
    public CererePrietenie(Long id,Long from,Long to, FriendRequestStatus status,LocalDateTime date){
        super(id);
        this.from=from;
        this.to=to;
        this.status=status;
        this.date=date;
    }
    /**@return the sender identifier*/
    public Long getFrom(){
        return from;
    }
    /**@return the recipient identifier*/
    public Long getTo(){
        return to;
    }
    /**@return the request status*/
    public FriendRequestStatus getStatus(){
        return status;
    }
    /**@return the creation date*/
    public LocalDateTime getDate(){
        return date;
    }
}
