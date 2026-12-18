package gui.fx;

import ds.PriorityQueue;
import ds.SinglyLinkedList;
import ds.DoublyLinkedList;
import ds.BinaryTree;
import ds.HashTable;
import gui.AppContext;
import engine.ExpressionConverter;
import engine.ExpressionEvaluator;
import engine.ExpressionTree;
import engine.InvestigationManager;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.FileChooser;
import model.Alert;
import model.Role;
import model.Severity;
import model.User;
import util.ReportGenerator;

/** JavaFX dashboard controller with navigation and operational workspaces. */
public class DashboardController {
    private static class RuleVariable {
        private final String key;
        private final StringProperty name;
        private final StringProperty value;

        RuleVariable(String key, String name, String value) {
            this.key = key;
            this.name = new SimpleStringProperty(name);
            this.value = new SimpleStringProperty(value);
        }

        StringProperty nameProperty() { return name; }
        StringProperty valueProperty() { return value; }
        String getKey() { return key; }
        String getName() { return name.get(); }
        String getValue() { return value.get(); }
    }

    private final AppContext context;
    private final Stage stage;
    private Button selectedNav;

    @FXML private VBox sidebar;
    @FXML private StackPane contentHost;
    @FXML private Label pageTitle;
    @FXML private Label pageSubtitle;
    @FXML private Label userNameLabel;
    @FXML private Label roleLabel;
    @FXML private Button usersButton;
    @FXML private Button simulationButton;
    @FXML private Button demoButton;
    @FXML private Button saveButton;
    @FXML private Button loadButton;

    public DashboardController(AppContext context, Stage stage) {
        this.context = context;
        this.stage = stage;
    }

    @FXML
    private void initialize() {
        userNameLabel.setText(context.currentUser.getUsername());
        roleLabel.setText(context.currentUser.getRole().name());
        usersButton.setVisible(context.currentUser.canManageUsers());
        usersButton.setManaged(context.currentUser.canManageUsers());
        showOverview();
    }

    private void select(Button button) {
        if (selectedNav != null) selectedNav.getStyleClass().remove("selected");
        selectedNav = button;
        if (button != null && !button.getStyleClass().contains("selected")) button.getStyleClass().add("selected");
    }

    @FXML private void showOverview() {
        setSelectedByText("Overview");
        setPage("Security Overview", "Monitor operational activity and threat status");
        VBox page = pageContainer();

        GridPane metrics = new GridPane();
        metrics.getStyleClass().add("metrics-grid");
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(25);
        metrics.getColumnConstraints().add(c1);
        metrics.getColumnConstraints().add(c1);
        metrics.getColumnConstraints().add(c1);
        metrics.getColumnConstraints().add(c1);

        int open = 0;
        int critical = 0;
        for (Alert alert : context.allAlerts) {
            if ("OPEN".equals(alert.getStatus())) open++;
            if (alert.getSeverity() == Severity.CRITICAL) critical++;
        }
        metrics.add(metricCard("TOTAL EVENTS", String.valueOf(context.totalEventsProcessed), "primary"), 0, 0);
        metrics.add(metricCard("TOTAL ALERTS", String.valueOf(context.allAlerts.size()), ""), 1, 0);
        metrics.add(metricCard("OPEN ALERTS", String.valueOf(open), "warning"), 2, 0);
        metrics.add(metricCard("CRITICAL ALERTS", String.valueOf(critical), "critical"), 3, 0);

        GridPane feeds = new GridPane();
        feeds.getStyleClass().add("metrics-grid");
        ColumnConstraints left = new ColumnConstraints();
        left.setPercentWidth(50);
        feeds.getColumnConstraints().add(left);
        feeds.getColumnConstraints().add(left);

        feeds.add(feedCard("Recent events", recentEvents()), 0, 0);
        feeds.add(feedCard("System activity", systemActivity()), 1, 0);
        page.getChildren().addAll(metrics, feeds);
        contentHost.getChildren().setAll(page);
    }

    private VBox pageContainer() {
        VBox page = new VBox();
        page.getStyleClass().add("page-container");
        page.setFillWidth(true);
        return page;
    }

