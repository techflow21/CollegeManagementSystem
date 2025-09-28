package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.model.Instructor;
import com.college.collegemanagementsystem.model.Student;
import com.college.collegemanagementsystem.security.SessionManager;
import com.college.collegemanagementsystem.service.*;
import com.college.collegemanagementsystem.util.AlertUtil;
import com.college.collegemanagementsystem.util.DateUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.time.LocalDateTime;

public class DashboardController {
    private static final Logger logger = LogManager.getLogger(DashboardController.class);

    @FXML
    private Label welcomeLabel;

    //private GridPane metricsGrid;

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

    private StudentService studentService = new StudentService();
    private InstructorService instructorService = new InstructorService();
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
        //setupResponsiveBehavior();
    }

    private void updateUserInterface() {
        String role = SessionManager.getInstance().getCurrentUserRole();
        welcomeLabel.setText("Welcome, " + role.toLowerCase() + "!");
        buildMenu(role);
    }

    private void buildMenu(String role) {
        menuContainer.getChildren().clear();

        // Common menu items for all roles
        addMenuItem("Dashboard", "/fxml/dashboard.fxml");
        addMenuItem("Students", "/fxml/student.fxml");
        addMenuItem("Instructors", "/fxml/instructor.fxml");
        addMenuItem("Subjects", "/fxml/subject.fxml");
        addMenuItem("Classes", "/fxml/class.fxml");
        addMenuItem("Sessions", "/fxml/session.fxml");
        addMenuItem("Terms", "/fxml/term.fxml");
        addMenuItem("Results", "/fxml/result.fxml");
        addMenuItem("Report Cards", "/fxml/report-card.fxml");

        // Admin-only menu items
        if ("ADMIN".equals(role)) {
            addMenuItem("User Management", "/fxml/user.fxml");
        }
    }

    private void addMenuItem(String text, String fxmlPath) {
        Button button = new Button(text);
        button.getStyleClass().add("menu-button");
        button.setOnAction(e -> loadView(fxmlPath));
        menuContainer.getChildren().add(button);
    }

    private void loadView(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent root = loader.load();

            Stage stage = (Stage) welcomeLabel.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("College Management System - " +
                    fxmlPath.replace("/fxml/", "").replace(".fxml", "").replace("-", " "));
        } catch (IOException e) {
            logger.error("Error loading view: {}", fxmlPath, e);
            AlertUtil.showError("Navigation Error", "Could not load the requested view");
        }
    }

    private void setupCharts() {
        // Setup line chart
        enrollmentLineChart.setTitle("Student Enrollment Trend");
        enrollmentLineChart.setLegendVisible(false);
        //enrollmentLineChart.getXAxis().setLabel("Month");
        //enrollmentLineChart.getYAxis().setLabel("Number of Students");

        // Setup bar chart
        performanceBarChart.setTitle("Average Performance by Subject");
        performanceBarChart.setLegendVisible(false);
        //performanceBarChart.getXAxis().setLabel("Subject");
        //performanceBarChart.getYAxis().setLabel("Average Score (%)");
    }

    private void setupTables() {
        // Setup students table
        studentIdCol.setCellValueFactory(cellData -> cellData.getValue().studentIdProperty());
        studentNameCol.setCellValueFactory(cellData -> {
            return new javafx.beans.property.SimpleStringProperty(
                    cellData.getValue().getFirstName() + " " + cellData.getValue().getLastName()
            );
        });
        classNameCol.setCellValueFactory(cellData -> cellData.getValue().classNameProperty());

        enrollmentDateCol.setCellValueFactory(cellData -> {
            LocalDateTime createdAt = cellData.getValue().getCreatedAt();
            if (createdAt != null) {
                return new javafx.beans.property.SimpleStringProperty(
                        createdAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                );
            }
            return new javafx.beans.property.SimpleStringProperty("");
        });

        // Setup teachers table
        teacherIdCol.setCellValueFactory(cellData -> cellData.getValue().teacherIdProperty());
        teacherNameCol.setCellValueFactory(cellData -> {
            return new javafx.beans.property.SimpleStringProperty(
                    cellData.getValue().getFirstName() + " " + cellData.getValue().getLastName()
            );
        });
        subjectCol.setCellValueFactory(cellData -> cellData.getValue().subjectNameProperty());
        hireDateCol.setCellValueFactory(cellData -> {
            // Corrected: same approach as enrollmentDateCol
            String createdAt = cellData.getValue().getCreatedAt();
            if (createdAt != null && !createdAt.isEmpty()) {
                try {
                    LocalDateTime dateTime = LocalDateTime.parse(createdAt, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.S"));
                    return new javafx.beans.property.SimpleStringProperty(dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
                } catch (Exception e) {
                    return new javafx.beans.property.SimpleStringProperty(createdAt);
                }
            }
            return new javafx.beans.property.SimpleStringProperty("");
        });

        // Make tables sortable
        recentStudentsTable.setPlaceholder(new Label("No students found"));
        recentTeachersTable.setPlaceholder(new Label("No instructors found"));
    }

    /*
    private void loadMetrics() {
        try {
            int totalStudents = studentService.getTotalStudents();
            int totalTeachers = instructorService.getTotalTeachers();
            int totalSubjects = subjectService.getTotalSubjects();
            int activeSessions = sessionService.getActiveSessionsCount();

            createMetricCard("Total Students", String.valueOf(totalStudents), "students-icon");
            createMetricCard("Total Instructors", String.valueOf(totalTeachers), "teachers-icon");
            createMetricCard("Total Subjects", String.valueOf(totalSubjects), "subjects-icon");
            createMetricCard("Active Sessions", String.valueOf(activeSessions), "sessions-icon");
        } catch (Exception e) {
            logger.error("Error loading metrics", e);
            AlertUtil.showError("Data Error", "Could not load dashboard metrics");
        }
    }

    private void createMetricCard(String title, String value, String iconStyle) {
        VBox card = new VBox(10);
        card.getStyleClass().add("metric-card");
        card.getStyleClass().add(iconStyle);

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("metric-title");

        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("metric-value");

        card.getChildren().addAll(titleLabel, valueLabel);
        metricsGrid.getChildren().add(card);
    }
    */

    private void loadMetrics() {
        try {
            // Clear existing metrics
            metricsContainer.getChildren().clear();

            int totalStudents = studentService.getTotalStudents();
            int totalTeachers = instructorService.getTotalTeachers();
            int totalSubjects = subjectService.getTotalSubjects();
            int activeSessions = sessionService.getActiveSessionsCount();

            createMetricCard("Total Students", String.valueOf(totalStudents), "students-icon");
            createMetricCard("Total Teachers", String.valueOf(totalTeachers), "teachers-icon");
            createMetricCard("Total Subjects", String.valueOf(totalSubjects), "subjects-icon");
            createMetricCard("Active Sessions", String.valueOf(activeSessions), "sessions-icon");
        } catch (Exception e) {
            logger.error("Error loading metrics", e);
            AlertUtil.showError("Data Error", "Could not load dashboard metrics");
        }
    }

    private void createMetricCard(String title, String value, String iconStyle) {
        VBox card = new VBox(10);
        card.getStyleClass().add("metric-card");
        card.getStyleClass().add(iconStyle);
        card.setPrefSize(200, 120); // Set preferred size

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("metric-title");

        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("metric-value");

        card.getChildren().addAll(titleLabel, valueLabel);
        metricsContainer.getChildren().add(card);
    }

    private void loadChartData() {
        try {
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
                // Limit subject name length for display
                String displaySubject = subject.length() > 15 ? subject.substring(0, 12) + "..." : subject;
                performanceSeries.getData().add(new XYChart.Data<>(displaySubject, average));
            }
            performanceBarChart.getData().add(performanceSeries);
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
            List<Instructor> instructors = instructorService.getRecentTeachers(50); // Changed from instructorService
            teacherData.addAll(instructors);
            updateTeacherPagination();
        } catch (Exception e) {
            logger.error("Error loading table data", e);
            AlertUtil.showError("Data Error", "Could not load table data");
        }
    }

    // Add this to your DashboardController.java
//    private void setupResponsiveBehavior() {
//        // Get the scene width
//        Scene scene = welcomeLabel.getScene();
//
//        scene.widthProperty().addListener((obs, oldVal, newVal) -> {
//            double width = newVal.doubleValue();
//
//            // Clear existing responsive classes
//            scene.getRoot().getStyleClass().remove("small-screen");
//            scene.getRoot().getStyleClass().remove("medium-screen");
//
//            // Apply responsive classes based on width
//            if (width < 768) {
//                scene.getRoot().getStyleClass().add("small-screen");
//            } else if (width < 1024) {
//                scene.getRoot().getStyleClass().add("medium-screen");
//            }
//        });
//
//        // Trigger initial resize
//        scene.getRoot().applyCss();
//    }

    private void setupDatePickers() {
        // Set default date range to last 30 days
        endDatePicker.setValue(LocalDate.now());
        startDatePicker.setValue(LocalDate.now().minusDays(30));

        startDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> filterTables());
        endDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> filterTables());
    }

    private void setupSearchFields() {
        studentSearchField.textProperty().addListener((obs, oldVal, newVal) -> filterStudents());
        teacherSearchField.textProperty().addListener((obs, oldVal, newVal) -> filterTeachers());
    }

    private void setupPagination() {
        studentPagination.currentPageIndexProperty().addListener((obs, oldVal, newVal) -> updateStudentTable());
        teacherPagination.currentPageIndexProperty().addListener((obs, oldVal, newVal) -> updateTeacherTable());
    }

    private void filterTables() {
        filterStudents();
        filterTeachers();
    }

    private void filterStudents() {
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
            if (startDate != null || endDate != null) {
                String createdAtStr = teacher.getCreatedAt();
                if (createdAtStr != null && !createdAtStr.isEmpty()) {
                    try {
                        LocalDateTime createdAt = LocalDateTime.parse(createdAtStr, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.S"));
                        LocalDate createdDate = createdAt.toLocalDate();

                        if (startDate != null && createdDate.isBefore(startDate)) {
                            matchesDate = false;
                        }
                        if (endDate != null && createdDate.isAfter(endDate)) {
                            matchesDate = false;
                        }
                    } catch (Exception e) {
                        // If date parsing fails, include the record
                        matchesDate = true;
                    }
                }
            }

            if (matchesSearch && matchesDate) {
                filtered.add(teacher); // Changed from teacher
            }
        }

        teacherPagination.setPageCount((int) Math.ceil((double) filtered.size() / PAGE_SIZE));
        teacherPagination.setCurrentPageIndex(0);
        recentTeachersTable.setItems(getPage(filtered, 0, PAGE_SIZE));
    }

    private void updateStudentPagination() {
        studentPagination.setPageCount((int) Math.ceil((double) studentData.size() / PAGE_SIZE));
        studentPagination.setCurrentPageIndex(0);
        updateStudentTable();
    }

    private void updateTeacherPagination() {
        teacherPagination.setPageCount((int) Math.ceil((double) teacherData.size() / PAGE_SIZE)); // Changed from instructorData
        teacherPagination.setCurrentPageIndex(0);
        updateTeacherTable();
    }

    private void updateStudentTable() {
        int currentPage = studentPagination.getCurrentPageIndex();
        recentStudentsTable.setItems(getPage(studentData, currentPage, PAGE_SIZE));
    }

    private void updateTeacherTable() {
        int currentPage = teacherPagination.getCurrentPageIndex();
        recentTeachersTable.setItems(getPage(teacherData, currentPage, PAGE_SIZE)); // Changed from instructorData
    }

    // Corrected getPage method to handle specific types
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
        loadMetrics();
        enrollmentLineChart.getData().clear();
        performanceBarChart.getData().clear();
        loadChartData();
        loadTableData();
    }

    @FXML
    protected void handleLogout() {
        SessionManager.getInstance().logout();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
            Parent root = loader.load();

            Stage stage = (Stage) welcomeLabel.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("College Management System - Login");
        } catch (IOException e) {
            logger.error("Error loading login screen", e);
            System.exit(1);
        }
    }
}