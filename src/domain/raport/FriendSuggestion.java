package domain.raport;
import domain.User;

/**
 * Represents a friendship suggestion based on mutual friends.
 */
public record FriendSuggestion(User user,long mutualFriends) {
}
