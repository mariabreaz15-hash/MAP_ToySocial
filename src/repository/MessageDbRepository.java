package repository;
import domain.Message;
import domain.User;
import exceptions.RepositoryException;
import java.sql.*;
import java.util.*;

/**
 * JDBC implementation of message persistence.
 */
public class MessageDbRepository implements MessageRepository {
    private final String url;
    private final String username;
    private final String password;
    /**
     * Creates the message repository.
     */
    public MessageDbRepository(String url,String username,String password){
        this.url=url;
        this.username=username;
        this.password=password;
    }
    /**
     * Opens a database connection.
     */
    private Connection getConnection() throws SQLException{
        return DriverManager.getConnection(url,username,password);
    }
    /**
     * Saves a message and all its recipients atomically.
     */
    @Override
    public Message save(Message message){
        String messageSql= """
                INSERT INTO messages
                (from_id,text,date,reply_to)
                VALUES(?,?,?,?)
                RETURNING id
                """;
        String recipientSql= """
                INSERT INTO message_recipients
                (message_id,to_id)
                VALUES(?,?)
                """;
        try(Connection connection=getConnection()){
            connection.setAutoCommit(false);
            try{
                long messageId;
                try(PreparedStatement statement=connection.prepareStatement(messageSql)){
                    statement.setLong(1,message.getFrom().getId());
                    statement.setString(2,message.getText());
                    statement.setTimestamp(3,Timestamp.valueOf(message.getDate()));
                    if(message.getReply()==null){
                        statement.setNull(4,Types.BIGINT);
                    }else{
                        statement.setLong(4,message.getReply().getId());
                    }
                    try(ResultSet rs=statement.executeQuery()){
                        if(!rs.next()){
                            throw new SQLException("Message ID was not generated.");
                        }
                        messageId=rs.getLong("id");
                    }
                }
                try(PreparedStatement statement=connection.prepareStatement(recipientSql)){
                    for(User recipient:message.getTo()){
                        statement.setLong(1,messageId);
                        statement.setLong(2,recipient.getId());
                        statement.addBatch();
                    }
                    statement.executeBatch();
                }
                connection.commit();
                return new Message(messageId,message.getFrom(),message.getTo(),message.getText(),message.getDate(),message.getReply());
            }catch(SQLException | RuntimeException e){
                connection.rollback();
                throw e;
            }
        }catch (SQLException e){
            throw new RepositoryException("Could not save message: "+e.getMessage(),e);
        }
    }
    /**
     * Base query containing message, sender, recipient
     * and original message information.
     */
    private static final String BASE_QUERY = """
            SELECT
                m.id AS message_id,
                m.text AS message_text,
                m.date AS message_date,
                s.id AS sender_id,
                s.first_name AS sender_first,
                s.last_name AS sender_last,
                r.id AS recipient_id,
                r.first_name AS recipient_first,
                r.last_name AS recipient_last,
                p.id AS reply_id,
                p.text AS reply_text,
                p.date AS reply_date,
                ps.id AS reply_sender_id,
                ps.first_name AS reply_sender_first,
                ps.last_name AS reply_sender_last
            FROM messages m
            JOIN users s
                ON s.id = m.from_id
            JOIN message_recipients mr
                ON mr.message_id = m.id
            JOIN users r
                ON r.id = mr.to_id
            LEFT JOIN messages p
                ON p.id = m.reply_to
            LEFT JOIN users ps
                ON ps.id = p.from_id
            """;
    /**
     * Returns the conversation using a single SELECT.
     */
    @Override
    public List<Message> findConversation(Long firstId,Long secondId){
        String sql=BASE_QUERY+ """
                WHERE(
                m.from_id=?
                AND EXISTS(
                SELECT 1
                FROM message_recipients x
                WHERE x.message_id=m.id
                AND x.to_id=?
                )
                )
                OR (
                m.from_id=?
                AND EXISTS(
                SELECT 1
                FROM message_recipients x
                WHERE x.message_id=m.id
                AND x.to_id=?
                )
                )
                ORDER BY m.date,m.id,r.id
                """;
        try(Connection connection=getConnection();
        PreparedStatement statement=connection.prepareStatement(sql)){
            statement.setLong(1,firstId);
            statement.setLong(2,secondId);
            statement.setLong(3,secondId);
            statement.setLong(4,firstId);
            try(ResultSet rs=statement.executeQuery()){
                return readMessages(rs);
            }
        }catch(SQLException e){
            throw new RepositoryException("Could not load conversation: "+e.getMessage(),e);
        }
    }
    /**
     * Finds a message by its ID.
     */
    @Override
    public Optional<Message> findOne(Long id){
        String sql=BASE_QUERY+ """
                WHERE m.id=?
                ORDER BY r.id
                """;
        try(Connection connection=getConnection();
        PreparedStatement statement=connection.prepareStatement(sql)){
            statement.setLong(1,id);
            try(ResultSet rs=statement.executeQuery()){
                return readMessages(rs).stream().findFirst();
            }
        }catch(SQLException e){
            throw new RepositoryException("Could not find message: "+e.getMessage(),e);
        }
    }
    /**
     * Groups SQL rows belonging to the same message.
     */
    private List<Message> readMessages(ResultSet rs) throws SQLException{
        Map<Long,Message> messages=new LinkedHashMap<>();
        Map<Long,List<User>> recipients=new LinkedHashMap<>();
        while(rs.next()){
            long id=rs.getLong("message_id");
            User recipient=new User(rs.getLong("recipient_id"),rs.getString("recipient_first"),rs.getString("recipient_last"));
            recipients.computeIfAbsent(id,key->new ArrayList<>())
                    .add(recipient);
            if(!messages.containsKey(id)){
                User sender=new User(rs.getLong("sender_id"),rs.getString("sender_first"),rs.getString("sender_last"));
                Long replyId=rs.getObject("reply_id",Long.class);
                Message reply=null;
                if(replyId!=null){
                    User replySender=new User(rs.getLong("reply_sender_id"),rs.getString("reply_sender_first"),rs.getString("reply_sender_last"));
                    reply=new Message(replyId,replySender,List.of(),rs.getString("reply_text"),rs.getTimestamp("reply_date").toLocalDateTime(),null);
                }
                messages.put(id,new Message(id,sender,List.of(),rs.getString("message_text"),rs.getTimestamp("message_date").toLocalDateTime(),reply));
            }
        }
        return messages.values().stream().map(message->new Message(
                message.getId(),
                message.getFrom(),
                recipients.get(message.getId()),
                message.getText(),
                message.getDate(),
                message.getReply()
        ))
                .toList();
    }
    /**
     * Returns the senders of unread messages.
     */
    @Override
    public Set<Long> findUnreadSenders(Long userId){
        String sql = """
            SELECT DISTINCT m.from_id
            FROM messages m
            JOIN message_recipients mr
            ON m.id = mr.message_id
            WHERE mr.to_id = ?
            AND mr.is_read = FALSE
            """;
        Set<Long> senders = new HashSet<>();
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    senders.add(rs.getLong("from_id"));
                }
            }
            return senders;
        } catch (SQLException e) {
            throw new RepositoryException("Could not load unread messages: "
                            + e.getMessage(), e);
        }
    }
    /**
     * Marks messages received from a sender as read.
     */
    @Override
    public void markAsRead(Long userId, Long senderId) {
        String sql = """
            UPDATE message_recipients mr
            SET is_read = TRUE
            FROM messages m
            WHERE mr.message_id = m.id
                AND mr.to_id = ?
                AND m.from_id = ?
                AND mr.is_read = FALSE
            """;
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, senderId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Could not mark messages as read: "
                            + e.getMessage(), e);
        }
    }
}