    private VBox metricCard(String label, String value, String valueClass) {
        VBox card = new VBox();
        card.getStyleClass().addAll("metric-card");
        Label labelNode = new Label(label);
        labelNode.getStyleClass().add("metric-label");
        Label valueNode = new Label(value);
        valueNode.getStyleClass().add("metric-value");
        if (!valueClass.isEmpty()) valueNode.getStyleClass().add(valueClass);
        card.getChildren().addAll(labelNode, valueNode);
        GridPane.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private VBox feedCard(String title, ListView<String> list) {
        VBox card = new VBox(10);
        card.getStyleClass().add("panel-card");
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("panel-title");
        list.setPrefHeight(230);
        card.getChildren().addAll(titleLabel, list);
        return card;
    }

    private ListView<String> recentEvents() {
        ObservableList<String> items = FXCollections.observableArrayList();
        for (int i = 0; i < context.recentBuffer.size(); i++) {
            items.add(context.recentBuffer.get(i).toString());
        }
        ListView<String> list = new ListView<>(items);
        list.getStyleClass().add("dashboard-feed");
        list.setPlaceholder(feedEmptyState(
                "No events yet. Run a simulation or demo scenario to populate this feed."));
        return list;
    }

    private ListView<String> systemActivity() {
        ObservableList<String> items = FXCollections.observableArrayList();
        for (String entry : context.systemLog) items.add(entry);
        ListView<String> list = new ListView<>(items);
        list.getStyleClass().add("dashboard-feed");
        list.setPlaceholder(feedEmptyState("System activity will appear here."));
        return list;
    }

    private Label feedEmptyState(String message) {
        Label placeholder = new Label(message);
        placeholder.getStyleClass().add("feed-empty-state");
        placeholder.setWrapText(true);
        placeholder.setAlignment(Pos.CENTER);
        placeholder.setMaxWidth(280);
        return placeholder;
    }

    @FXML private void showAlerts() {
        setSelectedByText("Alert Center");
        setPage("Alert Center", "Review and manage prioritized security alerts");
        VBox page = pageContainer();

        VBox toolbar = new VBox(10);
        toolbar.getStyleClass().add("alert-toolbar");
        HBox filterFields = new HBox(12);
        filterFields.setAlignment(Pos.CENTER_LEFT);
        ComboBox<String> severity = new ComboBox<>();
        severity.getItems().addAll("ALL", "CRITICAL", "HIGH", "MEDIUM", "LOW");
        severity.setValue("ALL");
        severity.setPrefWidth(170);
        severity.setMinWidth(155);
        ComboBox<String> status = new ComboBox<>();
        status.getItems().addAll("ALL", "OPEN", "IN_PROGRESS", "RESOLVED", "FALSE_POSITIVE");
        status.setValue("ALL");
        status.setPrefWidth(205);
        status.setMinWidth(180);
        TextField ip = new TextField();
        ip.setPromptText("IP prefix");
        ip.setPrefWidth(240);
        ip.setMinWidth(180);

        Label severityLabel = new Label("Severity");
        severityLabel.getStyleClass().add("field-label");
        VBox severityFilter = new VBox(6, severityLabel, severity);
        Label statusLabel = new Label("Status");
        statusLabel.getStyleClass().add("field-label");
        VBox statusFilter = new VBox(6, statusLabel, status);
        Label ipLabel = new Label("IP prefix");
        ipLabel.getStyleClass().add("field-label");
        VBox ipFilter = new VBox(6, ipLabel, ip);
        HBox.setHgrow(ipFilter, Priority.ALWAYS);
        ipFilter.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(ip, Priority.ALWAYS);
        ip.setMaxWidth(Double.MAX_VALUE);
        filterFields.getChildren().addAll(severityFilter, statusFilter, ipFilter);

        TableView<Alert> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        TableColumn<Alert, Integer> id = new TableColumn<>("ID");
        id.setCellValueFactory(new PropertyValueFactory<>("id"));
        TableColumn<Alert, Severity> severityColumn = new TableColumn<>("Severity");
        severityColumn.setCellValueFactory(new PropertyValueFactory<>("severity"));
        TableColumn<Alert, String> ipColumn = new TableColumn<>("Source IP");
        ipColumn.setCellValueFactory(new PropertyValueFactory<>("sourceIp"));
        TableColumn<Alert, String> statusColumn = new TableColumn<>("Status");
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        TableColumn<Alert, String> description = new TableColumn<>("Description");
        description.setCellValueFactory(new PropertyValueFactory<>("description"));
        table.getColumns().add(id);
        table.getColumns().add(severityColumn);
        table.getColumns().add(ipColumn);
        table.getColumns().add(statusColumn);
        table.getColumns().add(description);

        Runnable refresh = () -> {
            ObservableList<Alert> rows = FXCollections.observableArrayList();
            PriorityQueue<Alert> queue = new PriorityQueue<>();
            for (Alert alert : context.allAlerts) queue.enqueue(alert);
            while (!queue.isEmpty()) {
                Alert alert = queue.dequeue();
                if (!"ALL".equals(severity.getValue()) && alert.getSeverity().name().equals(severity.getValue()) == false) continue;
                if (!"ALL".equals(status.getValue()) && !alert.getStatus().equals(status.getValue())) continue;
                if (!ip.getText().trim().isEmpty() && !alert.getSourceIp().startsWith(ip.getText().trim())) continue;
                rows.add(alert);
            }
            table.setItems(rows);
        };
        severity.setOnAction(e -> refresh.run());
        status.setOnAction(e -> refresh.run());
        ip.textProperty().addListener((obs, oldValue, newValue) -> refresh.run());

        Button progress = new Button("Mark in progress");
        Button resolved = new Button("Resolve");
        Button falsePositive = new Button("False positive");
        progress.getStyleClass().add("secondary-button");
        resolved.getStyleClass().add("secondary-button");
        falsePositive.getStyleClass().add("secondary-button");
        boolean canInvestigate = context.currentUser.canInvestigate();
        progress.setDisable(!canInvestigate);
        resolved.setDisable(!canInvestigate);
        falsePositive.setDisable(!canInvestigate);
        progress.setMinWidth(165);
        falsePositive.setMinWidth(145);
        progress.setOnAction(e -> changeStatus(table, "IN_PROGRESS", refresh));
        resolved.setOnAction(e -> changeStatus(table, "RESOLVED", refresh));
        falsePositive.setOnAction(e -> changeStatus(table, "FALSE_POSITIVE", refresh));

        HBox actions = new HBox(10, progress, resolved, falsePositive);
        actions.setAlignment(Pos.CENTER_LEFT);
        toolbar.getChildren().addAll(filterFields, actions);
        VBox panel = new VBox(12);
        panel.getStyleClass().add("panel-card");
        table.setPrefHeight(470);
        panel.getChildren().addAll(toolbar, table);
        page.getChildren().add(panel);
        refresh.run();
        contentHost.getChildren().setAll(page);
    }

    private void changeStatus(TableView<Alert> table, String newStatus, Runnable refresh) {
        Alert alert = table.getSelectionModel().getSelectedItem();
        if (alert == null) {
            showInfo("Select an alert before changing status.");
            return;
        }
        if (!context.currentUser.canInvestigate()) {
            showInfo("Your role cannot change alert status.");
            return;
        }
        String oldStatus = alert.getStatus();
        Task<model.Investigation> task = new Task<model.Investigation>() {
            @Override
            protected model.Investigation call() throws Exception {
                return context.alertDao.persistInvestigationAction(context.currentUser, alert,
                        "Status: " + oldStatus + " -> " + newStatus, newStatus);
            }
        };
        setWorkspaceBusy(true);
        table.setDisable(true);
        task.setOnSucceeded(event -> {
            context.investigationManager.recordAction(alert, task.getValue());
            context.addLog("Alert #" + alert.getId() + " changed to " + newStatus);
            refresh.run();
            table.setDisable(false);
            setWorkspaceBusy(false);
        });
        task.setOnFailed(event -> {
            table.setDisable(false);
            setWorkspaceBusy(false);
            showInfo("Could not persist status: " + task.getException().getMessage());
        });
        new Thread(task, "alert-status-update").start();
    }

    @FXML private void showInvestigations() {
        setSelectedByText("Investigations");
        setPage("Investigations", "Investigate alerts, document findings, and track status changes");
        VBox page = pageContainer();
        ComboBox<Alert> alerts = new ComboBox<>();
        for (Alert alert : context.allAlerts) alerts.getItems().add(alert);
        TextArea details = new TextArea();
        details.setEditable(false);
        details.setPrefHeight(160);
        TextArea history = new TextArea();
        history.setEditable(false);
        history.setWrapText(true);
        history.setPrefHeight(160);
        TextArea note = new TextArea();
        note.setPromptText("Document the investigation finding...");
        note.setPrefHeight(120);
        TextArea ipSummary = new TextArea();
        ipSummary.setEditable(false);
        ipSummary.setPrefHeight(180);
        ComboBox<String> status = new ComboBox<>();
        status.getItems().addAll("OPEN", "IN_PROGRESS", "RESOLVED", "FALSE_POSITIVE");
        Button addNote = new Button("Add note");
        Button undo = new Button("Undo");
        Button investigate = new Button("Investigate IP");
        Button previousHistory = new Button("Previous");
        Button nextHistory = new Button("Next");
        addNote.getStyleClass().add("primary-button");
        undo.getStyleClass().add("secondary-button");
        investigate.getStyleClass().add("secondary-button");
        previousHistory.getStyleClass().add("secondary-button");
        nextHistory.getStyleClass().add("secondary-button");
        addNote.setDisable(!context.currentUser.canInvestigate());
        undo.setDisable(!context.currentUser.canInvestigate()
                || context.investigationManager.getUndoInfo() == null);
        status.setDisable(!context.currentUser.canInvestigate());
        DoublyLinkedList<model.Investigation> selectedHistory = new DoublyLinkedList<>();
        int[] historyIndex = {-1};

        Runnable showHistoryEntry = () -> {
            if (historyIndex[0] < 0 || historyIndex[0] >= selectedHistory.size()) {
                history.setText("No investigation history for this alert.");
            } else {
                history.setText(selectedHistory.get(historyIndex[0]).toString());
            }
            previousHistory.setDisable(historyIndex[0] <= 0);
            nextHistory.setDisable(historyIndex[0] < 0 || historyIndex[0] >= selectedHistory.size() - 1);
        };

        Runnable loadAlert = () -> {
            Alert alert = alerts.getValue();
            if (alert == null) return;
            details.setText("Alert #" + alert.getId() + "\nSeverity: " + alert.getSeverity()
                    + "\nStatus: " + alert.getStatus() + "\nSource IP: " + alert.getSourceIp()
                    + "\n\n" + alert.getDescription());
            status.setValue(alert.getStatus());
            ipSummary.clear();
            selectedHistory.clear();
            for (model.Investigation item : context.investigationManager.getHistory()) {
                if (item.getAlertId() == alert.getId()) selectedHistory.addLast(item);
            }
            historyIndex[0] = selectedHistory.size() - 1;
            showHistoryEntry.run();
        };
        alerts.setOnAction(e -> loadAlert.run());
        previousHistory.setOnAction(event -> {
            if (historyIndex[0] > 0) {
                historyIndex[0]--;
                showHistoryEntry.run();
            }
        });
        nextHistory.setOnAction(event -> {
            if (historyIndex[0] + 1 < selectedHistory.size()) {
                historyIndex[0]++;
                showHistoryEntry.run();
            }
        });
        addNote.setOnAction(e -> {
            Alert alert = alerts.getValue();
            if (alert == null) {
                showInfo("Select an alert first.");
                return;
            }
            if (!context.currentUser.canInvestigate()) {
                showInfo("Your role cannot add investigation notes.");
                return;
            }
            String text = note.getText().trim();
            if (text.isEmpty()) text = "Status changed to " + status.getValue();
            final String noteText = text;
            String selectedStatus = status.getValue();
            setWorkspaceBusy(true);
            addNote.setDisable(true);
            status.setDisable(true);
            undo.setDisable(true);
            Task<model.Investigation> task = new Task<model.Investigation>() {
                @Override
                protected model.Investigation call() throws Exception {
                    return context.alertDao.persistInvestigationAction(context.currentUser, alert,
                            noteText, selectedStatus);
                }
            };
            task.setOnSucceeded(event -> {
                context.investigationManager.recordAction(alert, task.getValue());
                context.addLog("Added investigation to alert #" + alert.getId());
                note.clear();
                history.setText(noteText);
                undo.setDisable(false);
                loadAlert.run();
                addNote.setDisable(false);
                status.setDisable(false);
                setWorkspaceBusy(false);
            });
            task.setOnFailed(event -> {
                addNote.setDisable(false);
                status.setDisable(false);
                undo.setDisable(context.investigationManager.getUndoInfo() == null);
                setWorkspaceBusy(false);
                showInfo("Could not persist investigation: " + task.getException().getMessage());
            });
            new Thread(task, "investigation-save").start();
        });
        undo.setOnAction(e -> {
            if (!context.currentUser.canInvestigate()) {
                showInfo("Your role cannot undo investigation actions.");
                return;
            }
            InvestigationManager.UndoInfo undoInfo = context.investigationManager.getUndoInfo();
            if (undoInfo == null) {
                showInfo("There is no investigation action to undo.");
                return;
            }
            setWorkspaceBusy(true);
            undo.setDisable(true);
            addNote.setDisable(true);
            status.setDisable(true);
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    context.alertDao.undoInvestigationAction(context.currentUser, undoInfo.getAlertId(),
                            undoInfo.getInvestigationId(), undoInfo.getPreviousStatus());
                    return null;
                }
            };
            task.setOnSucceeded(event -> {
                context.investigationManager.undo();
                context.addLog("Undid the last investigation action");
                undo.setDisable(context.investigationManager.getUndoInfo() == null);
                loadAlert.run();
                addNote.setDisable(false);
                status.setDisable(false);
                setWorkspaceBusy(false);
            });
            task.setOnFailed(event -> {
                undo.setDisable(false);
                addNote.setDisable(false);
                status.setDisable(false);
                setWorkspaceBusy(false);
                showInfo("Could not undo the investigation action: " + task.getException().getMessage());
            });
            new Thread(task, "investigation-undo").start();
        });
        investigate.setOnAction(e -> {
            Alert alert = alerts.getValue();
            if (alert != null) ipSummary.setText(context.investigationManager.investigateIp(alert.getSourceIp(), context.eventLog));
        });

