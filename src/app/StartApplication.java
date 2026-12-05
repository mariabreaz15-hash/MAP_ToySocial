package app;
import controller.MainController;
import controller.MessageAlert;
import domain.User;
import domain.Friendship;
import domain.Tuple;
import repository.Repository;
import repository.RepositoryFactory;
import repository.CererePrietenieDbRepository;
import service.SocialNetworkService;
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
import service.RaportService;
import service.CererePrietenieService;
/**
 * JavaFX entry point for the social network application.
 */
public class StartApplication extends Application{
    private MainController controller;
    /**
     * Creates repositories, services and the main window.
     */
    @Override
    public void start(Stage primaryStage) {
        try {
            MessageAlert.setOwner(primaryStage);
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
            CererePrietenieService cererePrietenieService=new CererePrietenieService(users,friendships,requests);
            SocialNetworkService service = new SocialNetworkService(users, friendships, cererePrietenieService);
            RaportService raportService=new RaportService(users, friendships,requests);
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/main-view.fxml"));
            Parent root = loader.load();
            controller = loader.getController();
            controller.setService(service, factory.getPageSize());
            controller.setRaportService(raportService);
            primaryStage.setTitle("Toy Social Network");
            primaryStage.setScene(new Scene(root, 1050, 650));
            primaryStage.setWidth(1050);
            primaryStage.setHeight(650);
            primaryStage.setIconified(false);
            primaryStage.centerOnScreen();
            primaryStage.setAlwaysOnTop(true);
            primaryStage.show();
            primaryStage.toFront();
            primaryStage.requestFocus();
            System.out.println("Window showing: " + primaryStage.isShowing());
            System.out.println("Window width: " + primaryStage.getWidth());
            System.out.println("Window height: " + primaryStage.getHeight());
            System.out.println("Window X: " + primaryStage.getX());
            System.out.println("Window Y: " + primaryStage.getY());
        } catch (IOException | RepositoryException | ValidationException | IllegalArgumentException | IllegalStateException e) {
            MessageAlert.showErrorMessage("Could not start application: " + e.getMessage());
        }
    }
    /** Releases controller subscriptions on shutdown. */
    @Override
    public void stop() {
        if (controller != null) {
            controller.dispose();
        }
    }
    /** Launches the JavaFX application. */
    public static void main(String[] args) {
        launch(args);
    }
}
