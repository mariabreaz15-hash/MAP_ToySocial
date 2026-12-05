package domain.raport;
import domain.User;

/**
 * Represents a user and their total number of friends.
 */
public record UserStat(User user,long nrPrieteni) {
}
