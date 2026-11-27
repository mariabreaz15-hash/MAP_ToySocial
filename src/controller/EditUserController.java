package controller;
import domain.User;
import exceptions.RepositoryException;
import exceptions.ValidationException;
import service.SocialNetworkService;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/**
 * Handles the creation and editing of users.
 */
public class EditUserController {
    @FXML
    private TextField firstNameField;
    @FXML
    private TextField lastNameField;
    private SocialNetworkService service;
    private Stage dialogStage;
    private User user;
    /**
     * Configures the editor with its dependencies.
     *
     * @param service social network service
     * @param dialogStage editor window
     * @param user selected user, or null when adding
     */
    public void setService(SocialNetworkService service, Stage dialogStage, User user){
        this.service=service;
        this.dialogStage=dialogStage;
        this.user=user;
        if(user!=null){
            firstNameField.setText(user.getFirstName());
            lastNameField.setText(user.getLastName());
        }
    }
    /**Saves a new or modified user.*/
    @FXML
    private void handleSave(){
        String firstName=firstNameField.getText().trim();
        String lastName=lastNameField.getText().trim();
        try{
            if(user==null){
                service.addUser(firstName,lastName);
            }else{
                service.updateUser(user.getId(),firstName,lastName);
            }
            dialogStage.close();
        }catch(ValidationException | RepositoryException | IllegalArgumentException e){
            MessageAlert.showErrorMessage(e.getMessage());
        }
    }
    /**Closes the editor without saving*/
    @FXML
    private void handleCancel(){
        dialogStage.close();
    }
}
