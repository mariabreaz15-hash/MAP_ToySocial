package controller;
import domain.User;
import domain.CererePrietenie;
import domain.FriendRequestStatus;
import exceptions.ValidationException;
import exceptions.RepositoryException;
import service.SocialNetworkService;
import util.paging.Page;
import utils.observer.Observer;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.io.IOException;
import service.RaportService;
/**
 * Controls the main social network window.
 */
public class MainController implements Observer{
    private SocialNetworkService service;
    private RaportService raportService;
    private int pageSize;
    private int usersPageNumber=0;
    private int friendsPageNumber=0;
    private long usersTotalPages=0;
    private long friendsTotalPages=0;
    private User currentUser;
    private boolean refreshing=false;
    private final ObservableList<User> usersModel=FXCollections.observableArrayList();
    private final ObservableList<User> friendsModel=FXCollections.observableArrayList();
    private final ObservableList<CererePrietenie> requestsModel=FXCollections.observableArrayList();
    @FXML
    private TableView<User> usersTable;
    @FXML
    private TableColumn<User,Long> userIdColumn;
    @FXML
    private TableColumn<User,String> firstNameColumn;
    @FXML
    private TableColumn<User,String> lastNameColumn;
    @FXML
    private TableView<User> friendsTable;
    @FXML
    private TableColumn<User, Long> friendIdColumn;
    @FXML
    private TableColumn<User,String> friendNameColumn;
    @FXML
    private TableView<CererePrietenie> requestsTable;
    @FXML
    private TableColumn<CererePrietenie,Long> requestFromColumn;
    @FXML
    private TableColumn<CererePrietenie,String> requestStatusColumn;
    @FXML
    private TableColumn<CererePrietenie,String> requestDateColumn;
    @FXML
    private Label usersPageLabel;
    @FXML
    private Label friendsPageLabel;
    @FXML
    private Label currentUserLabel;
    @FXML
    private Button previousUsersButton;
    @FXML
    private Button nextUsersButton;
    @FXML
    private Button previousFriendsButton;
    @FXML
    private Button nextFriendsButton;
    /**
     * Initializes table columns and selection listeners.
     */
    @FXML
    private void initialize(){
        userIdColumn.setCellValueFactory(data->new ReadOnlyObjectWrapper<>(
                data.getValue().getId()
        ));
        firstNameColumn.setCellValueFactory(data->new ReadOnlyStringWrapper(
                data.getValue().getFirstName()
        ));
        lastNameColumn.setCellValueFactory(data->new ReadOnlyStringWrapper(
                data.getValue().getLastName()
        ));
        friendIdColumn.setCellValueFactory(data->new ReadOnlyObjectWrapper<>(
                data.getValue().getId()
        ));
        friendNameColumn.setCellValueFactory(data->new ReadOnlyStringWrapper(
                data.getValue().getFirstName()+" "
                +data.getValue().getLastName()
        ));
        requestFromColumn.setCellValueFactory(data->new ReadOnlyObjectWrapper<>(
                data.getValue().getFrom()
        ));
        requestStatusColumn.setCellValueFactory(data->new ReadOnlyStringWrapper(
                data.getValue().getStatus().name()
        ));
        requestDateColumn.setCellValueFactory(data->new ReadOnlyStringWrapper(
                data.getValue().getDate().toString()
        ));
        usersTable.setItems(usersModel);
        friendsTable.setItems(friendsModel);
        requestsTable.setItems(requestsModel);
        usersTable.getSelectionModel().selectedItemProperty()
                .addListener((observable,oldUser,newUser)->{
                    if(refreshing){
                        return;
                    }
                    currentUser=newUser;
                    friendsPageNumber=0;
                    refreshCurrentUser();
                });
    }
    /**
     * Injects the services and pagination configuration.
     */
    public void setService(SocialNetworkService service, int pageSize){
        this.service = service;
        this.pageSize = pageSize;
        service.addObserver(this);
        update();
    }
    /** Unregisters the controller from the service. */
    public void dispose() {
        service.removeObserver(this);
    }
    /** Calculates the number of available pages. */
    private long calculateTotalPages(long total) {
        return total / pageSize + (total % pageSize == 0 ? 0 : 1);
    }
    /**Reloads the current users page.*/
    private void loadUsers(){
        Page<User> page=service.getUsersPage(usersPageNumber,pageSize);
        usersTotalPages=calculateTotalPages(page.getTotalNumberOfElements());
        if(usersTotalPages==0){
            usersPageNumber=0;
        }else if(usersPageNumber>=usersTotalPages){
            usersPageNumber=(int)(usersTotalPages-1);
            page=service.getUsersPage(usersPageNumber,pageSize);
        }
        Long selectedId=currentUser==null
                ? null
                : currentUser.getId();
        refreshing=true;
        try{
            usersModel.setAll(page.getElementsOnPage());
            usersTable.getSelectionModel().clearSelection();
            currentUser=null;
            if(selectedId!=null){
                for(User user:usersModel){
                    if(selectedId.equals(user.getId())){
                        currentUser=user;
                        usersTable.getSelectionModel().select(user);
                        break;
                    }
                }
            }
        }finally{
            refreshing=false;
        }
        usersPageLabel.setText(usersTotalPages==0
        ? "Pagina 0 din 0" : "Pagina "+(usersPageNumber+1)
        +" din "+usersTotalPages);
        previousUsersButton.setDisable(usersPageNumber==0);
        nextUsersButton.setDisable(usersPageNumber+1>=usersTotalPages);
    }
    /** Reloads the current user's friends page. */
    private void loadFriends() {
        Page<User> page = service.getFriendsPage(currentUser.getId(), friendsPageNumber, pageSize);
        friendsTotalPages = calculateTotalPages(page.getTotalNumberOfElements());
        if (friendsTotalPages == 0) {
            friendsPageNumber = 0;
        } else if (friendsPageNumber >= friendsTotalPages) {
            friendsPageNumber = (int) (friendsTotalPages - 1);
            page = service.getFriendsPage(currentUser.getId(), friendsPageNumber, pageSize);
        }
        friendsModel.setAll(page.getElementsOnPage());
        friendsPageLabel.setText(friendsTotalPages == 0
                        ? "Pagina 0 din 0" : "Pagina " + (friendsPageNumber + 1)
                        + " din " + friendsTotalPages
        );
        previousFriendsButton.setDisable(friendsPageNumber == 0);
        nextFriendsButton.setDisable(friendsPageNumber + 1 >= friendsTotalPages);
    }
    /**Refreshes the selected user's friends and requests.*/
    private void refreshCurrentUser(){
        try{
            if(currentUser==null){
                currentUserLabel.setText("Select a user");
                friendsModel.clear();
                requestsModel.clear();
                friendsPageNumber=0;
                friendsTotalPages=0;
                friendsPageLabel.setText("Pagina 0 din 0");
                previousFriendsButton.setDisable(true);
                nextFriendsButton.setDisable(true);
                return;
            }
            currentUserLabel.setText(
                    "Current user: "
                            + currentUser.getFirstName()
                            + " "
                            + currentUser.getLastName()
            );
            loadFriends();
            requestsModel.setAll(service.getReceivedRequest(
                    currentUser.getId()
            ));
        }catch(ValidationException | RepositoryException | IllegalArgumentException e){
            MessageAlert.showErrorMessage(e.getMessage());
        }
    }
    /**Reloads the models after a service notification*/
    @Override
    public void update(){
        try{
            loadUsers();
            refreshCurrentUser();
        }catch(ValidationException | RepositoryException | IllegalArgumentException e){
            MessageAlert.showErrorMessage(e.getMessage());
        }
    }
    /**Navigates to the previous users page.*/
    @FXML
    private void previousUsersPage(){
        if(usersPageNumber>0){
            usersPageNumber--;
            update();
        }
    }
    /**Navigates to the next users page.*/
    @FXML
    private void nextUsersPage(){
        if(usersPageNumber+1<usersTotalPages){
            usersPageNumber++;
            update();
        }
    }
    /**Navigates to the previous friends page.*/
    @FXML
    private void previousFriendsPage(){
        if(currentUser!=null && friendsPageNumber>0){
            friendsPageNumber--;
            refreshCurrentUser();
        }
    }
    /**Navigates to the next friends page.*/
    @FXML
    private void nextFriendsPage(){
        if(currentUser!=null && friendsPageNumber+1<friendsTotalPages){
            friendsPageNumber++;
            refreshCurrentUser();
        }
    }
    /**Opens the editor for editing a new user.*/
    @FXML
    private void handleAddUser(){
        showEditDialog(null);
    }
    /**Opens the editor for the selected user.*/
    @FXML
    private void handleEditUser(){
        if(currentUser==null){
            MessageAlert.showErrorMessage("Select a user first.");
            return;
        }
        showEditDialog(currentUser);
    }
    /**Deletes the selected user after confirmation.*/
    @FXML
    private void handleDeleteUser(){
        if(currentUser==null){
            MessageAlert.showErrorMessage("Select a user first.");
            return;
        }
        if(!MessageAlert.confirm("Are you sure you want to delete this user?")){
            return;
        }
        try{
            service.removeUser(currentUser.getId());
        }catch(ValidationException | RepositoryException | IllegalArgumentException e){
            MessageAlert.showErrorMessage(e.getMessage());
        }
    }
    /**Opens the modal user editor.*/
    private void showEditDialog(User user){
        try{
            FXMLLoader loader=new FXMLLoader(getClass().getResource(
                    "/views/edit-user-view.fxml"
            ));
            Parent root = loader.load();
            Stage dialogStage = new Stage();
            dialogStage.setTitle(user == null ? "Add user" : "Edit user");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(usersTable.getScene().getWindow());
            dialogStage.setScene(new Scene(root));
            dialogStage.setAlwaysOnTop(true);
            dialogStage.setOnShown(event -> {
                dialogStage.toFront();
                dialogStage.requestFocus();
            });
            EditUserController controller = loader.getController();
            controller.setService(service, dialogStage, user);
            dialogStage.showAndWait();
        }catch(IOException e){
            MessageAlert.showErrorMessage(e.getMessage());
        }
    }
    /**Sends a request from the selected user*/
    @FXML
    private void handleSendRequest(){
        if(currentUser==null){
            MessageAlert.showErrorMessage("Select a user first.");
            return;
        }
        TextInputDialog dialog=new TextInputDialog();
        dialog.initOwner(usersTable.getScene().getWindow());
        dialog.initModality(Modality.WINDOW_MODAL);
        Stage dialogStage = (Stage) dialog.getDialogPane().getScene().getWindow();
        dialogStage.setAlwaysOnTop(true);
        dialog.setOnShown(event -> {
            dialogStage.toFront();
            dialogStage.requestFocus();
        });
        dialog.setTitle("Send friend request");
        dialog.setHeaderText("Enter recipient ID");
        dialog.setContentText("User ID: ");
        dialog.showAndWait().ifPresent(value->{
            try{
                Long recipientId=Long.parseLong(value.trim());
                service.sendFriendRequest(currentUser.getId(),recipientId);
                MessageAlert.showMessage("Friend request sent.");
            }catch(ValidationException | RepositoryException | IllegalArgumentException e){
                MessageAlert.showErrorMessage(e.getMessage());
            }
        });
    }
    /**Approves the selected received request.*/
    @FXML
    private void handleApprove(){
        respond(FriendRequestStatus.APPROVED);
    }
    /**Rejects the selected received request.*/
    @FXML
    private void handleReject(){
        respond(FriendRequestStatus.REJECTED);
    }
    /**Responds to the selected friend request*/
    private void respond(FriendRequestStatus status){
        CererePrietenie request = requestsTable.getSelectionModel()
                        .getSelectedItem();
        if (currentUser == null || request == null) {
            MessageAlert.showErrorMessage("Select a friend request first.");
            return;
        }
        try {
            service.respondToRequest(request.getId(),
                    currentUser.getId(), status
            );
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(e.getMessage());
        }
    }
    /**
     * Sets the report service.
     *
     * @param raportService the report service
     */
    public void setRaportService(RaportService raportService){
        this.raportService=raportService;
    }
    /**
     * Opens the reports window for the selected user.
     */
    @FXML
    private void handleReports(){
        User selectedUser=usersTable.getSelectionModel()
                .getSelectedItem();
        if(selectedUser==null){
            MessageAlert.showErrorMessage("Please select a user first.");
            return;
        }
        try{
            FXMLLoader loader=new FXMLLoader(getClass().getResource(
                    "/views/raport-view.fxml"
            ));
            Parent root=loader.load();
            RaportController controller=loader.getController();
            controller.setService(raportService,
                    selectedUser);
            Stage stage=new Stage();
            stage.setTitle("Social Network Reports");
            stage.initOwner(usersTable.getScene().getWindow());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setScene(new Scene(root));
            stage.setAlwaysOnTop(true);
            stage.setOnShown(event->{
                stage.toFront();
                stage.requestFocus();
            });
            stage.showAndWait();
        }catch(IOException e){
            MessageAlert.showErrorMessage("Could not open reports: "+e.getMessage());
        }
    }
}