        HBox selector = new HBox(10);
        selector.setAlignment(Pos.CENTER_LEFT);
        alerts.setPromptText("Select alert");
        alerts.setPrefWidth(360);
        selector.getChildren().addAll(new Label("Alert"), alerts);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        ColumnConstraints col = new ColumnConstraints();
        col.setPercentWidth(33.333);
        grid.getColumnConstraints().add(col);
        grid.getColumnConstraints().add(col);
        grid.getColumnConstraints().add(col);
        VBox detailCard = cardWithTitle("Alert details", details);
        VBox historyCard = cardWithTitle("History", history);
        HBox historyNavigation = new HBox(8, previousHistory, nextHistory);
        historyCard.getChildren().add(historyNavigation);
        VBox summaryCard = cardWithTitle("IP investigation", ipSummary);
        grid.add(detailCard, 0, 0);
        grid.add(historyCard, 1, 0);
        grid.add(summaryCard, 2, 0);

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.getChildren().addAll(status, addNote, undo, investigate);
        VBox noteCard = cardWithTitle("Add investigation", note);
        noteCard.getChildren().add(actions);

        page.getChildren().addAll(selector, grid, noteCard);
        contentHost.getChildren().setAll(page);
        if (!alerts.getItems().isEmpty()) {
            alerts.setValue(alerts.getItems().get(0));
            loadAlert.run();
        }
    }

    private VBox cardWithTitle(String title, Region content) {
        VBox card = new VBox(10);
        card.getStyleClass().add("panel-card");
        Label label = new Label(title);
        label.getStyleClass().add("panel-title");
        card.getChildren().addAll(label, content);
        return card;
    }

    @FXML private void showNetwork() {
        setSelectedByText("Network");
        setPage("Network Operations", "Inspect topology, traffic paths, and network matrix");
        VBox page = pageContainer();

        HBox controls = new HBox(10);
        controls.setAlignment(Pos.CENTER_LEFT);
        ComboBox<String> start = new ComboBox<>();
        ComboBox<String> end = new ComboBox<>();
        for (String name : context.topology.getNodeNames()) {
            start.getItems().add(name);
            end.getItems().add(name);
        }
        if (!start.getItems().isEmpty()) start.setValue(start.getItems().get(0));
        if (!end.getItems().isEmpty()) end.setValue(end.getItems().get(0));
        Button bfs = new Button("BFS");
        Button dfs = new Button("DFS");
        Button shortest = new Button("Shortest path");
        bfs.getStyleClass().add("secondary-button");
        dfs.getStyleClass().add("secondary-button");
        shortest.getStyleClass().add("primary-button");
        TextArea result = new TextArea();
        result.setEditable(false);
        result.setPrefHeight(90);

        int nodeCount = context.topology.getNodeNames().length;
        int columns = 6;
        int rows = Math.max(1, (nodeCount + columns - 1) / columns);
        Canvas canvas = new Canvas(Math.max(920, columns * 150), Math.max(340, rows * 86 + 24));
        Runnable draw = () -> drawTopology(canvas, null);
        bfs.setOnAction(e -> {
            SinglyLinkedList<String> order = context.topology.bfs(start.getValue());
            StringBuilder sb = new StringBuilder("BFS visit order:\n");
            for (String node : order) sb.append(node).append("  ");
            result.setText(sb.toString());
            drawTopology(canvas, order);
        });
        dfs.setOnAction(e -> {
            SinglyLinkedList<String> order = context.topology.dfs(start.getValue());
            StringBuilder sb = new StringBuilder("DFS visit order:\n");
            for (String node : order) sb.append(node).append("  ");
            result.setText(sb.toString());
            drawTopology(canvas, order);
        });
        shortest.setOnAction(e -> {
            String pathText = context.topology.shortestPath(start.getValue(), end.getValue());
            result.setText(pathText);
            int distanceLabel = pathText.lastIndexOf(" (distance:");
            if (distanceLabel < 0) {
                draw.run();
                return;
            }
            SinglyLinkedList<String> path = new SinglyLinkedList<>();
            String[] nodes = pathText.substring(0, distanceLabel).split(" -> ");
            for (String node : nodes) path.add(node);
            drawTopology(canvas, path);
        });

        controls.getChildren().addAll(new Label("Start"), start, new Label("End"), end, bfs, dfs, shortest);
        VBox graphCard = new VBox(12);
        graphCard.getStyleClass().add("panel-card");
        Label legend = new Label("Critical: red | High: orange | Medium: amber | Low: green | Blue outline: algorithm path/visit");
        graphCard.getChildren().addAll(controls, legend, canvas, cardWithTitle("Algorithm result", result));

        String[] devices = context.networkMatrix.getMostActiveDevices(12);
        TableView<ObservableList<String>> matrix = new TableView<>();
        matrix.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        matrix.setMinHeight(260);
        matrix.setPrefHeight(300);
        TableColumn<ObservableList<String>, String> sourceColumn = new TableColumn<>("Source");
        sourceColumn.setCellValueFactory(row -> new javafx.beans.property.SimpleStringProperty(row.getValue().get(0)));
        matrix.getColumns().add(sourceColumn);
        for (int i = 0; i < devices.length; i++) {
            final int cellIndex = i + 1;
            TableColumn<ObservableList<String>, String> column = new TableColumn<>(devices[i]);
            column.setPrefWidth(125);
            column.setCellValueFactory(row ->
                    new javafx.beans.property.SimpleStringProperty(row.getValue().get(cellIndex)));
            matrix.getColumns().add(column);
        }
        TableColumn<ObservableList<String>, String> totalColumn = new TableColumn<>("Total sent");
        totalColumn.setPrefWidth(100);
        totalColumn.setCellValueFactory(row ->
                new javafx.beans.property.SimpleStringProperty(row.getValue().get(row.getValue().size() - 1)));
        matrix.getColumns().add(totalColumn);
        ObservableList<ObservableList<String>> matrixRows = FXCollections.observableArrayList();
        for (String source : devices) {
            ObservableList<String> cells = FXCollections.observableArrayList();
            cells.add(source);
            for (String destination : devices) {
                cells.add(String.valueOf(context.networkMatrix.get(source, destination)));
            }
            cells.add(String.valueOf(context.networkMatrix.totalSentBy(source)));
            matrixRows.add(cells);
        }
        ObservableList<String> receivedTotals = FXCollections.observableArrayList();
        receivedTotals.add("Total received");
        for (String destination : devices) {
            receivedTotals.add(String.valueOf(context.networkMatrix.totalReceivedBy(destination)));
        }
        receivedTotals.add("-");
        matrixRows.add(receivedTotals);
        matrix.setItems(matrixRows);
        String topTalker = context.networkMatrix.getTopTalker();
        Label matrixSummary = new Label("Top talker: " + (topTalker == null ? "None" : topTalker)
                + " | Showing the " + devices.length + " most active devices");
        VBox matrixCard = cardWithTitle("Network traffic matrix", matrix);
        matrixCard.getChildren().add(1, matrixSummary);

        page.getChildren().addAll(graphCard, matrixCard);
        contentHost.getChildren().setAll(page);
        draw.run();
    }

    @FXML private void showReports() {
        setSelectedByText("Reports and Rules");
        setPage("Reports and Rule Lab", "Generate reports, evaluate detection rules, and inspect the decision tree");
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        Tab report = new Tab("Reports", buildReportTab());
        Tab rules = new Tab("Rule Lab", buildRuleLab());
        Tab decision = new Tab("Threat Decision Tree", buildDecisionTree());
        tabs.getTabs().addAll(report, rules, decision);
        VBox page = pageContainer();
        page.getChildren().add(tabs);
        VBox.setVgrow(tabs, Priority.ALWAYS);
        contentHost.getChildren().setAll(page);
    }

    private VBox buildReportTab() {
        VBox page = new VBox(12);
        page.setPadding(new Insets(12));
        HBox buttons = new HBox(10);
        Button txt = new Button("Export text");
        Button csv = new Button("Export CSV");
        txt.getStyleClass().add("primary-button");
        csv.getStyleClass().add("secondary-button");
        TextArea preview = new TextArea();
        preview.setEditable(false);
        preview.setPrefHeight(430);
        preview.setText(buildReportPreview());
        txt.setOnAction(e -> exportReport(false, preview));
        csv.setOnAction(e -> exportReport(true, preview));
        buttons.getChildren().addAll(txt, csv);
        page.getChildren().addAll(buttons, preview);
        return page;
    }

    private String buildReportPreview() {
        StringBuilder text = new StringBuilder();
        int[] counts = new int[Severity.values().length];
        int open = 0;
        HashTable<String, Integer> ipCounts = new HashTable<>();
        String topIp = "-";
        int topCount = 0;
        for (Alert alert : context.allAlerts) {
            counts[alert.getSeverity().ordinal()]++;
            if ("OPEN".equals(alert.getStatus())) open++;
            Integer old = ipCounts.get(alert.getSourceIp());
            int count = old == null ? 1 : old + 1;
            ipCounts.put(alert.getSourceIp(), count);
            if (count > topCount) {
                topCount = count;
                topIp = alert.getSourceIp();
            }
        }
        text.append("THREAT REPORT\n\n");
        text.append("Total alerts: ").append(context.allAlerts.size()).append("\n");
        text.append("Open alerts: ").append(open).append("\n");
        text.append("Critical: ").append(counts[Severity.CRITICAL.ordinal()])
                .append("  High: ").append(counts[Severity.HIGH.ordinal()])
                .append("  Medium: ").append(counts[Severity.MEDIUM.ordinal()])
                .append("  Low: ").append(counts[Severity.LOW.ordinal()]).append("\n");
        text.append("Most active IP: ").append(topIp).append(" (").append(topCount).append(" alerts)\n\n");
        for (Alert alert : context.allAlerts) text.append(alert).append("\n");
        return text.toString();
    }

    private void exportReport(boolean csv, TextArea preview) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(csv ? "Export CSV report" : "Export text report");
        chooser.getExtensionFilters().add(csv
                ? new FileChooser.ExtensionFilter("CSV files", "*.csv")
                : new FileChooser.ExtensionFilter("Text files", "*.txt"));
        java.io.File file = chooser.showSaveDialog(stage);
        if (file == null) return;
        try {
            String path = file.getAbsolutePath();
            if (csv && !path.toLowerCase().endsWith(".csv")) path += ".csv";
            if (!csv && !path.toLowerCase().endsWith(".txt")) path += ".txt";
            if (csv) ReportGenerator.writeCsv(path, context.allAlerts);
            else ReportGenerator.writeTextReport(path, context.allAlerts);
            preview.setText(ReportGenerator.readFile(path));
            showInfo("Report exported successfully.");
        } catch (Exception ex) {
            showInfo("Could not export report: " + ex.getMessage());
        }
    }

    private VBox buildRuleLab() {
        VBox page = new VBox(12);
        page.setPadding(new Insets(12));
        VBox ruleEditor = new VBox(10);
        ruleEditor.getStyleClass().add("rule-editor");
        HBox ruleRow = new HBox(14);
        ruleRow.getStyleClass().add("rule-editor-fields");
        ruleRow.setAlignment(Pos.CENTER_LEFT);
        ComboBox<String> ruleName = new ComboBox<>();
        ruleName.getItems().addAll("FAILED_LOGIN", "UNKNOWN_IP", "PORT_SCAN", "LARGE_TRANSFER");
        ruleName.setValue("PORT_SCAN");
        ruleName.setPrefWidth(205);
        ruleName.setMinWidth(170);
        TextField infix = new TextField(context.threatDetector.getRule(ruleName.getValue()));
        infix.setPrefWidth(360);
        infix.setMinWidth(170);
        Button convert = new Button("Convert");
        Button evaluate = new Button("Evaluate");
        Button apply = new Button("Apply to detector");
        convert.getStyleClass().add("secondary-button");
        evaluate.getStyleClass().add("primary-button");
        apply.getStyleClass().add("secondary-button");
        apply.setDisable(!context.currentUser.canInvestigate());
        apply.setMinWidth(150);
        ruleName.setOnAction(event -> infix.setText(context.threatDetector.getRule(ruleName.getValue())));
        Label ruleLabel = new Label("Detection rule");
        ruleLabel.getStyleClass().add("field-label");
        VBox ruleField = new VBox(6, ruleLabel, ruleName);
        Label expressionLabel = new Label("Expression");
        expressionLabel.getStyleClass().add("field-label");
        VBox expressionField = new VBox(6, expressionLabel, infix);
        HBox.setHgrow(expressionField, Priority.ALWAYS);
        expressionField.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(infix, Priority.ALWAYS);
        infix.setMaxWidth(Double.MAX_VALUE);
        ruleRow.getChildren().addAll(ruleField, expressionField);
        HBox ruleActions = new HBox(10, convert, evaluate, apply);
        ruleActions.getStyleClass().add("rule-editor-actions");
        ruleActions.setAlignment(Pos.CENTER_LEFT);
        ruleEditor.getChildren().addAll(ruleRow, ruleActions);

        TableView<RuleVariable> variables = new TableView<>();
        variables.setEditable(true);
        variables.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        variables.setPrefWidth(360);
        variables.setMinWidth(330);
        variables.setPrefHeight(230);
        TableColumn<RuleVariable, String> nameColumn = new TableColumn<>("Variable name");
        nameColumn.setPrefWidth(285);
        nameColumn.setMinWidth(230);
        TableColumn<RuleVariable, String> valueColumn = new TableColumn<>("Value");
        valueColumn.setPrefWidth(70);
        valueColumn.setMinWidth(55);
        nameColumn.setCellValueFactory(row -> row.getValue().nameProperty());
        valueColumn.setCellValueFactory(row -> row.getValue().valueProperty());
        valueColumn.setCellFactory(TextFieldTableCell.forTableColumn());
        valueColumn.setOnEditCommit(event ->
                event.getRowValue().valueProperty().set(event.getNewValue().trim()));
        variables.getColumns().add(nameColumn);
        variables.getColumns().add(valueColumn);

        ObservableList<RuleVariable> rows = FXCollections.observableArrayList(
                new RuleVariable("F", "Failed login threshold", "0"),
                new RuleVariable("U", "Unknown source IP", "0"),
                new RuleVariable("P", "Port scan event", "0"),
                new RuleVariable("B", "Large data transfer (> 5 MB)", "0"));
        variables.setItems(rows);
        TextArea result = new TextArea();
        result.setEditable(false);
        result.setPrefHeight(230);
        HBox body = new HBox(12);
        VBox variablesCard = cardWithTitle("Variables", variables);
        VBox resultCard = cardWithTitle("Conversion and evaluation", result);
        HBox.setHgrow(resultCard, Priority.ALWAYS);
        body.getChildren().addAll(variablesCard, resultCard);

        convert.setOnAction(e -> {
            try {
                String postfix = ExpressionConverter.infixToPostfix(infix.getText().trim());
                String prefix = ExpressionConverter.infixToPrefix(infix.getText().trim());
                ExpressionTree tree = new ExpressionTree();
                tree.buildFromPostfix(postfix);
                result.setText("Rule: " + ruleName.getValue()
                        + "\nPostfix: " + postfix
                        + "\nPrefix: " + prefix
                        + "\nInfix: " + tree.toInfix()
                        + "\nHeight: " + tree.height()
                        + "\n\nExpression tree:\n" + tree.treeAsText());
            } catch (Exception ex) {
                result.setText("Invalid rule: " + ex.getMessage());
            }
        });
        evaluate.setOnAction(e -> {
            try {
                HashTable<String, Integer> vars = readRuleVariables(rows);
                String postfix = ExpressionConverter.infixToPostfix(infix.getText().trim());
                int value = ExpressionEvaluator.evaluatePostfix(postfix, vars);
                result.setText("Rule: " + ruleName.getValue() + "\nPostfix: " + postfix
                        + "\nEvaluation result: " + value);
            } catch (Exception ex) {
                result.setText("Evaluation error: " + ex.getMessage());
            }
        });
        apply.setOnAction(event -> {
            try {
                context.threatDetector.setRule(ruleName.getValue(), infix.getText());
                result.setText("Applied " + ruleName.getValue() + " rule:\n" + infix.getText().trim());
            } catch (Exception ex) {
                result.setText("Rule was not applied: " + ex.getMessage());
            }
        });
        page.getChildren().addAll(ruleEditor, body);
        return page;
    }

    private HashTable<String, Integer> readRuleVariables(ObservableList<RuleVariable> variables) {
        HashTable<String, Integer> values = new HashTable<>();
        for (RuleVariable variable : variables) {
            int value;
            try {
                value = Integer.parseInt(variable.getValue());
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException(variable.getName() + " must be an integer.");
            }
            if (value != 0 && value != 1) {
                throw new IllegalArgumentException(variable.getName() + " must be 0 or 1.");
            }
            values.put(variable.getKey(), value);
        }
        return values;
    }

    private VBox buildDecisionTree() {
        VBox page = new VBox(12);
        page.setPadding(new Insets(12));
        BinaryTree<String> tree = new BinaryTree<>();
        tree.insert("Threat");
        tree.insert("Login failure");
        tree.insert("Large transfer");
        tree.insert("Port scan");
        tree.insert("Unknown IP");
        tree.insert("Review");
        tree.insert("Block");
        StringBuilder preorder = new StringBuilder();
        StringBuilder inorder = new StringBuilder();
        StringBuilder postorder = new StringBuilder();
        for (String value : tree.preorderList()) preorder.append(value).append("  ");
        for (String value : tree.inorderList()) inorder.append(value).append("  ");
        for (String value : tree.postorderList()) postorder.append(value).append("  ");
        TextArea output = new TextArea(
                "Preorder:\n" + preorder
                        + "\n\nInorder:\n" + inorder
                        + "\n\nPostorder:\n" + postorder);
        output.setEditable(false);
        output.setPrefHeight(420);
        page.getChildren().add(cardWithTitle("Threat Decision Tree", output));
        return page;
    }

    @FXML private void showUsers() {
        if (!context.currentUser.canManageUsers()) return;
        Stage dialog = new Stage();
        dialog.initOwner(stage);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("User Management");
        VBox root = new VBox(12);
        root.setPadding(new Insets(18));
        root.getStyleClass().add("app-root");

        ListView<String> users = new ListView<>();
        users.setPrefHeight(250);
        VBox form = new VBox(10);
        HBox fields = new HBox(8);
        HBox actions = new HBox(8);
        TextField name = new TextField();
        PasswordField password = new PasswordField();
        ComboBox<Role> role = new ComboBox<>();
        role.getItems().addAll(Role.values());
        role.setValue(Role.ANALYST);
        name.setPrefWidth(190);
        name.setMinWidth(150);
        password.setPrefWidth(190);
        password.setMinWidth(150);
        role.setPrefWidth(165);
        role.setMinWidth(150);
        name.setPromptText("Username");
        password.setPromptText("Password");
        Button create = new Button("Create");
        Button change = new Button("Change role");
        Button delete = new Button("Delete");
        create.getStyleClass().add("primary-button");
        change.getStyleClass().add("secondary-button");
        delete.getStyleClass().add("secondary-button");
        create.setMinWidth(105);
        change.setMinWidth(145);
        delete.setMinWidth(100);
        fields.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(name, Priority.ALWAYS);
        HBox.setHgrow(password, Priority.ALWAYS);
        name.setMaxWidth(Double.MAX_VALUE);
        password.setMaxWidth(Double.MAX_VALUE);
        fields.getChildren().addAll(name, password, role);
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.getChildren().addAll(create, change, delete);
        form.getChildren().addAll(fields, actions);
        Runnable reload = () -> {
            users.setDisable(true);
            Task<SinglyLinkedList<User>> task = new Task<SinglyLinkedList<User>>() {
                @Override
                protected SinglyLinkedList<User> call() throws Exception {
                    return context.userDao.listUsers(context.currentUser);
                }
            };
            task.setOnSucceeded(event -> {
                ObservableList<String> items = FXCollections.observableArrayList();
                for (User user : task.getValue()) items.add(user.getId() + "|" + user);
                users.setItems(items);
                users.setDisable(false);
            });
            task.setOnFailed(event -> {
                users.setDisable(false);
                showInfo("Could not load users: " + task.getException().getMessage());
            });
            new Thread(task, "user-list-load").start();
        };
        reload.run();
        create.setOnAction(e -> {
            create.setDisable(true);
            String username = name.getText().trim();
            String initialPassword = password.getText();
            Role selectedRole = role.getValue();
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    context.userDao.createUser(context.currentUser, username, initialPassword, selectedRole);
                    return null;
                }
            };
            task.setOnSucceeded(event -> {
                create.setDisable(false);
                reload.run();
                name.clear();
                password.clear();
            });
            task.setOnFailed(event -> {
                create.setDisable(false);
                showInfo("Could not create user: " + task.getException().getMessage());
            });
            new Thread(task, "user-create").start();
        });
        change.setOnAction(e -> {
            String selected = users.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            int id = Integer.parseInt(selected.substring(0, selected.indexOf('|')));
            if (id == context.currentUser.getId()) {
                showInfo("You cannot change the role of the currently signed-in account.");
                return;
            }
            Role selectedRole = role.getValue();
            change.setDisable(true);
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    context.userDao.updateRole(context.currentUser, id, selectedRole);
                    return null;
                }
            };
            task.setOnSucceeded(event -> {
                change.setDisable(false);
                reload.run();
            });
            task.setOnFailed(event -> {
                change.setDisable(false);
                showInfo("Could not change role: " + task.getException().getMessage());
            });
            new Thread(task, "user-role-update").start();
        });
        delete.setOnAction(e -> {
            String selected = users.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            int id = Integer.parseInt(selected.substring(0, selected.indexOf('|')));
            if (id == context.currentUser.getId()) {
                showInfo("You cannot delete the currently signed-in account.");
                return;
            }
            delete.setDisable(true);
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    context.userDao.deleteUser(context.currentUser, id);
                    return null;
                }
            };
            task.setOnSucceeded(event -> {
                delete.setDisable(false);
                reload.run();
            });
            task.setOnFailed(event -> {
                delete.setDisable(false);
                showInfo("Could not delete user: " + task.getException().getMessage());
            });
            new Thread(task, "user-delete").start();
        });
        root.getChildren().addAll(cardWithTitle("Application users", users), form);
        Scene scene = new Scene(root, 760, 430);
        scene.getStylesheets().add(getClass().getResource("/resources/app.css").toExternalForm());
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    @FXML private void runSimulation() {
        TextInputDialog dialog = new TextInputDialog("100");
        dialog.initOwner(stage);
        dialog.setTitle("Run Simulation");
        dialog.setHeaderText("Network event simulation");
        dialog.setContentText("Number of events:");
        dialog.showAndWait().ifPresent(value -> {
            try {
                int count = Integer.parseInt(value.trim());
                if (count < 1 || count > AppContext.MAX_SIMULATION_EVENTS) {
                    throw new IllegalArgumentException("Enter a value from 1 to "
                            + AppContext.MAX_SIMULATION_EVENTS + ".");
                }
                startSimulation(() -> context.runSimulation(count), "traffic-simulation");
            } catch (NumberFormatException ex) {
                showInfo("Enter a whole number of events.");
            } catch (IllegalArgumentException ex) {
                showInfo(ex.getMessage());
            }
        });
    }

    @FXML private void runDemoScenario() {
        startSimulation(context::runDemoScenario, "traffic-demo-scenario");
    }

    private void startSimulation(Runnable simulation, String threadName) {
        setWorkspaceBusy(true);
        simulationButton.setText("Simulating...");
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() {
                simulation.run();
                return null;
            }
        };
        task.setOnSucceeded(event -> {
            setWorkspaceBusy(false);
            simulationButton.setText("Run simulation");
            showOverview();
        });
        task.setOnFailed(event -> {
            setWorkspaceBusy(false);
            simulationButton.setText("Run simulation");
            showInfo("Simulation failed: " + task.getException().getMessage());
        });
        Thread worker = new Thread(task, threadName);
        worker.setDaemon(true);
        worker.start();
    }

    @FXML private void saveDatabase() {
        setWorkspaceBusy(true);
        Task<Void> task = new Task<Void>() {
            protected Void call() throws Exception {
                context.saveToDatabase();
                return null;
            }
        };
        task.setOnSucceeded(e -> {
            setWorkspaceBusy(false);
            showInfo("All alerts saved successfully.");
        });
        task.setOnFailed(e -> {
            setWorkspaceBusy(false);
            showInfo("Could not save: " + task.getException().getMessage());
        });
        new Thread(task, "database-save").start();
    }

    @FXML private void loadDatabase() {
        setWorkspaceBusy(true);
        Task<Void> task = new Task<Void>() {
            protected Void call() throws Exception {
                context.loadFromDatabase();
                return null;
            }
        };
        task.setOnSucceeded(e -> {
            setWorkspaceBusy(false);
            showOverview();
            showInfo("Database data loaded successfully.");
        });
        task.setOnFailed(e -> {
            setWorkspaceBusy(false);
            showInfo("Could not load: " + task.getException().getMessage());
        });
        new Thread(task, "database-load").start();
    }

    private void setWorkspaceBusy(boolean busy) {
        sidebar.setDisable(busy);
        contentHost.setDisable(busy);
        simulationButton.setDisable(busy);
        demoButton.setDisable(busy);
        saveButton.setDisable(busy);
        loadButton.setDisable(busy);
    }

    @FXML private void logout() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/resources/login.fxml"));
            loader.setControllerFactory(type -> new LoginController(context, stage));
            javafx.scene.Parent root = loader.load();
            Scene scene = new Scene(root, 1120, 700);
            scene.getStylesheets().add(getClass().getResource("/resources/app.css").toExternalForm());
            context.currentUser = null;
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception ex) {
            showInfo("Could not open sign-in: " + ex.getMessage());
        }
    }

    private void setSelectedByText(String text) {
        for (javafx.scene.Node node : sidebar.getChildren()) {
            if (node instanceof Button) {
                Button button = (Button) node;
                if (button.getText().equals(text)) {
                    select(button);
                    return;
                }
            }
        }
    }

    @FXML private void showAbout() {
        setSelectedByText("About");
        setPage("About", "Learn about the project and its creator");
        VBox page = pageContainer();

        VBox overviewCard = new VBox(8);
        overviewCard.getStyleClass().add("panel-card");
        Label projectName = new Label("Cyber Security Threat Detection and Investigation Engine");
        projectName.getStyleClass().add("about-project-name");
        Label summary = new Label("A desktop security operations tool that simulates network traffic, "
                + "detects suspicious activity, prioritizes alerts, and helps analysts investigate "
                + "and report potential threats.");
        summary.getStyleClass().add("muted-copy");
        summary.setWrapText(true);
        overviewCard.getChildren().addAll(projectName, summary);

        Label purpose = new Label("The application generates or simulates network events and checks "
                + "them against detection rules. Potential threats become prioritized alerts that "
                + "users can review, investigate, and track through resolution.");
        purpose.setWrapText(true);
        VBox purposeCard = cardWithTitle("What this project does", purpose);

        Label capabilities = new Label("- Network traffic simulation and topology\n"
                + "- Threat detection and prioritized alerts\n"
                + "- Investigation notes and status history\n"
                + "- Editable detection rules and report exports");
        capabilities.setWrapText(true);
        Label capabilitiesTitle = new Label("Key capabilities");
        capabilitiesTitle.getStyleClass().add("panel-title");
        purposeCard.getChildren().addAll(capabilitiesTitle, capabilities);

        VBox creatorCard = new VBox(6);
        creatorCard.getStyleClass().add("panel-card");
        Label creatorTitle = new Label("Created by");
        creatorTitle.getStyleClass().add("panel-title");
        Label creatorName = new Label("Ihtisham Ulhaq");
        creatorName.getStyleClass().add("profile-name");
        Label creatorEmail = new Label("ihtishim4019@gmail.com");
        creatorEmail.getStyleClass().add("muted-copy");
        creatorCard.getChildren().addAll(creatorTitle, creatorName, creatorEmail);

        page.getChildren().addAll(overviewCard, purposeCard, creatorCard);
        contentHost.getChildren().setAll(page);
    }

    private void setPage(String title, String subtitle) {
        pageTitle.setText(title);
        pageSubtitle.setText(subtitle);
    }

    private void showInfo(String message) {
        javafx.scene.control.Alert dialog = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.INFORMATION);
        dialog.initOwner(stage);
        dialog.setTitle("Cyber Security Operations");
        dialog.setHeaderText(null);
        dialog.setContentText(message);
        dialog.showAndWait();
    }

    private void drawTopology(Canvas canvas, SinglyLinkedList<String> visited) {
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        g.setFill(javafx.scene.paint.Color.web("#ffffff"));
        g.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        String[] names = context.topology.getNodeNames();
        if (names.length == 0) return;
        double[][] points = new double[names.length][2];
        for (int i = 0; i < names.length; i++) {
            int columns = 6;
            int row = i / columns;
            int column = i % columns;
            points[i][0] = 82 + column * 150;
            points[i][1] = 42 + row * 86;
        }
        g.setStroke(javafx.scene.paint.Color.web("#dbe3ef"));
        g.setLineWidth(2);
        for (int[] edge : context.topology.getEdges()) {
            g.strokeLine(points[edge[0]][0], points[edge[0]][1], points[edge[1]][0], points[edge[1]][1]);
            g.setFill(javafx.scene.paint.Color.web("#64748b"));
            g.fillText(String.valueOf(edge[2]),
                    (points[edge[0]][0] + points[edge[1]][0]) / 2,
                    (points[edge[0]][1] + points[edge[1]][1]) / 2);
        }
        g.setFont(javafx.scene.text.Font.font("Segoe UI", 10));
        for (int i = 0; i < names.length; i++) {
            boolean highlight = false;
            if (visited != null) for (String name : visited) if (name.equals(names[i])) highlight = true;
            javafx.scene.paint.Color nodeColor = alertColor(names[i]);
            g.setFill(nodeColor);
            g.setStroke(highlight ? javafx.scene.paint.Color.web("#1d4ed8")
                    : javafx.scene.paint.Color.web("#94a3b8"));
            g.setLineWidth(highlight ? 2.5 : 1);
            g.fillRoundRect(points[i][0] - 58, points[i][1] - 21, 116, 42, 12, 12);
            g.strokeRoundRect(points[i][0] - 58, points[i][1] - 21, 116, 42, 12, 12);
            g.setFill(javafx.scene.paint.Color.web("#334155"));
            g.fillText(names[i], points[i][0] - 53, points[i][1] + 4, 106);
        }
    }

    private javafx.scene.paint.Color alertColor(String nodeName) {
        Severity highest = null;
        for (Alert alert : context.allAlerts) {
            if (alert.getSourceIp().equals(nodeName)
                    && (highest == null || alert.getSeverity().getLevel() > highest.getLevel())) {
                highest = alert.getSeverity();
            }
        }
        if (highest == Severity.CRITICAL) return javafx.scene.paint.Color.web("#fee2e2");
        if (highest == Severity.HIGH) return javafx.scene.paint.Color.web("#ffedd5");
        if (highest == Severity.MEDIUM) return javafx.scene.paint.Color.web("#fef3c7");
        if (highest == Severity.LOW) return javafx.scene.paint.Color.web("#dcfce7");
        return javafx.scene.paint.Color.web("#f1f5f9");
    }
}
