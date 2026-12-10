package repository;
import domain.User;
import exceptions.RepositoryException;
import java.sql.*;
import java.util.Optional;

/**
 * JDBC repository responsible for user authentication.
 */
public class AuthenticationDbRepository implements AuthenticationRepository{
    private final String url;
    private final String username;
    private final String password;
    /**
     * Creates the authentication repository.
     */
    public AuthenticationDbRepository(String url,String username,String password){
        this.url=url;
        this.username=username;
        this.password=password;
    }
    /**
     * Searches for a user using the supplied credentials.
     */
    @Override
    public Optional<User> authenticate(String loginUsername,String loginPassword){
        String sql= """
                SELECT id,first_name,last_name
                FROM users
                WHERE username=?
                AND password=?
                """;
        try(Connection connection=DriverManager.getConnection(url,username,password);
        PreparedStatement statement=connection.prepareStatement(sql)){
            statement.setString(1,loginUsername);
            statement.setString(2,loginPassword);
            try(ResultSet rs=statement.executeQuery()){
                if(rs.next()){
                    return Optional.of(new User(rs.getLong("id"),
                            rs.getString("first_name"),rs.getString("last_name")));
                }
                return Optional.empty();
            }
        }catch(SQLException e){
            throw new RepositoryException("Could not authenticate user: "+e.getMessage(),e);
        }
    }
}
