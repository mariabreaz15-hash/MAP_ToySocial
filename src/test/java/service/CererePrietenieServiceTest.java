package service;
import domain.*;
import repository.CererePrietenieRepository;
import repository.Repository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for friend request business rules.
 */
@ExtendWith(MockitoExtension.class)
public class CererePrietenieServiceTest {
    @Mock
    private Repository<Long, User> users;
    @Mock
    private Repository<Tuple<Long, Long>, Friendship> friendships;
    @Mock
    private CererePrietenieRepository requests;
    private CererePrietenieService service;
    /**
     * Initializes the service using mocked repositories.
     */
    @BeforeEach
    void setUp() {
        service = new CererePrietenieService(users, friendships, requests);
    }
    /**
     * Verifies that a user cannot send a request to themselves.
     */
    @Test
    void sendRequestToSelfThrowsException(){
        assertThrows(IllegalArgumentException.class,
                ()->service.sendFriendRequest(1L,1L));
        verify(requests,never()).save(any(CererePrietenie.class));
        verifyNoInteractions(users,friendships);
    }
    /**
     * Verifies that duplicate pending requests are rejected.
     */
    @Test
    void duplicatePendingRequestsThrowsException(){
        User firstUser=new User(1L,"Maria","Ionescu");
        User secondUser=new User(2L,"Ioana","Muresan");
        when(users.findOne(1L)).thenReturn(Optional.of(firstUser));
        when(users.findOne(2L)).thenReturn(Optional.of(secondUser));
        when(friendships.findOne(new Tuple<>(1L,2L)
        )).thenReturn(Optional.empty());
        when(requests.existsPending(1L,2L)).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                ()->service.sendFriendRequest(1L,2L));
        verify(requests).existsPending(1L,2L);
        verify(requests,never()).save(any(CererePrietenie.class));
    }
    /**
     * Verifies that approving a request invokes
     * the atomic approval operation.
     */
    @Test
    void approveRequestInvokesAtomicApproval(){
        CererePrietenie pending=new CererePrietenie(10L,1L,2L,FriendRequestStatus.PENDING,LocalDateTime.now());
        when(requests.findOne(10L)).thenReturn(Optional.of(pending));
        assertDoesNotThrow(()->service.respondToRequest(
                10L,2L,
                FriendRequestStatus.APPROVED
        ));
        verify(requests,never()).resolvedRequest(anyLong(),
                anyLong(),eq(FriendRequestStatus.REJECTED));
    }
    /**
     * Verifies that rejecting a request invokes
     * the rejection operation instead of approval.
     */
    @Test
    void rejectRequestInvokesRejection() {
        CererePrietenie pending = new CererePrietenie(
                        10L, 1L,
                        2L, FriendRequestStatus.PENDING,
                        LocalDateTime.now()
                );
        when(requests.findOne(10L)).thenReturn(Optional.of(pending));
        assertDoesNotThrow(() -> service.respondToRequest(
                        10L, 2L,
                        FriendRequestStatus.REJECTED
                )
        );
        verify(requests).resolvedRequest(10L,
                2L, FriendRequestStatus.REJECTED
        );
        verify(requests, never()).resolvedRequest(anyLong(),
                anyLong(), eq(FriendRequestStatus.APPROVED)
        );
        verify(friendships, never()).save(any(Friendship.class));
    }
    /**
     * Verifies that a resolved request cannot be answered again.
     */
    @Test
    void resolvedRequestCannotBeAnsweredAgain() {
        CererePrietenie rejected = new CererePrietenie(
                        10L, 1L,
                        2L, FriendRequestStatus.REJECTED,
                        LocalDateTime.now()
                );
        when(requests.findOne(10L)).thenReturn(Optional.of(rejected));
        assertThrows(IllegalArgumentException.class,
                () -> service.respondToRequest(10L,
                        2L, FriendRequestStatus.APPROVED
                )
        );
        verify(requests, never()).resolvedRequest(anyLong(),
                anyLong(), any(FriendRequestStatus.class)
        );
    }
    /**
     * Verifies that only the recipient can respond.
     */
    @Test
    void senderCannotApproveOwnRequest(){
        CererePrietenie pending=new CererePrietenie(10L,1L,2L,FriendRequestStatus.PENDING,LocalDateTime.now());
        when(requests.findOne(10L)).thenReturn(Optional.of(pending));
        assertThrows(IllegalArgumentException.class,
                ()->service.respondToRequest(10L,
                        1L,FriendRequestStatus.APPROVED));
        verify(requests,never()).resolvedRequest(anyLong(),
                anyLong(),any(FriendRequestStatus.class));
    }
}
