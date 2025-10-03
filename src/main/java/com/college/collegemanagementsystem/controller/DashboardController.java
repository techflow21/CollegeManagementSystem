package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.model.Instructor;
import com.college.collegemanagementsystem.model.Student;
import com.college.collegemanagementsystem.service.*;
import com.college.collegemanagementsystem.util.AlertUtil;
import com.college.collegemanagementsystem.util.DateUtil;
import com.college.collegemanagementsystem.security.SessionManager;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class DashboardController {
    private static final Logger logger = LogManager.getLogger(DashboardController.class);

    @FXML
    private HBox metricsContainer;
    @FXML
    private VBox mainContentArea;
    @FXML
    private VBox menuContainer;

    // Chart containers
    @FXML
    private VBox enrollmentChartCard;
    @FXML
    private VBox performanceChartCard;

    // Tables
    @FXML
    private TableView<Student> recentStudentsTable;
    @FXML
    private TableColumn<Student, String> studentIdCol;
    @FXML
    private TableColumn<Student, String> studentNameCol;
    @FXML
    private TableColumn<Student, String> classNameCol;
    @FXML
    private TableColumn<Student, String> enrollmentDateCol;
    @FXML
    private TableView<Instructor> recentInstructorsTable;
    @FXML
    private TableColumn<Instructor, String> instructorIdCol;
    @FXML
    private TableColumn<Instructor, String> instructorNameCol;
    @FXML
    private TableColumn<Instructor, String> subjectCol;
    @FXML
    private TableColumn<Instructor, String> hireDateCol;

    // Search and pagination
    @FXML
    private TextField studentSearchField;
    @FXML
    private TextField instructorSearchField;
    @FXML
    private Pagination studentPagination;
    @FXML
    private Pagination instructorPagination;

    // Logo and fallback
    @FXML
    private Rectangle fallbackLogo;
    @FXML
    private ImageView logoImageView;

    private StudentService studentService = new StudentService();
    private InstructorService instructorService = new InstructorService();
    private SubjectService subjectService = new SubjectService();
    private ClassService classService = new ClassService();
    private SessionService sessionService = new SessionService();
    private TermService termService = new TermService();
    private ResultService resultService = new ResultService();

    private ObservableList<Student> studentData = FXCollections.observableArrayList();
    private ObservableList<Instructor> instructorData = FXCollections.observableArrayList();
    private static final int PAGE_SIZE = 10;
    private boolean dashboardContentLoaded = false;

    @FXML
    public void initialize() {
        loadLogoSafely();
        setupWindowSize();
        updateUserInterface();
        showDashboardContent();
    }

    private void loadLogoSafely() {
        try {
            URL logoUrl = getClass().getResource("/images/logo.png");
            if (logoUrl != null) {
                Image logoImage = new Image(logoUrl.toExternalForm());
                if (logoImage.getException() == null) {
                    logoImageView.setImage(logoImage);
                    logoImageView.setVisible(true);
                    fallbackLogo.setVisible(false);
                } else {
                    // Logo file exists but is corrupted
                    logoImageView.setVisible(false);
                    fallbackLogo.setVisible(true);
                }
            } else {
                // Logo file doesn't exist
                logoImageView.setVisible(false);
                fallbackLogo.setVisible(true);
            }
        } catch (Exception e) {
            logger.warn("Could not load logo image", e);
            logoImageView.setVisible(false);
            fallbackLogo.setVisible(true);
        }
    }

    private void setupWindowSize() {
        javafx.application.Platform.runLater(() -> {
            try {
                Stage stage = (Stage) menuContainer.getScene().getWindow();
                Screen screen = Screen.getPrimary();
                javafx.geometry.Rectangle2D bounds = screen.getVisualBounds();

                double windowWidth = bounds.getWidth() * 0.80;
                double windowHeight = bounds.getHeight() * 0.90;

                stage.setMinWidth(1100);
                stage.setMinHeight(750);
                stage.setWidth(windowWidth);
                stage.setHeight(windowHeight);

                stage.setX(bounds.getMinX() + (bounds.getWidth() - windowWidth) / 2);
                stage.setY(bounds.getMinY() + (bounds.getHeight() - windowHeight) / 2);

            } catch (Exception e) {
                logger.warn("Could not set window size", e);
                try {
                    Stage stage = (Stage) menuContainer.getScene().getWindow();
                    stage.setMinWidth(1100);
                    stage.setMinHeight(750);
                    stage.setWidth(1200);
                    stage.setHeight(850);
                } catch (Exception ex) {
                    logger.warn("Could not set fallback window size", ex);
                }
            }
        });
    }

    private void updateUserInterface() {
        String role = SessionManager.getInstance().getCurrentUserRole();
        buildMenu(role);
    }

    private void buildMenu(String role) {
        menuContainer.getChildren().clear();

        addMenuItem("Dashboard", "dashboard");
        addMenuItem("Students", "student");
        addMenuItem("Instructors", "instructor");
        addMenuItem("Subjects", "subject");
        addMenuItem("Classes", "class");
        addMenuItem("Sessions", "session");
        addMenuItem("Terms", "term");
        addMenuItem("Results", "result");
        addMenuItem("Report Cards", "report-card");

        if ("ADMIN".equals(role)) {
            addMenuItem("User Management", "user");
        }
    }

    private void addMenuItem(String text, String viewName) {
        Button button = new Button(text);
        button.getStyleClass().add("menu-button");
        button.setOnAction(e -> loadViewContent(viewName));
        menuContainer.getChildren().add(button);
    }

    private void loadViewContent(String viewName) {
        try {
            if ("dashboard".equals(viewName)) {
                showDashboardContent();
                return;
            }

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/" + viewName + ".fxml"));
            Parent viewContent = loader.load();

            mainContentArea.getChildren().clear();
            mainContentArea.getChildren().add(viewContent);

            updateWindowTitle("College Management System - " + viewName.toUpperCase().replace("-", " "));

        } catch (IOException e) {
            logger.error("Error loading view: {}", viewName, e);
            AlertUtil.showError("Navigation Error", "Could not load the requested view: " + e.getMessage());
        }
    }

    private void showDashboardContent() {
        if (!dashboardContentLoaded) {
            createDashboardContentStructure();
            dashboardContentLoaded = true;
        }

        mainContentArea.getChildren().clear();
        mainContentArea.getChildren().addAll(
                createMetricsSection(),
                createChartsSection(),
                createStudentsTableSection(),
                createInstructorsTableSection()
        );

        loadMetrics();
        clearCharts();
        loadChartData();
        loadTableData();
        resetFilters();
        updateWindowTitle("College Management System - Dashboard");
    }

    private void createDashboardContentStructure() {
        HBox metricsContainer = new HBox(25);
        metricsContainer.getStyleClass().add("metrics-container");
        metricsContainer.setAlignment(Pos.CENTER);
        this.metricsContainer = metricsContainer;
    }

    private VBox createMetricsSection() {
        VBox section = new VBox(20);
        section.getStyleClass().add("dashboard-section");

        Label sectionTitle = new Label("Overview");
        sectionTitle.getStyleClass().add("section-title");

        HBox metricsContainer = new HBox(25);
        metricsContainer.getStyleClass().add("metrics-container");
        metricsContainer.setAlignment(javafx.geometry.Pos.CENTER);
        this.metricsContainer = metricsContainer;

        section.getChildren().addAll(sectionTitle, metricsContainer);
        return section;
    }

    private VBox createChartsSection() {
        VBox section = new VBox(25);
        section.getStyleClass().add("dashboard-section");

        Label sectionTitle = new Label("Analytics");
        sectionTitle.getStyleClass().add("section-title");

        // Chart cards
        HBox chartCards = new HBox(25);
        chartCards.setAlignment(javafx.geometry.Pos.CENTER);

        // Enrollment Chart Card
        VBox enrollmentCard = new VBox(15);
        enrollmentCard.getStyleClass().add("chart-card");
        enrollmentCard.setPrefWidth(600);
        enrollmentCard.setMinWidth(500);

        Label enrollmentTitle = new Label("Student Enrollment Trend");
        enrollmentTitle.getStyleClass().add("chart-title");

        LineChart<String, Number> enrollmentChart = createEnhancedLineChart();
        this.enrollmentChartCard = enrollmentCard; // Store reference for data loading

        enrollmentCard.getChildren().addAll(enrollmentTitle, enrollmentChart);

        // Performance Chart Card
        VBox performanceCard = new VBox(15);
        performanceCard.getStyleClass().add("chart-card");
        performanceCard.setPrefWidth(600);
        performanceCard.setMinWidth(500);

        Label performanceTitle = new Label("Average Performance by Subject");
        performanceTitle.getStyleClass().add("chart-title");

        BarChart<String, Number> performanceChart = createEnhancedBarChart();
        this.performanceChartCard = performanceCard; // Store reference for data loading

        performanceCard.getChildren().addAll(performanceTitle, performanceChart);

        chartCards.getChildren().addAll(enrollmentCard, performanceCard);
        section.getChildren().addAll(sectionTitle, chartCards);

        return section;
    }

    private LineChart<String, Number> createEnhancedLineChart() {
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        yAxis.setForceZeroInRange(false);

        LineChart<String, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setLegendVisible(false);
        chart.setPrefHeight(350);
        chart.setMinHeight(300);
        chart.setCreateSymbols(true);
        chart.setAnimated(false);

        return chart;
    }

    private BarChart<String, Number> createEnhancedBarChart() {
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        yAxis.setForceZeroInRange(false);

        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setLegendVisible(false);
        chart.setPrefHeight(350);
        chart.setMinHeight(300);
        chart.setBarGap(8);
        chart.setCategoryGap(20);
        chart.setAnimated(false);

        return chart;
    }

    private VBox createStudentsTableSection() {
        VBox section = new VBox(15);
        section.getStyleClass().add("dashboard-section");

        Label sectionTitle = new Label("Recent Students");
        sectionTitle.getStyleClass().add("section-title");

        HBox header = new HBox(15);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        TextField searchField = new TextField();
        searchField.setPromptText("Search students...");
        searchField.getStyleClass().add("search-field");
        header.getChildren().addAll(new Region(), searchField);
        HBox.setHgrow(header.getChildren().get(0), javafx.scene.layout.Priority.ALWAYS);

        TableView<Student> table = new TableView<>();
        table.setPrefHeight(260);
        table.setMinHeight(200);

        setupStudentTableColumns(table);

        Pagination pagination = new Pagination();
        pagination.setMaxPageIndicatorCount(5);

        section.getChildren().addAll(sectionTitle, header, table, pagination);

        recentStudentsTable = table;
        studentSearchField = searchField;
        studentPagination = pagination;

        return section;
    }

    private VBox createInstructorsTableSection() {
        VBox section = new VBox(15);
        section.getStyleClass().add("dashboard-section");

        Label sectionTitle = new Label("Recent Instructors");
        sectionTitle.getStyleClass().add("section-title");

        HBox header = new HBox(15);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        TextField searchField = new TextField();
        searchField.setPromptText("Search instructors...");
        searchField.getStyleClass().add("search-field");
        header.getChildren().addAll(new Region(), searchField);
        HBox.setHgrow(header.getChildren().get(0), javafx.scene.layout.Priority.ALWAYS);

        TableView<Instructor> table = new TableView<>();
        table.setPrefHeight(260);
        table.setMinHeight(200);

        setupInstructorTableColumns(table);

        Pagination pagination = new Pagination();
        pagination.setMaxPageIndicatorCount(5);

        section.getChildren().addAll(sectionTitle, header, table, pagination);

        recentInstructorsTable = table;
        instructorSearchField = searchField;
        instructorPagination = pagination;

        return section;
    }

    private void setupStudentTableColumns(TableView<Student> table) {
        TableColumn<Student, String> idCol = new TableColumn<>("Student ID");
        idCol.setPrefWidth(120);
        idCol.setCellValueFactory(cellData -> cellData.getValue().studentIdProperty());

        TableColumn<Student, String> nameCol = new TableColumn<>("Student Name");
        nameCol.setPrefWidth(180);
        nameCol.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(cellData.getValue().getFirstName() + " " + cellData.getValue().getLastName()));

        TableColumn<Student, String> classCol = new TableColumn<>("Class");
        classCol.setPrefWidth(150);
        classCol.setCellValueFactory(cellData -> cellData.getValue().classNameProperty());

        TableColumn<Student, String> dateCol = new TableColumn<>("Enrollment Date");
        dateCol.setPrefWidth(150);
        dateCol.setCellValueFactory(cellData -> {
            LocalDateTime createdAt = cellData.getValue().getCreatedAt();
            if (createdAt != null) {
                return new javafx.beans.property.SimpleStringProperty(createdAt.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
            }
            return new javafx.beans.property.SimpleStringProperty("");
        });

        table.getColumns().addAll(idCol, nameCol, classCol, dateCol);
    }

    private void setupInstructorTableColumns(TableView<Instructor> table) {
        TableColumn<Instructor, String> idCol = new TableColumn<>("Instructor ID");
        idCol.setPrefWidth(120);
        idCol.setCellValueFactory(cellData -> cellData.getValue().teacherIdProperty());

        TableColumn<Instructor, String> nameCol = new TableColumn<>("Instructor Name");
        nameCol.setPrefWidth(180);
        nameCol.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(cellData.getValue().getFirstName() + " " + cellData.getValue().getLastName()));

        TableColumn<Instructor, String> subjectCol = new TableColumn<>("Subject");
        subjectCol.setPrefWidth(180);
        subjectCol.setCellValueFactory(cellData -> cellData.getValue().subjectNameProperty());

        TableColumn<Instructor, String> dateCol = new TableColumn<>("Hire Date");
        dateCol.setPrefWidth(150);
        dateCol.setCellValueFactory(cellData -> {
            LocalDateTime createdAt = cellData.getValue().getCreatedAt();
            if (createdAt != null) {
                return new javafx.beans.property.SimpleStringProperty(createdAt.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
            }
            return new javafx.beans.property.SimpleStringProperty("");
        });

        table.getColumns().addAll(idCol, nameCol, subjectCol, dateCol);
    }

    private void loadMetrics() {
        try {
            if (metricsContainer != null) {
                metricsContainer.getChildren().clear();

                int totalStudents = studentService.getTotalStudents();
                int totalInstructors = instructorService.getTotalTeachers();
                int totalSubjects = subjectService.getTotalSubjects();
                int activeSessions = sessionService.getActiveSessionsCount();

                createMetricCard("Total Students", String.valueOf(totalStudents), "students-icon");
                createMetricCard("Total Instructors", String.valueOf(totalInstructors), "teachers-icon");
                createMetricCard("Total Subjects", String.valueOf(totalSubjects), "subjects-icon");
                createMetricCard("Active Sessions", String.valueOf(activeSessions), "sessions-icon");
            }
        } catch (Exception e) {
            logger.error("Error loading metrics", e);
            AlertUtil.showError("Data Error", "Could not load dashboard metrics");
        }
    }

    private void createMetricCard(String title, String value, String iconStyle) {
        VBox card = new VBox(12);
        card.getStyleClass().add("metric-card");
        card.getStyleClass().add(iconStyle);
        card.setPrefSize(220, 130);

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("metric-title");

        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("metric-value");

        card.getChildren().addAll(titleLabel, valueLabel);
        metricsContainer.getChildren().add(card);
    }

    private void clearCharts() {
        // Clear existing chart data
        if (enrollmentChartCard != null && !enrollmentChartCard.getChildren().isEmpty()) {
            LineChart<String, Number> chart = (LineChart<String, Number>) enrollmentChartCard.getChildren().get(1);
            chart.getData().clear();
        }
        if (performanceChartCard != null && !performanceChartCard.getChildren().isEmpty()) {
            BarChart<String, Number> chart = (BarChart<String, Number>) performanceChartCard.getChildren().get(1);
            chart.getData().clear();
        }
    }

    private void loadChartData() {
        try {
            // Load enrollment data for line chart
            if (enrollmentChartCard != null && !enrollmentChartCard.getChildren().isEmpty()) {
                LineChart<String, Number> enrollmentChart = (LineChart<String, Number>) enrollmentChartCard.getChildren().get(1);
                XYChart.Series<String, Number> enrollmentSeries = new XYChart.Series<>();
                enrollmentSeries.setName("Enrollments");

                List<Object[]> enrollmentData = studentService.getEnrollmentTrend();
                for (Object[] data : enrollmentData) {
                    String month = (String) data[0];
                    Number count = (Number) data[1];
                    String formattedMonth = DateUtil.formatYearMonth(month);
                    enrollmentSeries.getData().add(new XYChart.Data<>(formattedMonth, count));
                }
                enrollmentChart.getData().add(enrollmentSeries);
                addLineChartTooltips(enrollmentSeries);
            }

            // Load performance data for bar chart
            if (performanceChartCard != null && !performanceChartCard.getChildren().isEmpty()) {
                BarChart<String, Number> performanceChart = (BarChart<String, Number>) performanceChartCard.getChildren().get(1);
                XYChart.Series<String, Number> performanceSeries = new XYChart.Series<>();
                performanceSeries.setName("Performance");

                List<Object[]> performanceData = resultService.getAveragePerformanceBySubject();
                String[] colors = {"#4e73df", "#1cc88a", "#36b9cc", "#f6c23e", "#e74a3b",
                        "#9d53d8", "#375a7f", "#2ecc71", "#e67e22", "#9b59b6"};

                int colorIndex = 0;
                for (Object[] data : performanceData) {
                    String subject = (String) data[0];
                    Number average = (Number) data[1];
                    String displaySubject = subject.length() > 15 ? subject.substring(0, 12) + "..." : subject;

                    XYChart.Data<String, Number> chartData = new XYChart.Data<>(displaySubject, average);
                    performanceSeries.getData().add(chartData);

                    final int currentColorIndex = colorIndex;
                    if (currentColorIndex < colors.length) {
                        chartData.nodeProperty().addListener((obs, oldNode, newNode) -> {
                            if (newNode != null) {
                                String barColor = colors[currentColorIndex % colors.length];
                                newNode.setStyle("-fx-bar-fill: " + barColor + ";");
                            }
                        });
                    }
                    colorIndex++;
                }
                performanceChart.getData().add(performanceSeries);
                addBarChartTooltips(performanceSeries);
            }
        } catch (Exception e) {
            logger.error("Error loading chart data", e);
            AlertUtil.showError("Data Error", "Could not load chart data");
        }
    }

    private void addLineChartTooltips(XYChart.Series<String, Number> series) {
        for (XYChart.Data<String, Number> data : series.getData()) {
            Tooltip tooltip = new Tooltip(
                    data.getXValue() + "\nStudents: " + data.getYValue()
            );
            tooltip.setStyle("-fx-font-size: 12px; -fx-background-color: rgba(0,0,0,0.8); -fx-text-fill: white; -fx-padding: 5px;");

            data.nodeProperty().addListener((obs, oldNode, newNode) -> {
                if (newNode != null) {
                    Tooltip.install(newNode, tooltip);
                }
            });
        }
    }

    private void addBarChartTooltips(XYChart.Series<String, Number> series) {
        for (XYChart.Data<String, Number> data : series.getData()) {
            Tooltip tooltip = new Tooltip(
                    data.getXValue() + "\nScore: " + String.format("%.1f%%", data.getYValue())
            );
            tooltip.setStyle("-fx-font-size: 12px; -fx-background-color: rgba(0,0,0,0.8); -fx-text-fill: white; -fx-padding: 5px;");

            data.nodeProperty().addListener((obs, oldNode, newNode) -> {
                if (newNode != null) {
                    Tooltip.install(newNode, tooltip);
                }
            });
        }
    }

    private void loadTableData() {
        try {
            studentData.clear();
            List<Student> students = studentService.getRecentStudents(50);
            studentData.addAll(students);
            updateStudentPagination();

            instructorData.clear();
            List<Instructor> instructors = instructorService.getRecentTeachers(50);
            instructorData.addAll(instructors);
            updateInstructorPagination();
        } catch (Exception e) {
            logger.error("Error loading table data", e);
            AlertUtil.showError("Data Error", "Could not load table data");
        }
    }

    private void resetFilters() {
        if (studentSearchField != null) studentSearchField.clear();
        if (instructorSearchField != null) instructorSearchField.clear();
    }

    private void filterStudents() {
        if (studentSearchField == null || recentStudentsTable == null) return;

        String searchText = studentSearchField.getText().toLowerCase();
        ObservableList<Student> filtered = FXCollections.observableArrayList();

        for (Student student : studentData) {
            boolean matchesSearch = searchText.isEmpty() ||
                    student.getStudentId().toLowerCase().contains(searchText) ||
                    student.getFirstName().toLowerCase().contains(searchText) ||
                    student.getLastName().toLowerCase().contains(searchText) ||
                    (student.getClassName() != null && student.getClassName().toLowerCase().contains(searchText));
            if (matchesSearch) {
                filtered.add(student);
            }
        }

        studentPagination.setPageCount((int) Math.ceil((double) filtered.size() / PAGE_SIZE));
        studentPagination.setCurrentPageIndex(0);
        recentStudentsTable.setItems(getPage(filtered, 0, PAGE_SIZE));
    }

    private void filterInstructors() {
        if (instructorSearchField == null || recentInstructorsTable == null) return;

        String searchText = instructorSearchField.getText().toLowerCase();
        ObservableList<Instructor> filtered = FXCollections.observableArrayList();

        for (Instructor instructor : instructorData) {
            boolean matchesSearch = searchText.isEmpty() ||
                    instructor.getTeacherId().toLowerCase().contains(searchText) ||
                    instructor.getFirstName().toLowerCase().contains(searchText) ||
                    instructor.getLastName().toLowerCase().contains(searchText) ||
                    (instructor.getSubjectName() != null && instructor.getSubjectName().toLowerCase().contains(searchText));
            if (matchesSearch) {
                filtered.add(instructor);
            }
        }

        instructorPagination.setPageCount((int) Math.ceil((double) filtered.size() / PAGE_SIZE));
        instructorPagination.setCurrentPageIndex(0);
        recentInstructorsTable.setItems(getPage(filtered, 0, PAGE_SIZE));
    }

    private void setupSearchFields() {
        if (studentSearchField != null) {
            studentSearchField.textProperty().addListener((obs, oldVal, newVal) -> filterStudents());
        }
        if (instructorSearchField != null) {
            instructorSearchField.textProperty().addListener((obs, oldVal, newVal) -> filterInstructors());
        }
    }

    private void setupPagination() {
        if (studentPagination != null) {
            studentPagination.currentPageIndexProperty().addListener((obs, oldVal, newVal) -> updateStudentTable());
        }
        if (instructorPagination != null) {
            instructorPagination.currentPageIndexProperty().addListener((obs, oldVal, newVal) -> updateInstructorTable());
        }
    }

    private void updateStudentPagination() {
        if (studentPagination == null) return;
        studentPagination.setPageCount((int) Math.ceil((double) studentData.size() / PAGE_SIZE));
        studentPagination.setCurrentPageIndex(0);
        updateStudentTable();
    }

    private void updateInstructorPagination() {
        if (instructorPagination == null) return;
        instructorPagination.setPageCount((int) Math.ceil((double) instructorData.size() / PAGE_SIZE));
        instructorPagination.setCurrentPageIndex(0);
        updateInstructorTable();
    }

    private void updateStudentTable() {
        if (studentPagination == null || recentStudentsTable == null) return;
        int currentPage = studentPagination.getCurrentPageIndex();
        recentStudentsTable.setItems(getPage(studentData, currentPage, PAGE_SIZE));
    }

    private void updateInstructorTable() {
        if (instructorPagination == null || recentInstructorsTable == null) return;
        int currentPage = instructorPagination.getCurrentPageIndex();
        recentInstructorsTable.setItems(getPage(instructorData, currentPage, PAGE_SIZE));
    }

    private <T> ObservableList<T> getPage(ObservableList<T> data, int page, int size) {
        int fromIndex = page * size;
        int toIndex = Math.min(fromIndex + size, data.size());
        if (fromIndex >= data.size()) {
            return FXCollections.observableArrayList();
        }
        return FXCollections.observableArrayList(data.subList(fromIndex, toIndex));
    }

    private void updateWindowTitle(String title) {
        if (menuContainer != null && menuContainer.getScene() != null) {
            javafx.application.Platform.runLater(() -> {
                try {
                    Stage stage = (Stage) menuContainer.getScene().getWindow();
                    if (stage != null) {
                        stage.setTitle(title);
                    }
                } catch (Exception e) {
                    logger.debug("Could not update window title (window not ready): {}", title);
                }
            });
        }
    }

    @FXML
    protected void handleRefresh() {
        showDashboardContent();
    }

    @FXML
    protected void handleLogout() {
        SessionManager.getInstance().logout();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
            Parent root = loader.load();

            Scene loginScene = new Scene(root);
            loginScene.getStylesheets().add(getClass().getResource("/styles/style.css").toExternalForm());

            Stage stage = (Stage) menuContainer.getScene().getWindow();
            stage.setScene(loginScene);
            stage.setTitle("College Management System - Login");
        } catch (IOException e) {
            logger.error("Error loading login screen", e);
            System.exit(1);
        }
    }
}


