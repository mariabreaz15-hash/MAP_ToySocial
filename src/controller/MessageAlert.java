package controller;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.Modality;

/**
 * Displays application messages using JavaFx alerts.
 */
public final class MessageAlert {
    private static Window owner;
    /**
     * Sets the parent window for application alerts.
     */
    public static void setOwner(Window window) {
        owner = window;
    }
    /**
     * Configures the owner and modality of an alert.
     */
    private static void configureAlert(Alert alert) {
        if (owner != null && owner.getScene()!=null) {
            alert.initOwner(owner);
            alert.initModality(Modality.WINDOW_MODAL);
        }
        Stage stage = (Stage) alert.getDialogPane().getScene().getWindow();
        stage.setAlwaysOnTop(true);
        alert.setOnShown(event -> {
            stage.toFront();
            stage.requestFocus();
        });
    }
    private MessageAlert(){

    }
    /**Displays an error message.*/
    public static void showErrorMessage(String message){
        Alert alert=new Alert(Alert.AlertType.ERROR);
        configureAlert(alert);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    /** Displays an informational message. */
    public static void showMessage(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        configureAlert(alert);
        alert.setTitle("Information");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    /**Requests confirmation from the user.*/
    public static boolean confirm(String message){
        Alert alert=new Alert(Alert.AlertType.CONFIRMATION);
        configureAlert(alert);
        alert.setTitle("Confirmation");
        alert.setHeaderText(null);
        alert.setContentText(message);
        return alert.showAndWait().filter(ButtonType.OK::equals)
                .isPresent();
    }
}
