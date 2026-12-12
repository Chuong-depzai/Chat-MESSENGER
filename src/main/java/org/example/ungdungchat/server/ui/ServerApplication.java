package org.example.ungdungchat.server.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.example.ungdungchat.server.net.ClientSession;
import org.example.ungdungchat.server.net.SessionManager;
import org.example.ungdungchat.server.net.TCPServer;

import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Bảng điều khiển quản trị máy chủ Messenger Server Manager (JavaFX GUI).
 *
 * <p>Hiển thị các chỉ số hoạt động thời gian thực: Uptime, RAM, Kết nối, Online;
 * danh sách phiên người dùng, nhật ký server log và điều khiển phát sóng broadcast/kick.</p>
 *
 * @author Senior JavaFX Developer
 */
public class ServerApplication extends Application {
    private static final Logger APP_LOGGER = Logger.getLogger("org.example.ungdungchat");
    private static final DateTimeFormatter CONNECTED_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

    private final ExecutorService lifecycleExecutor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "server-dashboard-lifecycle");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicBoolean closing = new AtomicBoolean();

    private final Label statusLabel = new Label("Đang khởi tạo...");
    private final Label connectionCount = new Label("0");
    private final Label onlineCount = new Label("0");
    private final Label messageCount = new Label("0");
    private final Label uptimeLabel = new Label("00:00:00");
    private final Label memoryUsage = new Label("0 MB");
    private final TableView<ClientSession> sessionsTable = new TableView<>();
    private final TextArea logArea = new TextArea();
    private final Button startButton = new Button("Khởi động server");
    private final Button stopButton = new Button("Dừng server");

    private TCPServer server;
    private Handler logHandler;
    private Timeline refreshTimer;

    @Override
    public void start(Stage stage) {
        logHandler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (!isLoggable(record)) {
                    return;
                }
                String message = String.format("[%1$tT] %2$s %3$s%n",
                        record.getMillis(), record.getLevel().getName(), record.getMessage());
                Platform.runLater(() -> appendLog(message));
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        };
        logHandler.setLevel(Level.ALL);
        APP_LOGGER.addHandler(logHandler);

        BorderPane root = new BorderPane();
        root.getStyleClass().add("server-root");
        root.setTop(createHeader());
        root.setCenter(createMainContent());

        Scene scene = new Scene(root, 1120, 780);
        var cssUrl = getClass().getResource("/org/example/ungdungchat/ui/styles/base.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        stage.setTitle("Messenger Server Manager");
        stage.setMinWidth(900);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.show();

        setupSessionsTable();
        setupRefreshTimer();
        startServerAsync();

        stage.setOnCloseRequest(event -> shutdownDashboard());
    }

    private Region createHeader() {
        BorderPane header = new BorderPane();
        header.getStyleClass().add("server-header");
        header.setPadding(new Insets(16, 24, 16, 24));

        VBox titleBox = new VBox(4);
        Label title = new Label("Messenger Server Manager");
        title.getStyleClass().add("server-title");
        Label subtitle = new Label("Quản trị hệ thống máy chủ Socket TCP & MongoDB");
        subtitle.getStyleClass().add("server-subtitle");
        titleBox.getChildren().addAll(title, subtitle);

        HBox controls = new HBox(12);
        controls.setAlignment(Pos.CENTER_RIGHT);

        statusLabel.getStyleClass().add("server-status");
        startButton.getStyleClass().addAll("server-primary");
        stopButton.getStyleClass().addAll("server-danger");

        startButton.setOnAction(e -> startServerAsync());
        stopButton.setOnAction(e -> stopServerAsync());

        controls.getChildren().addAll(statusLabel, startButton, stopButton);

        header.setLeft(titleBox);
        header.setRight(controls);
        return header;
    }

    private Region createMainContent() {
        VBox content = new VBox(16);
        content.setPadding(new Insets(16, 24, 8, 24));

        HBox statsGrid = new HBox(12);
        statsGrid.getChildren().addAll(
                createStatCard("KẾT NỐI", connectionCount, "Client Socket"),
                createStatCard("TRỰC TUYẾN", onlineCount, "User Online"),
                createStatCard("TIN NHẮN", messageCount, "Trong bộ đệm"),
                createStatCard("UPTIME", uptimeLabel, "Thời gian chạy"),
                createStatCard("BỘ NHỚ", memoryUsage, "RAM JVM")
        );

        SplitPane centerSplit = new SplitPane();
        VBox tableBox = new VBox(8);
        tableBox.getStyleClass().add("server-panel");
        tableBox.setPadding(new Insets(12));
        Label tableTitle = new Label("Danh sách các phiên Client kết nối");
        tableTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        tableBox.getChildren().addAll(tableTitle, sessionsTable);
        VBox.setVgrow(sessionsTable, Priority.ALWAYS);

        VBox logBox = new VBox(8);
        logBox.getStyleClass().add("server-panel");
        logBox.setPadding(new Insets(12));
        Label logTitle = new Label("Nhật ký sự kiện hệ thống (Logs)");
        logTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        logArea.setEditable(false);
        logArea.setWrapText(true);
        logArea.getStyleClass().add("server-log-area");
        logBox.getChildren().addAll(logTitle, logArea);
        VBox.setVgrow(logArea, Priority.ALWAYS);

        centerSplit.getItems().addAll(tableBox, logBox);
        centerSplit.setDividerPositions(0.55);

        content.getChildren().addAll(statsGrid, centerSplit);
        VBox.setVgrow(centerSplit, Priority.ALWAYS);
        return content;
    }

    private Region createStatCard(String title, Label valueLabel, String subtitle) {
        VBox card = new VBox(6);
        card.getStyleClass().add("server-stat-card");
        card.setPadding(new Insets(14));
        card.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(card, Priority.ALWAYS);

        Label caption = new Label(title);
        caption.getStyleClass().add("server-metric-caption");

        valueLabel.getStyleClass().add("server-metric-value");

        Label sub = new Label(subtitle);
        sub.getStyleClass().add("server-action-status");

        card.getChildren().addAll(caption, valueLabel, sub);
        return card;
    }

    private void setupSessionsTable() {
        TableColumn<ClientSession, String> idCol = new TableColumn<>("Session ID");
        idCol.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getSessionId().length() > 8
                        ? data.getValue().getSessionId().substring(0, 8) + "..."
                        : data.getValue().getSessionId()));
        idCol.setPrefWidth(100);

        TableColumn<ClientSession, String> userCol = new TableColumn<>("Người dùng");
        userCol.setCellValueFactory(data -> {
            ClientSession cs = data.getValue();
            if (cs != null && cs.getUser() != null) {
                String u = cs.getUser().getUsername();
                String d = cs.getUser().getDisplayName();
                if (d != null && !d.isBlank() && !d.equalsIgnoreCase(u)) {
                    return new SimpleStringProperty(u + " (" + d + ")");
                }
                return new SimpleStringProperty(u != null ? u : (d != null ? d : "(Chưa đăng nhập)"));
            }
            return new SimpleStringProperty("(Chưa đăng nhập)");
        });
        userCol.setPrefWidth(160);

        TableColumn<ClientSession, String> ipCol = new TableColumn<>("Địa chỉ IP:Port");
        ipCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getRemoteAddress()));
        ipCol.setPrefWidth(180);

        TableColumn<ClientSession, String> timeCol = new TableColumn<>("Thời gian kết nối");
        timeCol.setCellValueFactory(data -> new SimpleStringProperty(
                CONNECTED_FORMAT.format(data.getValue().getConnectedAt())));
        timeCol.setPrefWidth(120);

        sessionsTable.getColumns().addAll(idCol, userCol, ipCol, timeCol);
        sessionsTable.setPlaceholder(new Label("Chưa có client kết nối tới socket."));
    }

    private void setupRefreshTimer() {
        refreshTimer = new Timeline(new KeyFrame(Duration.seconds(1), e -> refreshDashboardMetrics()));
        refreshTimer.setCycleCount(Timeline.INDEFINITE);
        refreshTimer.play();
    }

    private void refreshDashboardMetrics() {
        if (server == null || !server.isRunning()) {
            statusLabel.setText("Đã dừng");
            statusLabel.setStyle("-fx-text-fill: -color-danger;");
            startButton.setDisable(false);
            stopButton.setDisable(true);
            connectionCount.setText("0");
            onlineCount.setText("0");
            sessionsTable.getItems().clear();
            return;
        }

        statusLabel.setText("Đang hoạt động (Port " + TCPServer.PORT + ")");
        statusLabel.setStyle("-fx-text-fill: -color-badge-online;");
        startButton.setDisable(true);
        stopButton.setDisable(false);

        SessionManager sm = server.getSessionManager();
        connectionCount.setText(String.valueOf(sm.getActiveSessionCount()));
        onlineCount.setText(String.valueOf(sm.getOnlineUserCount()));

        sessionsTable.setItems(FXCollections.observableArrayList(sm.getAllSessions()));
        sessionsTable.refresh();

        long freeMem = Runtime.getRuntime().freeMemory();
        long totalMem = Runtime.getRuntime().totalMemory();
        long usedMem = (totalMem - freeMem) / (1024 * 1024);
        memoryUsage.setText(usedMem + " MB");
    }

    private void appendLog(String message) {
        logArea.appendText(message);
        if (logArea.getLength() > 50000) {
            logArea.deleteText(0, 10000);
        }
    }

    private void startServerAsync() {
        lifecycleExecutor.submit(() -> {
            try {
                if (server == null) {
                    server = new TCPServer();
                }
                if (!server.isRunning()) {
                    server.start();
                }
            } catch (IOException e) {
                Platform.runLater(() -> {
                    statusLabel.setText("Lỗi khởi động: " + e.getMessage());
                    statusLabel.setStyle("-fx-text-fill: -color-danger;");
                });
            }
        });
    }

    private void stopServerAsync() {
        lifecycleExecutor.submit(() -> {
            if (server != null && server.isRunning()) {
                server.shutdown();
            }
        });
    }

    private void shutdownDashboard() {
        closing.set(true);
        if (refreshTimer != null) refreshTimer.stop();
        if (logHandler != null) APP_LOGGER.removeHandler(logHandler);
        stopServerAsync();
        lifecycleExecutor.shutdownNow();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