// src/main/java/com/college/controller/DashboardController.java
/*
package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.model.Instructor;
import com.college.collegemanagementsystem.model.Student;
import com.college.collegemanagementsystem.security.SessionManager;
import com.college.collegemanagementsystem.service.*;
import com.college.collegemanagementsystem.util.AlertUtil;
import com.college.collegemanagementsystem.util.DateUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

public class DashboardController {
    private static final Logger logger = LogManager.getLogger(DashboardController.class);

    @FXML
    private HBox metricsContainer;
    @FXML
    private LineChart<String, Number> enrollmentLineChart;
    @FXML
    private BarChart<String, Number> performanceBarChart;
    @FXML
    private TableView<Student> recentStudentsTable;
    @FXML
    private TableColumn<Student, String> studentIdCol;
    @FXML
    private TableColumn<Student, String> studentNameCol;
    @FXML
    private TableColumn<Student, String> classNameCol;
    @FXML
    private TableColumn<Student, String> enrollmentDateCol;
    @FXML
    private TableView<Instructor> recentTeachersTable;
    @FXML
    private TableColumn<Instructor, String> teacherIdCol;
    @FXML
    private TableColumn<Instructor, String> teacherNameCol;
    @FXML
    private TableColumn<Instructor, String> subjectCol;
    @FXML
    private TableColumn<Instructor, String> hireDateCol;
    @FXML
    private DatePicker startDatePicker;
    @FXML
    private DatePicker endDatePicker;
    @FXML
    private ImageView logoImageView;
    @FXML
    private TextField studentSearchField;
    @FXML
    private TextField teacherSearchField;
    @FXML
    private Pagination studentPagination;
    @FXML
    private Pagination teacherPagination;
    @FXML
    private VBox menuContainer;
    @FXML
    private VBox mainContentArea;

    private StudentService studentService = new StudentService();
    private InstructorService teacherService = new InstructorService();
    private SubjectService subjectService = new SubjectService();
    private ClassService classService = new ClassService();
    private SessionService sessionService = new SessionService();
    private TermService termService = new TermService();
    private ResultService resultService = new ResultService();

    private ObservableList<Student> studentData = FXCollections.observableArrayList();
    private ObservableList<Instructor> teacherData = FXCollections.observableArrayList();
    private static final int PAGE_SIZE = 10;
    private boolean dashboardContentLoaded = false;

        @FXML
        public void initialize() {
            loadLogoSafely();
            // Set up window size AFTER the scene is ready
            setupWindowSizeWhenReady();
            // Build menu and set up UI first
            updateUserInterface();

            // Load dashboard content immediately
            showDashboardContent();

        }

    private void loadLogoSafely() {
        try {
            URL logoUrl = getClass().getResource("/images/logo.png");
            if (logoUrl != null) {
                Image logoImage = new Image(logoUrl.toExternalForm());
                if (logoImage.getException() == null) {
                    logoImageView.setImage(logoImage);
                    logoImageView.setVisible(true);
                    //fallbackLogo.setVisible(false);
                } else {
                    logoImageView.setVisible(false);
                    //fallbackLogo.setVisible(true);
                }
            } else {
                logoImageView.setVisible(false);
                //fallbackLogo.setVisible(true);
            }
        } catch (Exception e) {
            logger.warn("Could not load logo image", e);
            logoImageView.setVisible(false);
        }
    }

    private void setupWindowSizeWhenReady() {
        javafx.application.Platform.runLater(() -> {
            try {
                // Use menuContainer instead of welcomeLabel to get the stage
                Stage stage = (Stage) menuContainer.getScene().getWindow();

                Screen screen = Screen.getPrimary();
                javafx.geometry.Rectangle2D bounds = screen.getVisualBounds();

                double windowWidth = bounds.getWidth() * 0.75;
                double windowHeight = bounds.getHeight() * 0.90;

                stage.setMinWidth(1000);
                stage.setMinHeight(700);
                stage.setWidth(windowWidth);
                stage.setHeight(windowHeight);

                stage.setX(bounds.getMinX() + (bounds.getWidth() - windowWidth) / 2);
                stage.setY(bounds.getMinY() + (bounds.getHeight() - windowHeight) / 2);

            } catch (Exception e) {
                logger.warn("Could not set window size", e);
                try {
                    Stage stage = (Stage) menuContainer.getScene().getWindow();
                    stage.setMinWidth(1000);
                    stage.setMinHeight(700);
                    stage.setWidth(1200);
                    stage.setHeight(800);
                } catch (Exception ex) {
                    logger.warn("Could not set fallback window size", ex);
                }
            }
        });
    }

        private void updateUserInterface() {
            String role = SessionManager.getInstance().getCurrentUserRole();
            //welcomeLabel.setText("Welcome, " + role.toLowerCase() + "!");
            buildMenu(role);
        }

        // Helper method to update window title safely
        private void updateWindowTitle(String title) {
            try {
                Stage stage = (Stage) menuContainer.getScene().getWindow();
                stage.setTitle(title);
            } catch (Exception e) {
                logger.warn("Could not update window title", e);
            }
        }

        private void buildMenu(String role) {
            menuContainer.getChildren().clear();

            // Common menu items for all roles
            addMenuItem("Dashboard", "dashboard");
            addMenuItem("Students", "student");
            addMenuItem("Instructors", "instructor");
            addMenuItem("Subjects", "subject");
            addMenuItem("Classes", "class");
            addMenuItem("Sessions", "session");
            addMenuItem("Terms", "term");
            addMenuItem("Results", "result");
            addMenuItem("Report Cards", "report-card");

            // Admin-only menu items
            if ("ADMIN".equals(role)) {
                addMenuItem("User Management", "user");
            }
        }

        private void addMenuItem(String text, String viewName) {
            Button button = new Button(text);
            button.getStyleClass().add("menu-button");
            button.setOnAction(e -> loadViewContent(viewName));
            menuContainer.getChildren().add(button);
        }

        private void loadViewContent(String viewName) {
            try {
                if ("dashboard".equals(viewName)) {
                    showDashboardContent();
                    return;
                }

                FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/" + viewName + ".fxml"));
                Parent viewContent = loader.load();

                mainContentArea.getChildren().clear();
                mainContentArea.getChildren().add(viewContent);

                updateWindowTitle("College Management System - " + viewName.replace("-", " "));

            } catch (IOException e) {
                logger.error("Error loading view: {}", viewName, e);
                AlertUtil.showError("Navigation Error", "Could not load the requested view: " + e.getMessage());
            }
        }

        private void showDashboardContent() {
            if (!dashboardContentLoaded) {
                createDashboardContentStructure();
                dashboardContentLoaded = true;
            }

            mainContentArea.getChildren().clear();
            mainContentArea.getChildren().addAll(
                    metricsContainer,
                    createChartsContainer(),
                    createStudentsTableSection(),
                    createTeachersTableSection()
            );

            loadMetrics();
            if (enrollmentLineChart != null) enrollmentLineChart.getData().clear();
            if (performanceBarChart != null) performanceBarChart.getData().clear();
            loadChartData();
            loadTableData();

            resetFilters();
            // Update title
            updateWindowTitle("College Management System - Dashboard");
        }

        private HBox createChartsContainer() {
        HBox chartsContainer = new HBox(25);
        chartsContainer.getStyleClass().add("charts-container");
        chartsContainer.setAlignment(Pos.CENTER);

        // Create enhanced line chart with hover tooltips
        LineChart<String, Number> enrollmentLineChart = createEnhancedLineChart();

        // Create enhanced bar chart with hover tooltips and custom styling
        BarChart<String, Number> performanceBarChart = createEnhancedBarChart();

        chartsContainer.getChildren().addAll(enrollmentLineChart, performanceBarChart);

        // Store references
        this.enrollmentLineChart = enrollmentLineChart;
        this.performanceBarChart = performanceBarChart;

        return chartsContainer;
    }

    private LineChart<String, Number> createEnhancedLineChart() {
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        yAxis.setForceZeroInRange(false);

        LineChart<String, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle("Student Enrollment Trend");
        chart.setLegendVisible(false);
        chart.setPrefSize(820, 620);
        chart.getXAxis().setLabel("Month");
        chart.getYAxis().setLabel("Number of Students");
        chart.setCreateSymbols(true);
        chart.setAnimated(false);

        return chart;
    }

    private BarChart<String, Number> createEnhancedBarChart() {
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        yAxis.setForceZeroInRange(false);

        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle("Average Performance by Subject");
        chart.setLegendVisible(false);
        chart.setPrefSize(820, 620);
        chart.getXAxis().setLabel("Subject");
        chart.getYAxis().setLabel("Average Score (%)");
        chart.setAnimated(false);

        // Make bars thinner
        chart.setBarGap(8);
        chart.setCategoryGap(20);

        return chart;
    }

        private void createDashboardContentStructure() {
            // Metric Area
            HBox metricsContainer = new HBox(25);
            metricsContainer.getStyleClass().add("metrics-container");
            metricsContainer.setAlignment(Pos.CENTER);
            this.metricsContainer = metricsContainer;
        }

        private VBox createStudentsTableSection() {
            VBox section = new VBox(12);

            HBox header = new HBox(15);
            header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            Label title = new Label("Recent Students");
            title.getStyleClass().add("table-title");
            TextField searchField = new TextField();
            searchField.setPromptText("Search students...");
            searchField.getStyleClass().add("search-field");
            header.getChildren().addAll(title, new Region(), searchField);
            HBox.setHgrow(header.getChildren().get(1), javafx.scene.layout.Priority.ALWAYS);

            TableView<Student> table = new TableView<>();
            table.setPrefHeight(300);
            table.setMinHeight(220);

            // Setup columns
            TableColumn<Student, String> idCol = new TableColumn<>("Student ID");
            idCol.setPrefWidth(130);
            idCol.setCellValueFactory(cellData -> cellData.getValue().studentIdProperty());

            TableColumn<Student, String> nameCol = new TableColumn<>("Student Name");
            nameCol.setPrefWidth(190);
            nameCol.setCellValueFactory(cellData ->
                    new javafx.beans.property.SimpleStringProperty(cellData.getValue().getFirstName() + " " + cellData.getValue().getLastName()));

            TableColumn<Student, String> classCol = new TableColumn<>("Class");
            classCol.setPrefWidth(160);
            classCol.setCellValueFactory(cellData -> cellData.getValue().classNameProperty());

            TableColumn<Student, String> dateCol = new TableColumn<>("Enrollment Date");
            dateCol.setPrefWidth(160);
            dateCol.setCellValueFactory(cellData -> {
                LocalDateTime createdAt = cellData.getValue().getCreatedAt();
                if (createdAt != null) {
                    return new javafx.beans.property.SimpleStringProperty(createdAt.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
                }
                return new javafx.beans.property.SimpleStringProperty("");
            });

            table.getColumns().addAll(idCol, nameCol, classCol, dateCol);

            Pagination pagination = new Pagination();
            pagination.setMaxPageIndicatorCount(5);

            section.getChildren().addAll(header, table, pagination);

            // Store references
            recentStudentsTable = table;
            studentSearchField = searchField;
            studentPagination = pagination;

            return section;
        }

        private VBox createTeachersTableSection() {
            VBox section = new VBox(12);

            HBox header = new HBox(15);
            header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            Label title = new Label("Recent Instructors");
            title.getStyleClass().add("table-title");
            TextField searchField = new TextField();
            searchField.setPromptText("Search instructors...");
            searchField.getStyleClass().add("search-field");
            header.getChildren().addAll(title, new Region(), searchField);
            HBox.setHgrow(header.getChildren().get(1), Priority.ALWAYS);

            TableView<Instructor> table = new TableView<>();
            table.setPrefHeight(300);
            table.setMinHeight(220);

            // Setup columns
            TableColumn<Instructor, String> idCol = new TableColumn<>("Instructor ID");
            idCol.setPrefWidth(130);
            idCol.setCellValueFactory(cellData -> cellData.getValue().teacherIdProperty());

            TableColumn<Instructor, String> nameCol = new TableColumn<>("Teacher Name");
            nameCol.setPrefWidth(190);
            nameCol.setCellValueFactory(cellData ->
                    new javafx.beans.property.SimpleStringProperty(cellData.getValue().getFirstName() + " " + cellData.getValue().getLastName()));

            TableColumn<Instructor, String> subjectCol = new TableColumn<>("Subject");
            subjectCol.setPrefWidth(190);
            subjectCol.setCellValueFactory(cellData -> cellData.getValue().subjectNameProperty());

            TableColumn<Instructor, String> dateCol = new TableColumn<>("Hire Date");
            dateCol.setPrefWidth(160);
            dateCol.setCellValueFactory(cellData -> {
                String createdAtStr = cellData.getValue().getCreatedAt();
                if (createdAtStr != null && !createdAtStr.trim().isEmpty()) {
                    if (createdAtStr.length() >= 10) {
                        String datePart = createdAtStr.substring(0, 10);
                        try {
                            LocalDate date = LocalDate.parse(datePart, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                            return new SimpleStringProperty(date.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
                        } catch (Exception e) {
                            return new SimpleStringProperty(createdAtStr);
                        }
                    }
                }
                return new SimpleStringProperty("");
            });

            table.getColumns().addAll(idCol, nameCol, subjectCol, dateCol);

            Pagination pagination = new Pagination();
            pagination.setMaxPageIndicatorCount(5);

            section.getChildren().addAll(header, table, pagination);

            // Store references
            recentTeachersTable = table;
            teacherSearchField = searchField;
            teacherPagination = pagination;

            return section;
        }

        private void loadMetrics() {
            try {
                if (metricsContainer != null) {
                    metricsContainer.getChildren().clear();

                    int totalStudents = studentService.getTotalStudents();
                    int totalTeachers = teacherService.getTotalTeachers();
                    int totalSubjects = subjectService.getTotalSubjects();
                    int activeSessions = sessionService.getActiveSessionsCount();

                    createMetricCard("Total Students", String.valueOf(totalStudents), "students-icon");
                    createMetricCard("Total Instructors", String.valueOf(totalTeachers), "teachers-icon");
                    createMetricCard("Total Subjects", String.valueOf(totalSubjects), "subjects-icon");
                    createMetricCard("Active Sessions", String.valueOf(activeSessions), "sessions-icon");
                }
            } catch (Exception e) {
                logger.error("Error loading metrics", e);
                AlertUtil.showError("Data Error", "Could not load dashboard metrics");
            }
        }

        private void createMetricCard(String title, String value, String iconStyle) {
            VBox card = new VBox(12);
            card.getStyleClass().add("metric-card");
            card.getStyleClass().add(iconStyle);
            card.setPrefSize(220, 130);

            Label titleLabel = new Label(title);
            titleLabel.getStyleClass().add("metric-title");

            Label valueLabel = new Label(value);
            valueLabel.getStyleClass().add("metric-value");

            card.getChildren().addAll(titleLabel, valueLabel);
            metricsContainer.getChildren().add(card);
        }

    // Replace your loadChartData method with this fixed version:
    private void loadChartData() {
        try {
            if (enrollmentLineChart != null && performanceBarChart != null) {
                // Clear existing data
                enrollmentLineChart.getData().clear();
                performanceBarChart.getData().clear();

                // Load enrollment data for line chart
                XYChart.Series<String, Number> enrollmentSeries = new XYChart.Series<>();
                enrollmentSeries.setName("Enrollments");

                List<Object[]> enrollmentData = studentService.getEnrollmentTrend();
                for (Object[] data : enrollmentData) {
                    String month = (String) data[0];
                    Number count = (Number) data[1];
                    String formattedMonth = DateUtil.formatYearMonth(month);

                    XYChart.Data<String, Number> chartData = new XYChart.Data<>(formattedMonth, count);
                    enrollmentSeries.getData().add(chartData);
                }
                enrollmentLineChart.getData().add(enrollmentSeries);

                // Add hover tooltips to line chart
                addLineChartTooltips(enrollmentSeries);

                // Load performance data for bar chart
                XYChart.Series<String, Number> performanceSeries = new XYChart.Series<>();
                performanceSeries.setName("Performance");

                List<Object[]> performanceData = resultService.getAveragePerformanceBySubject();
                String[] colors = {"#4e73df", "#1cc88a", "#36b9cc", "#f6c23e", "#e74a3b",
                        "#9d53d8", "#375a7f", "#2ecc71", "#e67e22", "#9b59b6"};

                int colorIndex = 0;
                for (Object[] data : performanceData) {
                    String subject = (String) data[0];
                    Number average = (Number) data[1];
                    String displaySubject = subject.length() > 15 ? subject.substring(0, 12) + "..." : subject;

                    XYChart.Data<String, Number> chartData = new XYChart.Data<>(displaySubject, average);
                    performanceSeries.getData().add(chartData);

                    // Apply different colors to bars - FIXED SCOPE ISSUE
                    final int currentColorIndex = colorIndex; // Capture current value
                    if (currentColorIndex < colors.length) {
                        chartData.nodeProperty().addListener((obs, oldNode, newNode) -> {
                            if (newNode != null) {
                                String barColor = colors[currentColorIndex % colors.length];
                                newNode.setStyle("-fx-bar-fill: " + barColor + ";");
                            }
                        });
                    }
                    colorIndex++;
                }
                performanceBarChart.getData().add(performanceSeries);

                // Add hover tooltips to bar chart
                addBarChartTooltips(performanceSeries);

            }
        } catch (Exception e) {
            logger.error("Error loading chart data", e);
            AlertUtil.showError("Data Error", "Could not load chart data");
        }
    }

    // Fixed tooltip methods using proper JavaFX tooltip approach
    private void addLineChartTooltips(XYChart.Series<String, Number> series) {
        for (XYChart.Data<String, Number> data : series.getData()) {
            Tooltip tooltip = new Tooltip(
                    data.getXValue() + "\nStudents: " + data.getYValue()
            );
            tooltip.setStyle("-fx-font-size: 12px; -fx-background-color: rgba(0,0,0,0.8); -fx-text-fill: white; -fx-padding: 5px;");

            data.nodeProperty().addListener((obs, oldNode, newNode) -> {
                if (newNode != null) {
                    Tooltip.install(newNode, tooltip);
                }
            });
        }
    }

    private void addBarChartTooltips(XYChart.Series<String, Number> series) {
        for (XYChart.Data<String, Number> data : series.getData()) {
            Tooltip tooltip = new Tooltip(
                    data.getXValue() + "\nScore: " + String.format("%.1f%%", data.getYValue())
            );
            tooltip.setStyle("-fx-font-size: 12px; -fx-background-color: rgba(0,0,0,0.8); -fx-text-fill: white; -fx-padding: 5px;");

            data.nodeProperty().addListener((obs, oldNode, newNode) -> {
                if (newNode != null) {
                    Tooltip.install(newNode, tooltip);
                }
            });
        }
    }

        private void loadTableData() {
            try {
                // Load students
                studentData.clear();
                List<Student> students = studentService.getRecentStudents(50);
                studentData.addAll(students);
                updateStudentPagination();

                // Load teachers
                teacherData.clear();
                List<Instructor> teachers = teacherService.getRecentTeachers(50);
                teacherData.addAll(teachers);
                updateTeacherPagination();
            } catch (Exception e) {
                logger.error("Error loading table data", e);
                AlertUtil.showError("Data Error", "Could not load table data");
            }
        }

        private void setupDatePickers() {
            // Set default date range to last 30 days
            endDatePicker.setValue(LocalDate.now());
            startDatePicker.setValue(LocalDate.now().minusDays(30));

            startDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> filterTables());
            endDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> filterTables());
        }

        private void setupSearchFields() {
            if (studentSearchField != null) {
                studentSearchField.textProperty().addListener((obs, oldVal, newVal) -> filterStudents());
            }
            if (teacherSearchField != null) {
                teacherSearchField.textProperty().addListener((obs, oldVal, newVal) -> filterTeachers());
            }
        }

        private void setupPagination() {
            if (studentPagination != null) {
                studentPagination.currentPageIndexProperty().addListener((obs, oldVal, newVal) -> updateStudentTable());
            }
            if (teacherPagination != null) {
                teacherPagination.currentPageIndexProperty().addListener((obs, oldVal, newVal) -> updateTeacherTable());
            }
        }

        private void resetFilters() {
            if (studentSearchField != null) studentSearchField.clear();
            if (teacherSearchField != null) teacherSearchField.clear();
            if (startDatePicker != null) startDatePicker.setValue(LocalDate.now().minusDays(30));
            if (endDatePicker != null) endDatePicker.setValue(LocalDate.now());
        }

        private void filterTables() {
            filterStudents();
            filterTeachers();
        }

        private void filterStudents() {
            if (studentSearchField == null || recentStudentsTable == null) return;

            String searchText = studentSearchField.getText().toLowerCase();
            LocalDate startDate = startDatePicker.getValue();
            LocalDate endDate = endDatePicker.getValue();

            ObservableList<Student> filtered = FXCollections.observableArrayList();
            for (Student student : studentData) {
                boolean matchesSearch = searchText.isEmpty() ||
                        student.getStudentId().toLowerCase().contains(searchText) ||
                        student.getFirstName().toLowerCase().contains(searchText) ||
                        student.getLastName().toLowerCase().contains(searchText) ||
                        (student.getClassName() != null && student.getClassName().toLowerCase().contains(searchText));

                boolean matchesDate = true;
                LocalDateTime createdAt = student.getCreatedAt();
                if (createdAt != null) {
                    LocalDate createdDate = createdAt.toLocalDate();
                    if (startDate != null && createdDate.isBefore(startDate)) {
                        matchesDate = false;
                    }
                    if (endDate != null && createdDate.isAfter(endDate)) {
                        matchesDate = false;
                    }
                }

                if (matchesSearch && matchesDate) {
                    filtered.add(student);
                }
            }

            studentPagination.setPageCount((int) Math.ceil((double) filtered.size() / PAGE_SIZE));
            studentPagination.setCurrentPageIndex(0);
            recentStudentsTable.setItems(getPage(filtered, 0, PAGE_SIZE));
        }

        private void filterTeachers() {
            if (teacherSearchField == null || recentTeachersTable == null) return;

            String searchText = teacherSearchField.getText().toLowerCase();
            LocalDate startDate = startDatePicker.getValue();
            LocalDate endDate = endDatePicker.getValue();

            ObservableList<Instructor> filtered = FXCollections.observableArrayList();
            for (Instructor teacher : teacherData) {
                boolean matchesSearch = searchText.isEmpty() ||
                        teacher.getTeacherId().toLowerCase().contains(searchText) ||
                        teacher.getFirstName().toLowerCase().contains(searchText) ||
                        teacher.getLastName().toLowerCase().contains(searchText) ||
                        (teacher.getSubjectName() != null && teacher.getSubjectName().toLowerCase().contains(searchText));

                boolean matchesDate = true;
                String createdAtStr = teacher.getCreatedAt();
                if (createdAtStr != null && !createdAtStr.trim().isEmpty()) {
                    try {
                        LocalDateTime createdAt = LocalDateTime.parse(createdAtStr, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.S"));
                        LocalDate createdDate = createdAt.toLocalDate();

                        if (startDate != null && createdDate.isBefore(startDate)) {
                            matchesDate = false;
                        }
                        if (endDate != null && createdDate.isAfter(endDate)) {
                            matchesDate = false;
                        }
                    } catch (DateTimeParseException e) {
                        try {
                            LocalDateTime createdAt = LocalDateTime.parse(createdAtStr, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                            LocalDate createdDate = createdAt.toLocalDate();

                            if (startDate != null && createdDate.isBefore(startDate)) {
                                matchesDate = false;
                            }
                            if (endDate != null && createdDate.isAfter(endDate)) {
                                matchesDate = false;
                            }
                        } catch (DateTimeParseException e2) {
                            matchesDate = true;
                        }
                    }
                } else {
                    matchesDate = true;
                }

                if (matchesSearch && matchesDate) {
                    filtered.add(teacher);
                }
            }

            teacherPagination.setPageCount((int) Math.ceil((double) filtered.size() / PAGE_SIZE));
            teacherPagination.setCurrentPageIndex(0);
            recentTeachersTable.setItems(getPage(filtered, 0, PAGE_SIZE));
        }

        private void updateStudentPagination() {
            if (studentPagination == null) return;
            studentPagination.setPageCount((int) Math.ceil((double) studentData.size() / PAGE_SIZE));
            studentPagination.setCurrentPageIndex(0);
            updateStudentTable();
        }

        private void updateTeacherPagination() {
            if (teacherPagination == null) return;
            teacherPagination.setPageCount((int) Math.ceil((double) teacherData.size() / PAGE_SIZE));
            teacherPagination.setCurrentPageIndex(0);
            updateTeacherTable();
        }

        private void updateStudentTable() {
            if (studentPagination == null || recentStudentsTable == null) return;
            int currentPage = studentPagination.getCurrentPageIndex();
            recentStudentsTable.setItems(getPage(studentData, currentPage, PAGE_SIZE));
        }

        private void updateTeacherTable() {
            if (teacherPagination == null || recentTeachersTable == null) return;
            int currentPage = teacherPagination.getCurrentPageIndex();
            recentTeachersTable.setItems(getPage(teacherData, currentPage, PAGE_SIZE));
        }

        private <T> ObservableList<T> getPage(ObservableList<T> data, int page, int size) {
            int fromIndex = page * size;
            int toIndex = Math.min(fromIndex + size, data.size());
            if (fromIndex >= data.size()) {
                return FXCollections.observableArrayList();
            }
            return FXCollections.observableArrayList(data.subList(fromIndex, toIndex));
        }

        @FXML
        protected void handleRefresh() {
            showDashboardContent();
        }

    @FXML
    protected void handleLogout() {
        SessionManager.getInstance().logout();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
            Parent root = loader.load();

            Scene loginScene = new Scene(root);
            loginScene.getStylesheets().add(getClass().getResource("/styles/style.css").toExternalForm());

            // Get stage from any available control
            Stage stage = (Stage) menuContainer.getScene().getWindow();
            stage.setScene(loginScene);
            stage.setTitle("College Management System - Login");
        } catch (IOException e) {
            logger.error("Error loading login screen", e);
            System.exit(1);
        }
    }

}
*/
