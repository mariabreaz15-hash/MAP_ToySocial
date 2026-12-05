package domain.raport;
import java.util.List;

/**
 * Contains friend request and monthly friendship statistics.
 */
public record StatisticsReport(List<RequestStat> requestStats,List<MonthlyFriendshipStat> friendshipStats) {
    public StatisticsReport{
        requestStats=List.copyOf(requestStats);
        friendshipStats=List.copyOf(friendshipStats);
    }
}
