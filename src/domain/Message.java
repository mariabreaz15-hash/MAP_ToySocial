package domain;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Represents a message sent to one or more users.
 */
public class Message extends Entity<Long>{
    private final User from;
    private final List<User> to;
    private final String text;
    private final LocalDateTime date;
    private final Message reply;
    /**
     * Creates a message
     *
     * @param id the message identifier
     * @param from the sender
     * @param to the recipients
     * @param text the message content
     * @param date the sending date
     * @param reply the original message, or null
     */
    public Message(Long id,User from,List<User> to,String text,LocalDateTime date,Message reply){
        super(id);
        this.from=from;
        this.to=to;
        this.text=text;
        this.date=date;
        this.reply=reply;
    }
    /**@return the sender*/
    public User getFrom(){
        return from;
    }
    /**@return the recipients*/
    public List<User> getTo(){
        return to;
    }
    /**@return the message content*/
    public String getText(){
        return text;
    }
    /**@return the sending date*/
    public LocalDateTime getDate(){
        return date;
    }
    /**@return the original message, if this is a reply.*/
    public Message getReply(){
        return reply;
    }
}
