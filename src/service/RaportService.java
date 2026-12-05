package service;
import domain.User;
import domain.Friendship;
import domain.Tuple;
import domain.CererePrietenie;
import domain.FriendRequestStatus;
import domain.raport.*;
import repository.Repository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Calculates social network reports using Java Streams.
 */
public class RaportService {
    private final Repository<Long,User> users;
    private final Repository<Tuple<Long,Long>,Friendship> friendships;
    private final Repository<Long,CererePrietenie> requests;
    /**
     * Creates the raport service with the existing repositories.
     *
     * @param users the user repository
     * @param friendships the friendship repository
     * @param requests the request repository
     */
    public RaportService(Repository<Long,User> users,Repository<Tuple<Long,Long>,Friendship> friendships,Repository<Long,CererePrietenie> requests){
        this.users=users;
        this.friendships=friendships;
        this.requests=requests;
    }
    /**
     * Returns the full name of a user.
     *
     * @param user the user
     * @return the user's full name
     */
    private String fullName(User user){
        return user.getFirstName()+" "+user.getLastName();
    }
    /**
     * Creates an index of users by their IDs.
     *
     * @return a map containing all users indexed by ID
     */
    private Map<Long,User> getUsersById(){
        return users.findAll().stream()
                .collect(Collectors.toMap(User::getId,
                        Function.identity()));
    }
    /**
     * Builds an undirected friendship adjacency map.
     *
     * @return a map from user IDs to their friends' IDs.
     */
    private Map<Long,Set<Long>> getFriendsMap(){
        return friendships.findAll().stream()
                .flatMap(friendship->Stream.of(Map.entry(
                        friendship.getFirstUserId(),friendship.getSecondUserId()
                ),
                        Map.entry(friendship.getSecondUserId(),
                                friendship.getFirstUserId()
                        )
                )).collect(Collectors.groupingBy(entry->entry.getKey(),
                        Collectors.mapping(entry->entry.getValue(),
                                Collectors.toSet()
                        )
                ));
    }
    /**
     * Validates the selected reporting period.
     *
     * @param from the start date
     * @param to the end date
     * @throws IllegalArgumentException if the period is invalid
    */
    private void validatePeriod(LocalDate from,LocalDate to){
        if(from==null || to==null){
            throw new IllegalArgumentException("Both dates must be selected.");
        }
        if(from.isAfter(to)){
            throw new IllegalArgumentException("Start date cannot be after end date.");
        }
    }
    /**
     * Checks whether a timestamp belongs to an inclusive period.
     *
     * @param date the timestamp
     * @param from the start date
     * @param to the end date
     * @return true if the timestamp belongs to the period
     */
    private boolean isInPeriod(LocalDateTime date,LocalDate from,LocalDate to){
        LocalDate day=date.toLocalDate();
        return !day.isBefore(from) && !day.isAfter(to);
    }
    /**
     * Returns the chronological history of a user.
     *
     * @param userId the current user's ID
     * @param from the start date
     * @param to the end date
     * @return the history entries sorted chronologically
     */
    public List<HistoryEntry> getHistory(Long userId,LocalDate from, LocalDate to){
        validatePeriod(from,to);
        Map<Long,User> usersById=getUsersById();
        Stream<HistoryEntry> friendshipHistory=friendships.findAll().stream()
                .filter(friendship->friendship.getFirstUserId().equals(userId)
                || friendship.getSecondUserId().equals(userId)
                )
                .filter(friendship-> isInPeriod(
                        friendship.getFriendshipDate(),from,
                        to
                )
                )
                .map(friendship->{
                    Long otherId=friendship.getFirstUserId().equals(userId) ? friendship.getSecondUserId()
                            : friendship.getFirstUserId();
                    return new HistoryEntry(friendship.getFriendshipDate(),
                            "Friendship created",fullName(usersById.get(otherId)),
                            "-"
                    );
                });
        Stream<HistoryEntry> requestHistory=requests.findAll().stream()
                .filter(request->request.getFrom().equals(userId)
                || request.getTo().equals(userId)
                )
                .filter(request->isInPeriod(
                        request.getDate(),from,
                        to
                )
                )
                .map(request->{
                    boolean sent=request.getFrom().equals(userId);
                    Long otherId=sent ? request.getTo()
                            : request.getFrom();
                    return new HistoryEntry(request.getDate(),
                            sent ? "Request sent"
                                    : "Request received", fullName(usersById.get(otherId)),
                            request.getStatus().name()
                    );
                });
        return Stream.concat(friendshipHistory,
                        requestHistory
                )
                .sorted(Comparator.comparing(HistoryEntry::date)
                )
                .collect(Collectors.toList());
    }
    /**
     * Returns the top N users by number of friends.
     *
     * @param n the maximum number of users
     * @return the ranked users
     */
    public List<UserStat> getTopUsers(int n){
        if(n<=0){
            throw new IllegalArgumentException("N must be positive.");
        }
        Map<Long,Set<Long>> friendsMap=getFriendsMap();
        return users.findAll().stream()
                .map(user -> new UserStat(user,
                        friendsMap.getOrDefault(user.getId(),
                                Collections.emptySet()).size()
                ))
                .sorted(Comparator.comparingLong(
                        UserStat::nrPrieteni
                ).reversed().thenComparing(
                        stat->stat.user().getLastName(),String.CASE_INSENSITIVE_ORDER
                ).thenComparing(stat->stat.user().getFirstName(),
                        String.CASE_INSENSITIVE_ORDER).thenComparing(
                                stat->stat.user().getId()
                )
                )
                .limit(n).collect(Collectors.toList());
    }
    /**
     * Suggests friends of friends ranked by mutual friends.
     *
     * @param userId the current user's ID
     * @return the ranked friendship suggestions
     */
    public List<FriendSuggestion> getFriendSuggestions(Long userId){
        Map<Long,Set<Long>> friendsMap=getFriendsMap();
        Map<Long,User> usersById=getUsersById();
        Set<Long> currentFriends=friendsMap.getOrDefault(
                userId,Collections.emptySet()
        );
        Map<Long,Long> mutualFriendsCount=currentFriends.stream().flatMap(friendId->friendsMap.getOrDefault(
                friendId,Collections.emptySet()
        ).stream()
        )
                .filter(candidateId->!candidateId.equals(userId)
                )
                .filter(candidateId->!currentFriends.contains(candidateId)
                )
                .collect(Collectors.groupingBy(Function.identity(),
                        Collectors.counting()
                ));
        return mutualFriendsCount.entrySet().stream()
                .map(entry->new FriendSuggestion(usersById.get(entry.getKey()),
                        entry.getValue())).sorted(
                                Comparator.comparingLong(FriendSuggestion::mutualFriends)
                                        .reversed().thenComparing(
                                                suggestion->suggestion.user().getLastName(),
                                        String.CASE_INSENSITIVE_ORDER
                                        )
                                        .thenComparing(suggestion->
                                                suggestion.user().getFirstName(),String.CASE_INSENSITIVE_ORDER)
                                        .thenComparing(suggestion->
                                                suggestion.user().getId()
                                        )
                )
                .collect(Collectors.toList());
    }
    /**
     * Counts sent and received requests by status.
     *
     * @param userId the current user's ID
     * @return the request counts for every status
     */
    public List<RequestStat> getRequestStatistics(Long userId) {
        Map<FriendRequestStatus, Long> counts = requests.findAll().stream()
                        .filter(request -> request.getFrom().equals(userId)
                                        || request.getTo().equals(userId)
                        )
                        .collect(Collectors.groupingBy(CererePrietenie::getStatus,
                                Collectors.counting()
                        ));
        return Arrays.stream(FriendRequestStatus.values()).map(status -> new RequestStat(
                        status, counts.getOrDefault(status, 0L)
                ))
                .collect(Collectors.toList());
    }
    /**
     * Counts a user's friendships by creation month.
     *
     * @param userId the current user's ID
     * @return monthly friendship counts in chronological order
     */
    public List<MonthlyFriendshipStat> getMonthlyFriendshipStatistics(Long userId) {
        return friendships.findAll().stream()
                .filter(friendship -> friendship.getFirstUserId().equals(userId)
                                || friendship.getSecondUserId().equals(userId)
                )
                .collect(Collectors.groupingBy(friendship -> YearMonth.from(
                                friendship.getFriendshipDate()), Collectors.counting()
                ))
                .entrySet().stream()
                .sorted(Map.Entry.comparingByKey()).map(entry -> new MonthlyFriendshipStat(
                        entry.getKey(), entry.getValue()
                ))
                .collect(Collectors.toList());
    }
    /**
     * Returns the complete statistical report for a user.
     *
     * @param userId the current user's ID
     * @return the request and friendship statistics
     */
    public StatisticsReport getStatistics(Long userId){
        return new StatisticsReport(getRequestStatistics(userId),
                getMonthlyFriendshipStatistics(userId));
    }
}
