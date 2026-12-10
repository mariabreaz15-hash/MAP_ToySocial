package controller;
import domain.User;
import service.AuthenticationService;
import service.SocialNetworkService;
import service.CererePrietenieService;
import service.MessageService;
import service.RaportService;
import exceptions.RepositoryException;
import exceptions.ValidationException;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import java.io.IOException;

/**
 * Controls the login window and opens the user sessions.
 */
public class LoginController {
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    private AuthenticationService authenticationService;
    private SocialNetworkService socialService;
    private CererePrietenieService requestService;
    private MessageService messageService;
    private RaportService raportService;
    private int pageSize;
    /**
     * Configures the shared application services.
     */
    public void setServices(AuthenticationService authenticationService,SocialNetworkService socialService,CererePrietenieService requestService,MessageService messageService,RaportService raportService,int pageSize){
        this.authenticationService=authenticationService;
        this.socialService=socialService;
        this.requestService=requestService;
        this.messageService=messageService;
        this.raportService=raportService;
        this.pageSize=pageSize;
    }
    /**
     * Authenticates a user and opens a new session window.
     */
    @FXML
    private void handleLogin(){
        System.out.println("1. Login button pressed");
        try{
            User user=authenticationService.login(usernameField.getText(),passwordField.getText());
            System.out.println("2. Authentication successful");
            FXMLLoader loader=new FXMLLoader(getClass().getResource(
                    "/views/user-view.fxml"
            ));
            System.out.println("3. Loading user-view.fxml");
            Parent root=loader.load();
            System.out.println("4. FXML loaded successfully");
            UserController controller=loader.getController();
            Stage stage=new Stage();
            stage.setTitle(user.getFirstName()+" "
            +user.getLastName());
            stage.setScene(new Scene(root, 1100, 700));
            System.out.println("5. Scene created");
            controller.setServices(socialService,requestService,messageService,raportService,user,pageSize,stage);
            System.out.println("6. Services initialized");
            stage.setOnCloseRequest(event->controller.dispose());
            stage.setOnHidden(event->controller.dispose());
            stage.centerOnScreen();
            stage.setAlwaysOnTop(true);
            stage.show();
            stage.toFront();
            stage.requestFocus();
            System.out.println("7. User window displayed");
            passwordField.clear();
            usernameField.clear();
        }catch(IOException | RepositoryException | ValidationException | IllegalArgumentException e){
            e.printStackTrace();
            MessageAlert.showErrorMessage(e.getMessage());
        }
    }
}
