package service;
import domain.Message;
import domain.User;
import domain.Friendship;
import domain.Tuple;
import repository.Repository;
import repository.MessageRepository;
import utils.events.MessageEvent;
import utils.observer.EventPublisher;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.Set;
/**
 * Implements message validation, persistence
 * and asynchronous sending.
 */
public class MessageService extends EventPublisher<MessageEvent> {
    private final MessageRepository messages;
    private final Repository<Long, User> users;
    private final Repository<Tuple<Long,Long>,Friendship> friendships;
    private final ExecutorService executor;
    /**
     * Creates the message service.
     */
    public MessageService(MessageRepository messages,Repository<Long,User> users,Repository<Tuple<Long,Long>,Friendship> friendships,ExecutorService executor){
        this.messages=messages;
        this.users=users;
        this.friendships=friendships;
        this.executor=executor;
    }
    /**
     * Checks whether two users are friends.
     */
    private boolean areFriends(Long first,Long second){
        Tuple<Long,Long> id=new Tuple<>(Math.min(first,second),Math.max(first,second));
        return friendships.findOne(id).isPresent();
    }
    /**
     * Returns a user or throws an exception if not found.
     */
    private User requireUser(Long id){
        return users.findOne(id).orElseThrow(() ->
                        new IllegalArgumentException("User does not exist."));
    }
    /**
     * Validates and sends a message asynchronously.
     *
     * @param fromId the sender identifier
     * @param recipientIds the recipient identifiers
     * @param text the message content
     * @param replyId the original message ID, or null
     * @return the future containing the saved message
     */
    public CompletableFuture<Message> sendAsync(Long fromId,List<Long> recipientIds, String text,Long replyId){
        List<Long> ids=List.copyOf(recipientIds);
        return CompletableFuture.supplyAsync(()->{
            if(text==null || text.isBlank()){
                throw new IllegalArgumentException("Message cannot be empty.");
            }
            if(ids.isEmpty()){
                throw new IllegalArgumentException("Select at least one recipient.");
            }
            User sender=requireUser(fromId);
            List<User> recipients=ids.stream().distinct()
                    .map(id->{
                        if(Objects.equals(fromId,id) || !areFriends(fromId,id)){
                            throw new IllegalArgumentException("Messages can only be sent "+"to friends.");
                        }
                        return requireUser(id);
                    })
                    .toList();
            Message reply=null;
            if(replyId!=null) {
                reply = messages.findOne(replyId).orElseThrow(() ->
                        new IllegalArgumentException("Original message not found."));
                boolean received = reply.getTo().stream().anyMatch(user ->
                        user.getId().equals(fromId));
                if (!received) {
                    throw new IllegalArgumentException("You can only reply to received messages.");
                }
                if(recipients.size()!=1 || !recipients.getFirst().getId().equals(reply.getFrom().getId())){
                    throw new IllegalArgumentException("A reply must be sent to "+"the original sender.");
                }
            }
            try{
                Thread.sleep(3000);
            }catch(InterruptedException e){
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Message sending was interrupted.",e);
            }
            Message message=new Message(null,sender,
                    recipients,text.trim(),
                    LocalDateTime.now(),reply);
            Message savedMessage = messages.save(message);
            notifyObservers(new MessageEvent(savedMessage));
            return savedMessage;
        },executor);
    }
    /**
     * Returns the conversation between two friends.
     */
    public List<Message> getConversation(Long firstId,Long secondId){
        if(!areFriends(firstId,secondId)){
            throw new IllegalArgumentException("The selected user is not your friend.");
        }
        return messages.findConversation(firstId,secondId);
    }
    /**
     * Returns the senders of unread messages for a user.
     *
     * @param userId the recipient identifier
     * @return the senders of unread messages
     */
    public Set<Long> getUnreadSenders(Long userId){
        return messages.findUnreadSenders(userId);
    }
    /**
     * Marks received messages from a sender as read.
     *
     * @param userId the recipient identifier
     * @param senderId the sender identifier
     */
    public void markAsRead(Long userId,Long senderId){
        messages.markAsRead(userId,senderId);
    }
}
