package domain.raport;
import java.time.YearMonth;

/**
 * Represents the number of friendships created in a month.
 */
public record MonthlyFriendshipStat(YearMonth month,long count) {
}
