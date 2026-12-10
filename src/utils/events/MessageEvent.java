package utils.events;
import domain.Message;

/**
 * Event published after a message is persisted.
 *
 * @param message the newly saved message
 */
public record MessageEvent(Message message) implements Event{
}
