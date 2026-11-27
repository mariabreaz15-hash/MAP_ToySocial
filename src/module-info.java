module toysocial{
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.postgresql.jdbc;
    exports app;
    opens controller to javafx.fxml;
}
