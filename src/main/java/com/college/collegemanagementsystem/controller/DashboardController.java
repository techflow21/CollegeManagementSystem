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
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class DashboardController {
    private static final Logger logger = LogManager.getLogger(DashboardController.class);

    @FXML
    private Label welcomeLabel;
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
    private TextField studentSearchField;
    @FXML
    private TextField teacherSearchField;
    @FXML
    private Pagination studentPagination;
    @FXML
    private Pagination teacherPagination;
    @FXML
    private VBox menuContainer;

    // Main content area for dynamic content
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

    @FXML
    public void initialize() {
        setupCharts();
        setupTables();
        loadMetrics();
        loadChartData();
        loadTableData();
        setupDatePickers();
        setupSearchFields();
        setupPagination();
        updateUserInterface();
    }

    private void updateUserInterface() {
        String role = SessionManager.getInstance().getCurrentUserRole();
        welcomeLabel.setText("Welcome, " + role.toLowerCase() + "!");
        buildMenu(role);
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

            // Load the FXML content
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/" + viewName + ".fxml"));
            Parent viewContent = loader.load();

            // Clear main content area and add new content
            mainContentArea.getChildren().clear();
            mainContentArea.getChildren().add(viewContent);

            // Update window title
            Stage stage = (Stage) welcomeLabel.getScene().getWindow();
            stage.setTitle("College Management System - " + viewName.replace("-", " "));

        } catch (IOException e) {
            logger.error("Error loading view: {}", viewName, e);
            AlertUtil.showError("Navigation Error", "Could not load the requested view: " + e.getMessage());
        }
    }

    private void showDashboardContent() {
        // Clear main content area
        mainContentArea.getChildren().clear();

        // Recreate dashboard content structure
        createDashboardContentStructure();

        // Reload all dashboard data
        loadMetrics();
        enrollmentLineChart.getData().clear();
        performanceBarChart.getData().clear();
        loadChartData();
        loadTableData();

        // Reset filters
        resetFilters();

        // Update title
        Stage stage = (Stage) welcomeLabel.getScene().getWindow();
        stage.setTitle("College Management System - Dashboard");
    }

    private void createDashboardContentStructure() {
        // Metric Area
        HBox metricsContainer = new HBox(20);
        metricsContainer.getStyleClass().add("metrics-container");
        metricsContainer.setAlignment(javafx.geometry.Pos.CENTER);

        // Charts Container
        HBox chartsContainer = new HBox(20);
        chartsContainer.getStyleClass().add("charts-container");
        chartsContainer.setAlignment(javafx.geometry.Pos.CENTER);

        // Create charts with proper axes
        LineChart<String, Number> enrollmentLineChart = new LineChart<>(
                new CategoryAxis(), new NumberAxis()
        );
        enrollmentLineChart.setTitle("Student Enrollment Trend");
        enrollmentLineChart.setLegendVisible(false);
        enrollmentLineChart.setPrefSize(500, 300);
        enrollmentLineChart.getXAxis().setLabel("Month");
        enrollmentLineChart.getYAxis().setLabel("Number of Students");

        BarChart<String, Number> performanceBarChart = new BarChart<>(
                new CategoryAxis(), new NumberAxis()
        );
        performanceBarChart.setTitle("Average Performance by Subject");
        performanceBarChart.setLegendVisible(false);
        performanceBarChart.setPrefSize(500, 300);
        performanceBarChart.getXAxis().setLabel("Subject");
        performanceBarChart.getYAxis().setLabel("Average Score (%)");

        chartsContainer.getChildren().addAll(enrollmentLineChart, performanceBarChart);

        // Students Table Section
        VBox studentsSection = createStudentsTableSection();
        VBox teachersSection = createTeachersTableSection();

        // Add all content to main container
        mainContentArea.getChildren().addAll(
                metricsContainer,
                chartsContainer,
                studentsSection,
                teachersSection
        );

        // Set padding and spacing
        mainContentArea.setPadding(new javafx.geometry.Insets(20));
        mainContentArea.setSpacing(20);

        // Store references for later use
        this.metricsContainer = metricsContainer;
        this.enrollmentLineChart = enrollmentLineChart;
        this.performanceBarChart = performanceBarChart;
        // Table references are set in createStudentsTableSection() and createTeachersTableSection()
    }

    private VBox createStudentsTableSection() {
        VBox section = new VBox(10);

        HBox header = new HBox(10);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        Label title = new Label("Recent Students");
        title.getStyleClass().add("table-title");
        TextField searchField = new TextField();
        searchField.setPromptText("Search students...");
        searchField.getStyleClass().add("search-field");
        header.getChildren().addAll(title, new Region(), searchField);
        HBox.setHgrow(header.getChildren().get(1), javafx.scene.layout.Priority.ALWAYS);

        TableView<Student> table = new TableView<>();
        table.setPrefHeight(250);

        // Setup columns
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

        Pagination pagination = new Pagination();
        pagination.setMaxPageIndicatorCount(5);

        section.getChildren().addAll(header, table, pagination);

        // Store references for later use
        recentStudentsTable = table;
        studentSearchField = searchField;
        studentPagination = pagination;

        return section;
    }

    private VBox createTeachersTableSection() {
        VBox section = new VBox(10);

        HBox header = new HBox(10);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        Label title = new Label("Recent Teachers");
        title.getStyleClass().add("table-title");
        TextField searchField = new TextField();
        searchField.setPromptText("Search teachers...");
        searchField.getStyleClass().add("search-field");
        header.getChildren().addAll(title, new Region(), searchField);
        HBox.setHgrow(header.getChildren().get(1), javafx.scene.layout.Priority.ALWAYS);

        TableView<Instructor> table = new TableView<>();
        table.setPrefHeight(250);

        // Setup columns
        TableColumn<Instructor, String> idCol = new TableColumn<>("Teacher ID");
        idCol.setPrefWidth(120);
        idCol.setCellValueFactory(cellData -> cellData.getValue().teacherIdProperty());

        TableColumn<Instructor, String> nameCol = new TableColumn<>("Teacher Name");
        nameCol.setPrefWidth(180);
        nameCol.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(cellData.getValue().getFirstName() + " " + cellData.getValue().getLastName()));

        TableColumn<Instructor, String> subjectCol = new TableColumn<>("Subject");
        subjectCol.setPrefWidth(180);
        subjectCol.setCellValueFactory(cellData -> cellData.getValue().subjectNameProperty());

        TableColumn<Instructor, String> dateCol = new TableColumn<>("Hire Date");
        dateCol.setPrefWidth(150);
        dateCol.setCellValueFactory(cellData -> {
            String createdAtStr = cellData.getValue().getCreatedAt();
            if (createdAtStr != null && !createdAtStr.trim().isEmpty()) {

                if (createdAtStr.length() >= 10) {
                    String datePart = createdAtStr.substring(0, 10);
                    try {
                        // Parse as LocalDate first (more forgiving)
                        LocalDate date = LocalDate.parse(datePart, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                        return new SimpleStringProperty(date.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
                    } catch (Exception e) {
                        // If parsing fails, return the original string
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

        // Store references for later use
        recentTeachersTable = table;
        teacherSearchField = searchField;
        teacherPagination = pagination;

        return section;
    }

    private void setupCharts() {
        // Charts are now created programmatically in createDashboardContentStructure()
        // This method can be empty or removed
    }

    private void setupTables() {
        // Tables are now created programmatically in createStudentsTableSection() and createTeachersTableSection()
        // This method can be empty or removed
    }

    private void loadMetrics() {
        try {
            // Clear existing metrics
            if (metricsContainer != null) {
                metricsContainer.getChildren().clear();

                int totalStudents = studentService.getTotalStudents();
                int totalTeachers = teacherService.getTotalTeachers();
                int totalSubjects = subjectService.getTotalSubjects();
                int activeSessions = sessionService.getActiveSessionsCount();

                createMetricCard("Total Students", String.valueOf(totalStudents), "students-icon");
                createMetricCard("Total Teachers", String.valueOf(totalTeachers), "teachers-icon");
                createMetricCard("Total Subjects", String.valueOf(totalSubjects), "subjects-icon");
                createMetricCard("Active Sessions", String.valueOf(activeSessions), "sessions-icon");
            }
        } catch (Exception e) {
            logger.error("Error loading metrics", e);
            AlertUtil.showError("Data Error", "Could not load dashboard metrics");
        }
    }

    private void createMetricCard(String title, String value, String iconStyle) {
        VBox card = new VBox(10);
        card.getStyleClass().add("metric-card");
        card.getStyleClass().add(iconStyle);
        card.setPrefSize(200, 120);

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("metric-title");

        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("metric-value");

        card.getChildren().addAll(titleLabel, valueLabel);
        metricsContainer.getChildren().add(card);
    }

    private void loadChartData() {
        try {
            if (enrollmentLineChart != null && performanceBarChart != null) {
                // Load enrollment data for line chart
                XYChart.Series<String, Number> enrollmentSeries = new XYChart.Series<>();
                enrollmentSeries.setName("Enrollments");

                List<Object[]> enrollmentData = studentService.getEnrollmentTrend();
                for (Object[] data : enrollmentData) {
                    String month = (String) data[0];
                    Number count = (Number) data[1];
                    String formattedMonth = DateUtil.formatYearMonth(month);
                    enrollmentSeries.getData().add(new XYChart.Data<>(formattedMonth, count));
                }
                enrollmentLineChart.getData().add(enrollmentSeries);

                // Load performance data for bar chart
                XYChart.Series<String, Number> performanceSeries = new XYChart.Series<>();
                performanceSeries.setName("Performance");

                List<Object[]> performanceData = resultService.getAveragePerformanceBySubject();
                for (Object[] data : performanceData) {
                    String subject = (String) data[0];
                    Number average = (Number) data[1];
                    String displaySubject = subject.length() > 15 ? subject.substring(0, 12) + "..." : subject;
                    performanceSeries.getData().add(new XYChart.Data<>(displaySubject, average));
                }
                performanceBarChart.getData().add(performanceSeries);
            }
        } catch (Exception e) {
            logger.error("Error loading chart data", e);
            AlertUtil.showError("Data Error", "Could not load chart data");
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
            String createdAt = teacher.getCreatedAt();
            if (createdAt != null && !createdAt.isEmpty()) {
                try {
                    // Parse the string date to LocalDateTime
                    LocalDateTime createdDateTime = LocalDateTime.parse(createdAt, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.S"));
                    LocalDate createdDate = createdDateTime.toLocalDate();

                    if (startDate != null && createdDate.isBefore(startDate)) {
                        matchesDate = false;
                    }
                    if (endDate != null && createdDate.isAfter(endDate)) {
                        matchesDate = false;
                    }
                } catch (Exception e) {
                    // If date parsing fails, include the record (fail-safe approach)
                    matchesDate = true;
                }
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

            Stage stage = (Stage) welcomeLabel.getScene().getWindow();
            stage.setScene(loginScene);
            stage.setTitle("College Management System - Login");
        } catch (IOException e) {
            logger.error("Error loading login screen", e);
            System.exit(1);
        }
    }
}