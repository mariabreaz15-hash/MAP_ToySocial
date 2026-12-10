package service;
import domain.User;
import repository.AuthenticationRepository;

/**
 * Validates credentials and authenticates users.
 */
public class AuthenticationService {
    private final AuthenticationRepository repository;
    /**
     * Creates the authentication service.
     */
    public AuthenticationService(AuthenticationRepository repository){
        this.repository=repository;
    }
    /**
     * Authenticates a user using a username and password.\
     *
     * @return the authenticated user
     * @throws IllegalArgumentException for invalid credentials
     */
    public User login(String username,String password){
        if(username==null || username.isBlank() || password==null || password.isBlank()){
            throw new IllegalArgumentException("Username and password required.");
        }
        return repository.authenticate(username.trim(),password)
                .orElseThrow(()->new IllegalArgumentException(
                        "Incorect username or password."
                ));
    }
}
