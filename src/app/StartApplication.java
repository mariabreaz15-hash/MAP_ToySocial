package app;
import controller.LoginController;
import controller.MainController;
import controller.MessageAlert;
import domain.User;
import domain.Friendship;
import domain.Tuple;
import repository.*;
import service.*;
import validation.UserValidator;
import validation.FriendshipValidator;
import validation.Validator;
import exceptions.RepositoryException;
import exceptions.ValidationException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
/**
 * JavaFX entry point for the social network application.
 */
public class StartApplication extends Application{
    //private MainController controller;
    private ExecutorService executor;
    /**
     * Creates shared repositories, services and the login window.
     */
    @Override
    public void start(Stage primaryStage) {
        try {
            //MessageAlert.setOwner(primaryStage);
            RepositoryFactory factory = new RepositoryFactory();
            if (!factory.isDatabaseMode()) {
                throw new IllegalStateException("The JavaFX application requires " + "DATABASE mode.");
            }
            Validator<User> additionalValidation = user -> {
                if (user.getFirstName().length() > 50) {
                    throw new ValidationException("First name cannot exceed " + "50 characters.");
                }
            };
            Validator<User> userValidator = new UserValidator().andThen(additionalValidation);
            Repository<Long, User> users = factory.createUtilizatorRepository(userValidator);
            Repository<Tuple<Long, Long>, Friendship> friendships = factory.createPrietenieRepository(new FriendshipValidator(users));
            CererePrietenieDbRepository requests = factory.createCererePrietenieRepository();
            AuthenticationRepository authenticationRepository=factory.createAuthenticationRepository();
            MessageRepository messageRepository=factory.createMessageRepository();
            executor=Executors.newSingleThreadExecutor();
            CererePrietenieService requestService=new CererePrietenieService(users,friendships,requests);
            SocialNetworkService socialService = new SocialNetworkService(users, friendships, requestService);
            RaportService raportService=new RaportService(users, friendships,requests);
            AuthenticationService authenticationService=new AuthenticationService(authenticationRepository);
            MessageService messageService=new MessageService(messageRepository,users,friendships,executor);
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/login-view.fxml"));
            Parent root = loader.load();
            LoginController controller=loader.getController();
            controller = loader.getController();
            controller.setServices(authenticationService,socialService,requestService,messageService,raportService,factory.getPageSize());
            //controller.setService(socialService, factory.getPageSize());
            //controller.setRaportService(raportService);
            primaryStage.setTitle("Toy Social Network - Login");
            primaryStage.setScene(new Scene(root, 400, 320));
            MessageAlert.setOwner(primaryStage);
            //primaryStage.setWidth(1050);
            //primaryStage.setHeight(650);
            //primaryStage.setIconified(false);
            primaryStage.centerOnScreen();
            //primaryStage.setAlwaysOnTop(true);
            primaryStage.show();
            primaryStage.toFront();
            primaryStage.requestFocus();
            //System.out.println("Window showing: " + primaryStage.isShowing());
            //System.out.println("Window width: " + primaryStage.getWidth());
            //System.out.println("Window height: " + primaryStage.getHeight());
            //System.out.println("Window X: " + primaryStage.getX());
            //System.out.println("Window Y: " + primaryStage.getY());
        } catch (IOException | RepositoryException | ValidationException | IllegalArgumentException | IllegalStateException e) {
            e.printStackTrace();
            MessageAlert.showErrorMessage("Could not start application: " + e.getMessage());
        }
    }
    /**
     * Releases the shared executor on application shutdown.
     */
    @Override
    public void stop() {
        if (executor != null) {
            executor.shutdown();
        }
    }
    /** Launches the JavaFX application. */
    public static void main(String[] args) {
        launch(args);
    }
}
