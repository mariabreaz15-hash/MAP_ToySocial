package controller;
import domain.User;
import domain.raport.*;
import service.RaportService;
import exceptions.RepositoryException;
import exceptions.ValidationException;
import javafx.fxml.FXML;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.scene.control.*;
import javafx.scene.chart.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import javafx.scene.Node;
import javafx.scene.Group;
import javafx.scene.text.Text;
import javafx.scene.layout.StackPane;
import javafx.geometry.Pos;
/**
 * Controls the graphical social network reports window.
 */
public class RaportController {
    private RaportService service;
    private User currentUser;
    private static final DateTimeFormatter DATE_FORMAT=DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    //R1
    @FXML
    private Label currentUserLabel;
    @FXML
    private DatePicker fromDate;
    @FXML
    private DatePicker toDate;
    @FXML
    private TableView<HistoryEntry> historyTable;
    @FXML
    private TableColumn<HistoryEntry,String> historyDateColumn;
    @FXML
    private TableColumn<HistoryEntry,String> historyTypeColumn;
    @FXML
    private TableColumn<HistoryEntry,String> historyUserColumn;
    @FXML
    private TableColumn<HistoryEntry,String> historyStatusColumn;
    //R2
    @FXML
    private Spinner<Integer> topSpinner;
    @FXML
    private TableView<UserStat> topTable;
    @FXML
    private TableColumn<UserStat,Long> topIdColumn;
    @FXML
    private TableColumn<UserStat,String> topNameColumn;
    @FXML
    private TableColumn<UserStat,Long> topCountColumn;
    //R3
    @FXML
    private TableView<FriendSuggestion> suggestionsTable;
    @FXML
    private TableColumn<FriendSuggestion,Long> suggestionsIdColumn;
    @FXML
    private TableColumn<FriendSuggestion,String> suggestionNameColumn;
    @FXML
    private TableColumn<FriendSuggestion,Long>  mutualFriendsColumn;
    //R4
    @FXML
    private PieChart requestsChart;
    @FXML
    private BarChart<String,Number> friendshipsChart;
    @FXML
    private CategoryAxis monthAxis;
    @FXML
    private NumberAxis friendshipCountAxis;
    /**
     * Configures the report service and the current user.
     *
     * @param service the report service
     * @param currentUser the selected user
     */
    public void setService(RaportService service,User currentUser){
        this.service=service;
        this.currentUser=currentUser;
        currentUserLabel.setText("Current user: "+fullName(currentUser));
    }
    /**
     * Returns the full name of a user.
     *
     * @param user the user
     * @return the full name
     */
    private String fullName(User user){
        return user.getFirstName()+" "+user.getLastName();
    }
    /**
     * Initializes the graphical components.
     */
    @FXML
    private void initialize(){
        initializeHistoryTable();
        initializeTopTable();
        initializeSuggestionsTable();
        topSpinner.setValueFactory(new SpinnerValueFactory
                .IntegerSpinnerValueFactory(1,1000,
                5));
        fromDate.setValue(LocalDate.now().withDayOfMonth(1));
        toDate.setValue(LocalDate.now());
    }
    /**
     * Configures the history table columns.
     */
    private void initializeHistoryTable(){
        historyDateColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                        cell.getValue().date()
                                .format(DATE_FORMAT)
                )
        );
        historyTypeColumn.setCellValueFactory(cell->new ReadOnlyStringWrapper(
                cell.getValue().type()
        ));
        historyUserColumn.setCellValueFactory(cell->new ReadOnlyStringWrapper(
                cell.getValue().otherUser()
        ));
        historyStatusColumn.setCellValueFactory(cell->new ReadOnlyStringWrapper(
                cell.getValue().status()
        ));
    }
    /**
     * Configures the top users table columns.
     */
    private void initializeTopTable(){
        topIdColumn.setCellValueFactory(cell->new ReadOnlyObjectWrapper<>(
                cell.getValue().user().getId()
        ));
        topNameColumn.setCellValueFactory(cell->new ReadOnlyStringWrapper(
                fullName(cell.getValue().user())
        ));
        topCountColumn.setCellValueFactory(cell->new ReadOnlyObjectWrapper<>(
                        cell.getValue().nrPrieteni()
        ));
    }
    /**
     * Configures the friendship suggestions table.
     */
    private void initializeSuggestionsTable(){
        suggestionsIdColumn.setCellValueFactory(cell->new ReadOnlyObjectWrapper<>(
                cell.getValue().user().getId()
        ));
        suggestionNameColumn.setCellValueFactory(cell->new ReadOnlyStringWrapper(
                fullName(cell.getValue().user())
        ));
        mutualFriendsColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(
                        cell.getValue().mutualFriends()
        ));
    }
    /**
     * Generates the chronological history report.
     */
    @FXML
    private void handleHistory(){
        LocalDate from=fromDate.getValue();
        LocalDate to=toDate.getValue();
        historyTable.getItems().clear();
        if(from==null||to==null){
            MessageAlert.showErrorMessage("Please select both dates.");
            return;
        }
        if(from.isAfter(to)){
            MessageAlert.showErrorMessage("Start date cannot be after end date.");
            return;
        }
        try{
            List<HistoryEntry> result=service.getHistory(currentUser.getId(),
                    from,to);
            historyTable.setItems(FXCollections.observableArrayList(result));
            if(result.isEmpty()){
                MessageAlert.showMessage("No activity in the selected period");
            }
        }catch(RepositoryException | ValidationException | IllegalArgumentException e){
            MessageAlert.showErrorMessage(e.getMessage());
        }
    }
    /**
     * Generates the top N users report.
     */
    @FXML
    private void handleTopUsers(){
        try{
            List<UserStat> result=service.getTopUsers(topSpinner.getValue());
            topTable.setItems(FXCollections.observableArrayList(result));
            if(result.isEmpty()){
                MessageAlert.showMessage("No users available.");
            }
        }catch(RepositoryException | ValidationException | IllegalArgumentException e){
            MessageAlert.showErrorMessage(e.getMessage());
        }
    }
    /**
     * Generates friendship suggestions.
     */
    @FXML
    private void handleSuggestions(){
        try{
            List<FriendSuggestion> result=service.getFriendSuggestions(currentUser.getId());
            suggestionsTable.setItems(FXCollections.observableArrayList(result));
            if(result.isEmpty()){
                MessageAlert.showMessage("No friendship suggestions available.");
            }
        }catch(RepositoryException | ValidationException | IllegalArgumentException e){
            MessageAlert.showErrorMessage(e.getMessage());
        }
    }

    /**
     * Generates and displays the statistical charts.
     */
    @FXML
    private void handleStatistics() {
        try {
            StatisticsReport result = service.getStatistics(currentUser.getId());
            // PieChart
            List<PieChart.Data> pieData = result.requestStats().stream().map(stat -> new PieChart.Data(
                                    stat.status().name() + " (" + stat.count() + ")",
                                    stat.count()
                            ))
                            .collect(Collectors.toList());
            requestsChart.setData(FXCollections.observableArrayList(pieData));
            // BarChart
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("New friendships");
            List<XYChart.Data<String, Number>> barData = result.friendshipStats().stream().sorted((s1, s2) ->
                                    s1.month().compareTo(s2.month())).map(stat -> new XYChart.Data<String, Number>(
                                    stat.month().toString(), stat.count()
                            ))
                            .collect(Collectors.toList());
            series.getData().setAll(barData);
            // Configure the chart
            configureFriendshipChart(series);
            // Display the chart
            friendshipsChart.getData().setAll(List.of(series));
            // Check whether the report is empty
            boolean noRequests = result.requestStats().stream().allMatch(stat -> stat.count() == 0);
            boolean noFriendships = result.friendshipStats().isEmpty();
            if (noRequests && noFriendships) {
                MessageAlert.showMessage("No statistical activity available.");
            }
        } catch (RepositoryException | ValidationException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(e.getMessage());
        }
    }

    /**
     * Configures the axes of the monthly friendship chart.
     *
     * @param series the monthly friendship statistics
     */
    private void configureFriendshipChart(XYChart.Series<String, Number> series) {
        friendshipsChart.setAnimated(false);
        monthAxis.setAnimated(false);
        monthAxis.setAutoRanging(true);
        long maxCount = series.getData().stream().mapToLong(data -> data.getYValue().longValue())
                .max().orElse(0);
        friendshipCountAxis.setAnimated(false);
        friendshipCountAxis.setAutoRanging(false);
        friendshipCountAxis.setLowerBound(0);
        friendshipCountAxis.setUpperBound(Math.max(2, maxCount + 1));
        friendshipCountAxis.setTickUnit(Math.max(1, Math.ceil(maxCount / 10.0)));
        monthAxis.setTickLabelRotation(series.getData().size() > 6 ? -45 : 0);
    }
    /**
     * Displays the friendship count on each chart bar.
     *
     * @param series the monthly friendship statistics.
     */
    private void addBarLabels(XYChart.Series<String,Number> series){
        series.getData().stream().forEach(data->{
            Text label=new Text(String.valueOf(data.getYValue()));
            label.setStyle("-fx-font-size: 13px;"+
                    "-fx-font-weight: bold;");
            StackPane bar=new StackPane(label);
            bar.getStyleClass().addAll("chart-bar",
                    "series0","default-color0");
            StackPane.setAlignment(label,Pos.TOP_CENTER);
            label.setTranslateY(-18);
            data.setNode(bar);
        });
    }
}