package controller;
import domain.Message;

/**
 * Represents a message displayed in the chat interface.
 */
public class ChatItem {
    private Message message;
    private String status;
    /**
     * Creates a graphical chat item.
     */
    public ChatItem(Message message,String status){
        this.message=message;
        this.status=status;
    }
    /**@return the displayed message*/
    public Message getMessage(){
        return message;
    }
    /**@return the sending status*/
    public String getStatus(){
        return status;
    }
    /**
     * Replaces the temporary message with the saved message.
     */
    public void markSent(Message savedMessage){
        this.message=savedMessage;
        this.status="";
    }
    /**
     * Marks the message as failed.
     */
    public void markFailed(){
        this.status="Netrimis";
    }
}
