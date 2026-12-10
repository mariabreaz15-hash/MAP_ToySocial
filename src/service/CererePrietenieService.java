package service;
import domain.User;
import domain.Friendship;
import domain.Tuple;
import domain.CererePrietenie;
import domain.FriendRequestStatus;
import repository.Repository;
import repository.CererePrietenieRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import utils.events.FriendRequestEvent;
import utils.events.FriendRequestEventType;
import utils.observer.EventPublisher;
/**
 * Manages friend requests and their business rules.
 */
public class CererePrietenieService extends EventPublisher<FriendRequestEvent>{
    private final Repository<Long,User> users;
    private final Repository<Tuple<Long,Long>,Friendship> friendships;
    private final CererePrietenieRepository requests;
    /**
     * Creates the friend request service.
     *
     * @param users the user repository
     * @param friendships the friendship repository
     * @param requests the friend request repository
     */
    public CererePrietenieService(Repository<Long,User> users,Repository<Tuple<Long,Long>,Friendship> friendships,CererePrietenieRepository requests){
        this.users=users;
        this.friendships=friendships;
        this.requests=requests;
    }
    /**
     * Sends a friend request between two distinct users.
     *
     * @param fromId sender identifier
     * @param toId recipient identifier
     * @return the persisted friend request
     */
    public CererePrietenie sendFriendRequest(Long fromId,Long toId){
        if(fromId==null || toId==null){
            throw new IllegalArgumentException("User IDs cannot be null.");
        }
        if(Objects.equals(fromId,toId)){
            throw new IllegalArgumentException("You cannot send a request to yourself.");
        }
        if (users.findOne(fromId).isEmpty() || users.findOne(toId).isEmpty()) {
            throw new IllegalArgumentException("User does not exist.");
        }
        Tuple<Long,Long> friendshipId=new Tuple<>(Math.min(fromId,toId),Math.max(fromId,toId));
        if(friendships.findOne(friendshipId).isPresent()){
            throw new IllegalArgumentException("These users are already friends.");
        }
        if(requests.existsPending(fromId,toId)){
            throw new IllegalArgumentException("A pending request already exists "+"between these users.");
        }
        CererePrietenie request=new CererePrietenie(null, fromId, toId, FriendRequestStatus.PENDING, LocalDateTime.now());
        CererePrietenie savedRequest=requests.save(request);
        notifyObservers(new FriendRequestEvent(FriendRequestEventType.CREATED,
        savedRequest));
        return savedRequest;
    }
    /**
     * Returns the requests received by a user.
     *
     * @param userId recipient identifier
     * @return received friend request
     */
    public List<CererePrietenie> getReceivedRequest(Long userId){
        if(userId==null){
            throw new IllegalArgumentException("User ID cannot be null.");
        }
        return requests.findReceived(userId);
    }
    /**
     * Approves or rejects a pending friend request.
     *
     * @param requestId request identifier
     * @param currentUserId identifier of the responfing user
     * @param status new request status
     */
    public void respondToRequest(Long requestId,Long currentUserId,FriendRequestStatus status){
        if(requestId==null || currentUserId==null){
            throw new IllegalArgumentException("Invalid request or user ID.");
        }
        CererePrietenie request=requests.findOne(requestId).orElseThrow(()->new IllegalArgumentException(
                "Friend request does not exists."
        ));
        if(!Objects.equals(request.getTo(),currentUserId)){
            throw new IllegalArgumentException("Only the recipient can respond.");
        }
        if(request.getStatus()!=FriendRequestStatus.PENDING){
            throw new IllegalArgumentException("This request has already been answered.");
        }
        if(status!=FriendRequestStatus.APPROVED && status!=FriendRequestStatus.REJECTED){
            throw new IllegalArgumentException("Invalid response status.");
        }
        requests.resolvedRequest(requestId,currentUserId,status);
        CererePrietenie updatedRequest=new CererePrietenie(request.getId(),
                request.getFrom(),request.getTo(),
                status,request.getDate());
        FriendRequestEventType eventType = status == FriendRequestStatus.APPROVED
                        ? FriendRequestEventType.APPROVED : FriendRequestEventType.REJECTED;
        notifyObservers(new FriendRequestEvent(eventType,
                updatedRequest
        ));
    }
}
