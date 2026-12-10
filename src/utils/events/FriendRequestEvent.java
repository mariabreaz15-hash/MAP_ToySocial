package utils.events;
import domain.CererePrietenie;

/**
 * Describes a change to a friend request.
 */
public record FriendRequestEvent(FriendRequestEventType type,CererePrietenie request) implements Event {
}
