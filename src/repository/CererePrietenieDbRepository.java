package repository;
import domain.CererePrietenie;
import domain.FriendRequestStatus;
import exceptions.RepositoryException;
import java.sql.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * JDBC repository for persistent friend requests.
 */
public class CererePrietenieDbRepository implements CererePrietenieRepository{
    private final String url;
    private final String username;
    private final String password;
    /**
     * Creates a database repository for friend requests.
     *
     * @param url database URL
     * @param username database username
     * @param password database password
     */
    public CererePrietenieDbRepository(String url,String username,String password){
        this.url=url;
        this.username=username;
        this.password=password;
    }
    /**Opens a database connection.*/
    private Connection getConnection() throws SQLException{
        return DriverManager.getConnection(url,username,password);
    }
    /**Maps a database row to a friend request.*/
    private CererePrietenie createRequest(ResultSet rs) throws SQLException{
        return new CererePrietenie(rs.getLong("id"),rs.getLong("from_id"),rs.getLong("to_id"),FriendRequestStatus.valueOf(rs.getString("status")),rs.getTimestamp("date").toLocalDateTime());
    }
    /**Saves a new friend request with a generated ID.*/
    @Override
    public CererePrietenie save(CererePrietenie entity){
        if(entity==null){
            throw new IllegalArgumentException("Request cannot be null.");
        }
        String sql= """
                INSERT INTO friend_requests
                (from_id,to_id,status,date)
                VALUES(?,?,?,?)
                RETURNING id
                """;
        try(Connection connection=getConnection();
        PreparedStatement statement=connection.prepareStatement(sql)){
            statement.setLong(1,entity.getFrom());
            statement.setLong(2,entity.getTo());
            statement.setString(3,entity.getStatus().name());
            statement.setTimestamp(4,Timestamp.valueOf(entity.getDate()));
            try(ResultSet rs=statement.executeQuery()){
                if(rs.next()){
                    return new CererePrietenie(rs.getLong("id"),entity.getFrom(),entity.getTo(),entity.getStatus(),entity.getDate());
                }
                throw new RepositoryException("Request ID was not generated.");
            }
        }catch(SQLException e){
            throw new RepositoryException("Could not save friend request: "+e.getMessage(),e);
        }
    }
    /**Find a request by its identifier.*/
    @Override
    public Optional<CererePrietenie> findOne(Long  id){
        if(id==null){
            throw new IllegalArgumentException("Request ID cannot be null.");
        }
        String sql= """
                SELECT *
                FROM friend_requests
                WHERE id=?
                """;
        try(Connection connection=getConnection();
        PreparedStatement statement=connection.prepareStatement(sql)){
            statement.setLong(1,id);
            try(ResultSet rs=statement.executeQuery()){
                if(rs.next()){
                    return Optional.of(createRequest(rs));
                }
                return Optional.empty();
            }
        }catch(SQLException e){
            throw new RepositoryException("Could not find request: "+e.getMessage(),e);
        }
    }
    /**Returns all persisted friend requests*/
    @Override
    public Collection<CererePrietenie> findAll(){
        List<CererePrietenie> requests=new ArrayList<>();
        String sql= """
                SELECT *
                FROM friend_requests
                ORDER BY id
                """;
        try(Connection connection=getConnection();
        PreparedStatement statement=connection.prepareStatement(sql);
        ResultSet rs=statement.executeQuery()){
            while(rs.next()){
                requests.add(createRequest(rs));
            }
            return requests;
        }catch(SQLException e){
            throw new RepositoryException("Could not load friend request: "+e.getMessage(),e);
        }
    }
    /**Deletes a request and returns the deleted entity*/
    @Override
    public CererePrietenie delete(Long id){
        if(id==null){
            throw new IllegalArgumentException("Request ID cannot be null.");
        }
        String sql= """
                DELETE FROM friend_requests
                WHERE id=?
                RETURNING *
                """;
        try(Connection connection=getConnection();
        PreparedStatement statement=connection.prepareStatement(sql)){
            statement.setLong(1,id);
            try(ResultSet rs=statement.executeQuery()){
                if(rs.next()){
                    return createRequest(rs);
                }
                return null;
            }
        }catch(SQLException e){
            throw new RepositoryException("Could not delete friend request: "+e.getMessage(),e);
        }
    }
    /**
     * Updates an existing request.
     *
     * @return null on succes, or the entity if not found
     */
    @Override
    public CererePrietenie update(CererePrietenie entity){
        if(entity==null||entity.getId()==null){
            throw new IllegalArgumentException("Invalid friend request.");
        }
        String sql= """
                UPDATE friend_requests
                SET from_id=?,to_id=?,
                status=?,date=?
                WHERE id=?
                """;
        try(Connection connection=getConnection();
        PreparedStatement statement=connection.prepareStatement(sql)){
            statement.setLong(1,entity.getFrom());
            statement.setLong(2,entity.getTo());
            statement.setString(3,entity.getStatus().name());
            statement.setTimestamp(4,Timestamp.valueOf(entity.getDate()));
            statement.setLong(5,entity.getId());
            int affectedRows=statement.executeUpdate();
            return affectedRows == 0 ? entity : null;
        }catch(SQLException e){
            throw new RepositoryException("Could not update friend request: "+e.getMessage(),e);
        }
    }
    /**Returns all requests received by a user*/
    @Override
    public List<CererePrietenie> findReceived(Long userId){
        List<CererePrietenie> requests=new ArrayList<>();
        String sql= """
                SELECT *
                FROM friend_requests
                WHERE to_id=?
                ORDER BY date DESC, id DESC
                """;
        try(Connection connection=getConnection();
        PreparedStatement statement=connection.prepareStatement(sql)){
            statement.setLong(1,userId);
            try(ResultSet rs=statement.executeQuery()){
                while(rs.next()){
                    requests.add(createRequest(rs));
                }
            }
            return requests;
        }catch(SQLException e){
            throw new RepositoryException("Could not load received requests: "+e.getMessage(),e);
        }
    }
    /**
     * Checks wheter two users have a pending request
     * in either direction.
     */
    @Override
    public boolean existsPending(Long from,Long to){
        String sql= """
                SELECT 1
                FROM friend_requests
                WHERE status='PENDING'
                AND(
                (from_id=? AND to_id=?)
                OR
                (from_id=? AND to_id=?)
                )
                """;
        try(Connection connection=getConnection();
        PreparedStatement statement=connection.prepareStatement(sql)){
            statement.setLong(1,from);
            statement.setLong(2,to);
            statement.setLong(3,to);
            statement.setLong(4,from);
            try(ResultSet rs=statement.executeQuery()){
                return rs.next();
            }
        }catch (SQLException e){
            throw new RepositoryException("Could not check pending requests: "+e.getMessage(),e);
        }
    }
    /**
     * Resolves a pending request atomically and creates
     * a friendship if the request is approved.
     */
    @Override
    public void resolvedRequest(Long requestId,Long recipientId, FriendRequestStatus status){
        if(status!=FriendRequestStatus.APPROVED && status != FriendRequestStatus.REJECTED){
            throw new IllegalArgumentException("Invalid response status.");
        }
        String updateSql= """
                UPDATE friend_requests
                SET status=?
                WHERE id=?
                AND to_id=?
                AND status='PENDING'
                RETURNING from_id,to_id
                """;
        String friendshipSql = """
                INSERT INTO friendships
                (id1, id2, friends_from)
                VALUES (?, ?, CURRENT_TIMESTAMP)
                ON CONFLICT (id1, id2) DO NOTHING
                """;
        try(Connection connection=getConnection()){
            connection.setAutoCommit(false);
            try{
                long from;
                long to;
                try(PreparedStatement statement=connection.prepareStatement(updateSql)){
                    statement.setString(1,status.name());
                    statement.setLong(2,requestId);
                    statement.setLong(3,recipientId);
                    try(ResultSet rs=statement.executeQuery()){
                        if(!rs.next()){
                            throw new IllegalArgumentException("Request is not pending or "+"does not belong to this user.");
                        }
                        from=rs.getLong("from_id");
                        to=rs.getLong("to_id");
                    }
                }
                if(status==FriendRequestStatus.APPROVED){
                    try(PreparedStatement statement=connection.prepareStatement(friendshipSql)){
                        statement.setLong(1,Math.min(from,to));
                        statement.setLong(2,Math.max(from,to));
                        statement.executeUpdate();
                    }
                }
                connection.commit();
            }catch(SQLException | RuntimeException e){
                connection.rollback();
                throw e;
            }
        }catch(SQLException e){
            throw new RepositoryException("Could not resolve friend request: "+e.getMessage(),e);
        }
    }
}
