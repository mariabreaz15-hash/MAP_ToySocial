package repository;
import domain.User;
import java.util.Optional;

/**
 * Provides access to user authentication data.
 */
public interface AuthenticationRepository {
    /**
     * Finds a user with the specified credentials.
     *
     * @param username the username
     * @param password the password
     * @return the authenticated user, if found
     */
    Optional<User> authenticate(String username,String password);
}
