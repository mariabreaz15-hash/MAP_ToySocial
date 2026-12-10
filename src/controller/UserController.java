package controller;
import domain.*;
import service.*;
import exceptions.RepositoryException;
import exceptions.ValidationException;
import exceptions.ServiceException;
import util.paging.Page;
import utils.events.*;
import utils.observer.EventObserver;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Modality;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletionException;
/**
 * Controls an authenticated user's social network window.
 */
public class UserController {
    private SocialNetworkService socialService;
    private CererePrietenieService requestService;
    private MessageService messageService;
    private RaportService raportService;
    private User currentUser;
    private User selectedFriend;
    private Message selectedReply;
    private Stage stage;
    private int pageSize;
    private int pageNumber = 0;
    private int totalPages = 1;
    private boolean disposed = false;
    private boolean refreshingFriends = false;
    private List<User> selectedRecipients = List.of();
    private final List<ChatItem> pendingItems = new ArrayList<>();
    private final Set<Long> unreadSenders = new HashSet<>();
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");
    private final ObservableList<User> friendsModel = FXCollections.observableArrayList();
    private final ObservableList<CererePrietenie> requestsModel = FXCollections.observableArrayList();
    private final ObservableList<ChatItem> chatModel = FXCollections.observableArrayList();
    private final EventObserver<MessageEvent> messageObserver = this::onMessageEvent;
    private final EventObserver<FriendRequestEvent> requestObserver = this::onFriendRequestEvent;
    @FXML
    private Label currentUserLabel;
    @FXML
    private Label pageLabel;
    @FXML
    private Label requestsLabel;
    @FXML
    private Label chatLabel;
    @FXML
    private Label replyLabel;
    @FXML
    private Label recipientsLabel;
    @FXML
    private Label unreadMessagesLabel;
    @FXML
    private Button previousButton;
    @FXML
    private Button nextButton;
    @FXML
    private ListView<User> friendsList;
    @FXML
    private ListView<CererePrietenie> requestsList;
    @FXML
    private ListView<ChatItem> chatList;
    @FXML
    private TextArea messageField;
    /**
     * Initializes graphical models and cell factories.
     */
    @FXML
    private void initialize(){
        friendsList.setItems(friendsModel);
        requestsList.setItems(requestsModel);
        chatList.setItems(chatModel);
        configureFriendsList();
        configureRequestsList();
        configureChatList();
        friendsList.getSelectionModel().selectedItemProperty()
                .addListener((observable,oldValue,newValue)->{
                    if(!refreshingFriends){
                        selectFriend(newValue);
                    }
                });
        friendsList.setOnMouseClicked(event->{
            User friend=friendsList.getSelectionModel().getSelectedItem();
            if(!refreshingFriends && friend!=null){
                if(selectedFriend==null || !selectedFriend.getId()
                        .equals(friend.getId())){
                    selectFriend(friend);
                }
            }
        });
    }
    /**
     * Configures the authenticated user and shared services.
     */
    public void setServices(SocialNetworkService socialService,CererePrietenieService requestService,MessageService messageService,RaportService raportService,User currentUser,int pageSize,Stage stage){
        this.socialService = socialService;
        this.requestService = requestService;
        this.messageService = messageService;
        this.raportService = raportService;
        this.currentUser = currentUser;
        this.pageSize = pageSize;
        this.stage = stage;
        currentUserLabel.setText(fullName(currentUser));
        loadUnreadMessages();
        loadFriends();
        loadRequests();
        messageService.addObserver(messageObserver);
        requestService.addObserver(requestObserver);
    }
    /**
     * Returns the user's full name.
     */
    private String fullName(User user) {
        return user.getFirstName() + " " + user.getLastName();
    }
    /**
     * Displays friend names and unread message indicators.
     */
    private void configureFriendsList(){
        friendsList.setCellFactory(list->new ListCell<>(){
            @Override
            protected void updateItem(User user,boolean empty){
                super.updateItem(user,empty);
                if(empty || user==null){
                    setText(null);
                }else{
                    String indicator=unreadSenders.contains(user.getId())? " [New message]"
                            :"";
                    setText(fullName(user)+indicator);
                }
            }
        });
    }
    /**
     * Displays the sender of each pending friend request.
     */
    private void configureRequestsList(){
        requestsList.setCellFactory(list->new ListCell<>(){
            @Override
            protected void updateItem(CererePrietenie request, boolean empty){
                super.updateItem(request,empty);
                if(empty || request==null){
                    setText(null);
                }else{
                    setText("From user ID: "+request.getFrom()+" | "+request.getDate()
                            .format(TIME_FORMAT));
                }
            }
        });
    }
    /**
     * Displays message content, sender, time and reply.
     */
    private void configureChatList(){
        chatList.setCellFactory(list->new ListCell<>(){
            @Override
            protected void updateItem(ChatItem item,boolean empty){
                super.updateItem(item,empty);
                if(empty || item==null){
                    setText(null);
                    setGraphic(null);
                    return;
                }
                Message message=item.getMessage();
                String time=item.getStatus().isEmpty()? message.getDate().format(TIME_FORMAT)
                        :item.getStatus();
                Label header = new Label(fullName(message.getFrom())
                                + " | " + time
                );
                header.setStyle("-fx-font-weight: bold;");
                VBox content = new VBox(5);
                content.getChildren().add(header);
                if(message.getReply()!=null){
                    Label reply=new Label("Re: "+message.getReply().getText());
                    reply.setWrapText(true);
                    reply.setStyle("-fx-text-fill: grey;"+"-fx-font-style: italic;");
                    content.getChildren().add(reply);
                }
                Label text=new Label(message.getText());
                text.setWrapText(true);
                text.maxWidthProperty().bind(list.widthProperty().subtract(60));
                content.getChildren().add(text);
                if(message.getFrom().getId().equals(currentUser.getId())){
                    content.setStyle("-fx-background-color: #dcebcd;"+"-fx-padding: 10;"
                    +"-fx-background-radius: 8;");
                }else{
                    content.setStyle("-fx-background-color: #eeeeee;"
                    +"-fx-padding: 10;"+"-fx-background-radius: 8;");
                }
                setText(null);
                setGraphic(content);
            }
        });
    }
    /**
     * Loads only the current page of friends.
     */
    private void loadFriends(){
        Page<User> page=socialService.getFriendsPage(currentUser.getId(),pageNumber,
                pageSize);
        totalPages=Math.max(1,
                (int)Math.ceil(page.getTotalNumberOfElements()
                /(double)pageSize));
        if(pageNumber>=totalPages){
            pageNumber = totalPages - 1;
            page=socialService.getFriendsPage(currentUser.getId(),
                    pageNumber,pageSize);
        }
        refreshingFriends = true;
        try {
            friendsModel.setAll(page.getElementsOnPage());
            if (selectedFriend != null) {
                friendsModel.stream().filter(user -> user.getId()
                                .equals(selectedFriend.getId())).findFirst()
                        .ifPresent(user -> friendsList.getSelectionModel()
                                        .select(user));
            }
        } finally {
            refreshingFriends = false;
        }
        pageLabel.setText("Pagina " + (pageNumber + 1)
                        + " din " + totalPages);
        previousButton.setDisable(pageNumber == 0);
        nextButton.setDisable(pageNumber >= totalPages - 1);
    }
    /**
     * Loads the previous page.
     */
    @FXML
    private void handlePrevious(){
        if(pageNumber>0){
            pageNumber--;
            loadFriends();
        }
    }
    /**
     * Loads the next page.
     */
    @FXML
    private void handleNext(){
        if(pageNumber<totalPages-1){
            pageNumber++;
            loadFriends();
        }
    }
    /**
     * Loads pending friend requests received by the user.
     */
    private void loadRequests(){
        List<CererePrietenie> pending=requestService.getReceivedRequest(currentUser.getId())
                .stream().filter(request->
                        request.getStatus()==FriendRequestStatus.PENDING)
                .toList();
        requestsModel.setAll(pending);
        requestsLabel.setText("Cereri noi ("+pending.size()+")");
    }
    /**
     * Loads the conversation with the selected friend.
     *
     * @param friend the selected friend
     */
    private void selectFriend(User friend) {
        System.out.println("=== SELECT FRIEND ===");
        selectedFriend = friend;
        selectedReply = null;
        replyLabel.setText("");
        chatModel.clear();
        if (friend == null) {
            System.out.println("Friend is null");
            selectedRecipients = List.of();
            recipientsLabel.setText("");
            chatLabel.setText("Select a friend");
            return;
        }
        System.out.println("Current user ID: "
                + currentUser.getId());

        System.out.println("Selected friend ID: "
                + friend.getId());
        selectedRecipients = List.of(friend);
        chatLabel.setText("Chat — " + fullName(friend));
        recipientsLabel.setText("To: " + fullName(friend));
        try {
            System.out.println("Loading conversation...");
            List<Message> messages = messageService.getConversation(currentUser.getId(),
                            friend.getId()
                    );
            System.out.println(
                    "Current user: " + currentUser.getId());

            System.out.println(
                    "Selected friend: " + friend.getId());

            System.out.println(
                    "Messages loaded: " + messages.size());

            messages.forEach(message ->
                    System.out.println(
                            message.getId() + " | "
                                    + message.getText()));
            List<ChatItem> items = messages.stream().map(message -> new ChatItem(message, ""))
                    .toList();
            chatModel.setAll(items);
            System.out.println("Chat model size: "
                    + chatModel.size());
            pendingItems.stream().filter(item ->
                            belongsToConversation(item.getMessage())).forEach(chatModel::add);
            System.out.println("Chat list size: "
                    + chatList.getItems().size());
            messageService.markAsRead(currentUser.getId(),
                    friend.getId());
            unreadSenders.remove(friend.getId());
            refreshUnreadIndicators();
            //sortChat();
            System.out.println("Conversation loaded successfully");
        } catch (RuntimeException e) {
            e.printStackTrace();
            MessageAlert.showErrorMessage(e.getMessage());
        }
    }
    /**
     * Checks whether a message belongs to the open conversation.
     */
    private boolean belongsToConversation(Message message) {
        if (selectedFriend == null) {
            return false;
        }
        Long sender = message.getFrom().getId();
        Long me = currentUser.getId();
        Long friend = selectedFriend.getId();
        boolean sentByMe = sender.equals(me) && message.getTo().stream()
                        .anyMatch(user -> user.getId().equals(friend));
        boolean receivedFromFriend = sender.equals(friend)
                        && message.getTo().stream().anyMatch(user ->
                                user.getId().equals(me));
        return sentByMe || receivedFromFriend;
    }
    /**
     * Maintains chronological order in the conversation.
     */
    private void sortChat() {
        FXCollections.sort(chatModel, Comparator.comparing(
                item -> item.getMessage().getDate()));
        if (!chatModel.isEmpty()) {
            chatList.scrollTo(chatModel.size() - 1);
        }
    }
    /**
     * Allows the user to select multiple message recipients.
     */
    @FXML
    private void handleRecipients() {
        try {
            List<User> allFriends = new ArrayList<>();
            int page = 0;
            Page<User> result;
            do {
                result = socialService.getFriendsPage(currentUser.getId(), page, pageSize);
                allFriends.addAll(result.getElementsOnPage());
                page++;
            } while ((long) page * pageSize < result.getTotalNumberOfElements());
            if (allFriends.isEmpty()) {
                MessageAlert.showMessage("You have no friends.");
                return;
            }
            Dialog<List<User>> dialog = new Dialog<>();
            dialog.initOwner(stage);
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setTitle("Select recipients");
            ListView<User> list = new ListView<>(FXCollections.observableArrayList(allFriends));
            list.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
            selectedRecipients.forEach(user -> list.getSelectionModel().select(user));
            dialog.getDialogPane().setContent(list);
            dialog.getDialogPane().getButtonTypes().addAll(
                    ButtonType.OK,
                    ButtonType.CANCEL
            );
            dialog.setResultConverter(button -> button == ButtonType.OK
                            ? List.copyOf(list.getSelectionModel().getSelectedItems())
                            : null);
            dialog.showAndWait().ifPresent(recipients -> {
                selectedRecipients = recipients;
                selectedReply = null;
                replyLabel.setText("");
                recipientsLabel.setText(
                        "To: " + recipients.stream().map(this::fullName)
                                .reduce((a, b) -> a + ", " + b).orElse("No recipients"));
            });
        } catch (RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(e.getMessage());
        }
    }
    /**
     * Selects a received message as the reply target.
     */
    @FXML
    private void handleReply(){
        ChatItem item=chatList.getSelectionModel().getSelectedItem();
        if(item==null){
            MessageAlert.showMessage("Select a message first.");
            return;
        }
        Message message=item.getMessage();
        boolean received=message.getTo().stream().anyMatch(user->user.getId()
                .equals(currentUser.getId()));
        if(message.getId()==null || message.getFrom().getId()
                .equals(currentUser.getId()) || !received){
            MessageAlert.showErrorMessage("You can only reply to received messages.");
            return;
        }
        selectedReply=message;
        selectedRecipients=List.of(message.getFrom());
        replyLabel.setText("Reply to: "+message.getText());
        recipientsLabel.setText("To: "+fullName(message.getFrom()));
        messageField.requestFocus();
    }
    /**
     * Cancels the selected reply.
     */
    @FXML
    private void handleCancelReply(){
        selectedReply=null;
        replyLabel.setText("");
    }
    /**
     * Sends a message asynchronously to the selected recipients.
     * Displays the message immediately with a pending status
     * and updates it when the sending operation is completed.
     */
    @FXML
    private void handleSend() {
        String text = messageField.getText().trim();
        if (text.isEmpty()) {
            MessageAlert.showErrorMessage("Message cannot be empty.");
            return;
        }
        List<User> recipients = List.copyOf(selectedRecipients);
        if (recipients.isEmpty()) {
            MessageAlert.showErrorMessage("Select at least one recipient.");
            return;
        }
        Long replyId=selectedReply==null? null
        :selectedReply.getId();
        Message reply = selectedReply;
        Message temporaryMessage = new Message(null,
                currentUser, recipients,
                text, LocalDateTime.now(),
                selectedReply
        );
        ChatItem item = new ChatItem(temporaryMessage,
                "Se trimite..."
        );
        pendingItems.add(item);
        //Sending a message to a single friend.
        if(recipients.size()==1){
            User recipient=recipients.get(0);
            if(selectedFriend==null || !selectedFriend.getId()
                    .equals(recipient.getId())){
                selectFriend(recipient);
                refreshingFriends=true;
                try{
                    friendsList.getSelectionModel().clearSelection();
                    friendsModel.stream().filter(friend->friend.getId()
                            .equals(recipient.getId())).findFirst()
                            .ifPresent(friend->friendsList.getSelectionModel()
                                    .select(friend));
                }finally{
                    refreshingFriends=false;
                }
            }
            chatLabel.setText("Chat - "+fullName(recipient));
            if(!chatModel.contains(item)){
                chatModel.add(item);
            }
            sortChat();
        }else{
            //Sending a message to multiple friends.
            if (belongsToConversation(temporaryMessage)) {
                chatModel.add(item);
                sortChat();
            } else {
                selectedFriend=null;
                refreshingFriends=true;
                try{
                    friendsList.getSelectionModel().clearSelection();
                }finally{
                    refreshingFriends=false;
                }
                chatLabel.setText("Outgoing message — "
                        + recipients.stream().map(this::fullName)
                        .reduce((a, b) -> a + ", " + b).orElse(""));
                /**selectedFriend = null;
                refreshingFriends = true;
                try {
                    friendsList.getSelectionModel().clearSelection();
                } finally {
                    refreshingFriends = false;
                }*/
                chatModel.setAll(item);
            }
        }
        //Clear the message input and the selected reply.
        messageField.clear();
        handleCancelReply();
        //selectedReply = null;
        //replyLabel.setText("");
        List<Long> recipientIds = recipients.stream().map(User::getId)
                .toList();
        //Long replyId = reply == null ? null
                //: reply.getId();
        //Send the message asynchronously.
        messageService.sendAsync(currentUser.getId(),
                        recipientIds, text,
                        replyId
                ).thenAccept(savedMessage -> Platform.runLater(() -> {
                            if (disposed) {
                                return;
                            }
                            item.markSent(savedMessage);
                            pendingItems.remove(item);
                            //Avoid displaying the same message twice.
                            chatModel.removeIf(other->other!=item
                            && Objects.equals(other.getMessage().getId(),
                                    savedMessage.getId()));
                            if(belongsToConversation(savedMessage) && !chatModel.contains(item)){
                                chatModel.add(item);
                            }
                            chatList.refresh();
                            sortChat();
                        })
                )
                .exceptionally(error -> {
                    Platform.runLater(() -> {
                        if (disposed) {
                            return;
                        }
                        item.markFailed();
                        pendingItems.remove(item);
                        chatList.refresh();
                        Throwable cause = error.getCause()!=null? error.getCause()
                                : error;
                        /**if (error instanceof CompletionException && error.getCause() != null) {
                            cause = error.getCause();
                        }*/
                        MessageAlert.showErrorMessage("Could not send message: "
                                        + cause.getMessage());
                    });
                    return null;
                });
    }
    /**
     * Handles incoming message events without reloading
     * the conversation.
     *
     * @param event the message event
     */
    private void onMessageEvent(MessageEvent event){
        Platform.runLater(()->{
            if(disposed){
                return;
            }
            Message message=event.message();
            Long me=currentUser.getId();
            boolean sentByMe=message.getFrom().getId().equals(me);
            boolean receivedByMe=message.getTo().stream().anyMatch(user->user.getId().equals(me));
            if(!sentByMe && !receivedByMe){
                return;
            }
            if(sentByMe && pendingItems.stream().anyMatch(item->
                    item.getMessage().getId()==null && item.getStatus()
                            .equals("Se trimite...") && item.getMessage().getText()
                            .trim().equals(message.getText())
            && item.getMessage().getTo().equals(message.getTo()))){
                // The sender's callback updates its pending item.
                return;
            }
            if(belongsToConversation(message)){
                boolean alreadyDisplayed=chatModel.stream().anyMatch(item->
                        Objects.equals(item.getMessage().getId(),
                                message.getId()));
                if(!alreadyDisplayed){
                    chatModel.add(new ChatItem(message, ""));
                    sortChat();
                }
                if (receivedByMe) {
                    try {
                        messageService.markAsRead(me,
                                message.getFrom().getId());
                        unreadSenders.remove(message.getFrom().getId());
                        refreshUnreadIndicators();
                    } catch (RepositoryException e) {
                        MessageAlert.showErrorMessage(e.getMessage());
                    }
                }
            }else if (receivedByMe) {
                unreadSenders.add(message.getFrom().getId());
                refreshUnreadIndicators();
            }
        });
    }
    /**
     * Sends a friend request from the authenticated user.
     */
    @FXML
    private void handleSendRequest(){
        TextInputDialog dialog=new TextInputDialog();
        dialog.initOwner(stage);
        dialog.setTitle("Send friend request");
        dialog.setHeaderText("Enter the recipient's user ID");
        dialog.showAndWait().ifPresent(value->{
            try{
                Long recipientId=Long.parseLong(value.trim());
                socialService.sendFriendRequest(currentUser.getId(),recipientId);
                MessageAlert.showMessage("Friend request sent");
            }catch(RepositoryException | ValidationException | IllegalArgumentException e){
                MessageAlert.showErrorMessage(e.getMessage());
            }
        });
    }
    /**
     * Approves the selected friend request.
     */
    @FXML
    private void handleApprove(){
        respondToSelectedRequest(FriendRequestStatus.APPROVED);
    }
    /**
     * Rejects the selected friend request.
     */
    @FXML
    private void handleReject(){
        respondToSelectedRequest(FriendRequestStatus.REJECTED);
    }
    /**
     * Resolves the selected request.
     */
    private void respondToSelectedRequest(FriendRequestStatus status){
        CererePrietenie request=requestsList.getSelectionModel().getSelectedItem();
        if(request==null){
            MessageAlert.showMessage("Select a friend request first.");
            return;
        }
        try{
            socialService.respondToRequest(request.getId(),currentUser.getId(),status);
        }catch(RepositoryException | ValidationException | IllegalArgumentException e){
            MessageAlert.showErrorMessage(e.getMessage());
        }
    }
    /**
     * Updates only the parts of the window affected by a request event.
     */
    private void onFriendRequestEvent(FriendRequestEvent event){
        Platform.runLater(()->{
            if(disposed){
                return;
            }
            CererePrietenie request=event.request();
            Long me=currentUser.getId();
            boolean sender=request.getFrom().equals(me);
            boolean recipient=request.getTo().equals(me);
            if(!sender && !recipient){
                return;
            }
            try{
                if(recipient){
                    loadRequests();
                }
                if(event.type()==FriendRequestEventType.APPROVED){
                    loadFriends();
                }
            }catch(RepositoryException | ValidationException | IllegalArgumentException e){
                MessageAlert.showErrorMessage(e.getMessage());
            }
        });
    }
    /**
     * Opens reports for the authenticated user.
     */
    @FXML
    private void handleReports(){
        try{
            FXMLLoader loader=new FXMLLoader(getClass().getResource(
                    "/views/raport-view.fxml"
            ));
            Parent root=loader.load();
            RaportController controller=loader.getController();
            controller.setService(raportService,currentUser);
            Stage reportStage=new Stage();
            reportStage.initOwner(stage);
            reportStage.initModality(Modality.WINDOW_MODAL);
            reportStage.setTitle("Social Network Reports");
            reportStage.setScene(new Scene(root));
            reportStage.show();
        }catch(IOException | RepositoryException | IllegalArgumentException e){
            MessageAlert.showErrorMessage(e.getMessage());
        }
    }
    /**
     * Unregisters the controller from application events.
     */
    public void dispose(){
        if(disposed){
            return;
        }
        disposed=true;
        messageService.removeObserver(messageObserver);
        requestService.removeObserver(requestObserver);
    }
    /**
     * Loads persistent unread messages indicators.
     */
    private void loadUnreadMessages(){
        unreadSenders.clear();
        unreadSenders.addAll(messageService.getUnreadSenders(
                currentUser.getId()
        ));
        refreshUnreadIndicators();
    }
    /**
     * Updates unread conversation indicators.
     */
    private void refreshUnreadIndicators() {
        unreadMessagesLabel.setText("Conversații necitite ("
                        + unreadSenders.size() + ")");
        friendsList.refresh();
    }
}
