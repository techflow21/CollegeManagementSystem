// src/main/java/com/college/collegemanagementsystem/controller/DashboardController.java
package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Instructor;
import com.college.collegemanagementsystem.model.Student;
import com.college.collegemanagementsystem.security.SessionManager;
import com.college.collegemanagementsystem.service.*;
import com.college.collegemanagementsystem.util.AlertUtil;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import com.college.collegemanagementsystem.service.*;
import javafx.collections.transformation.FilteredList;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.time.LocalDate;

public class DashboardController {
    private static final Logger logger = LogManager.getLogger(DashboardController.class);

    @FXML
    private HBox metricsContainer;
    @FXML
    private VBox mainContentArea;
    @FXML
    private VBox menuContainer;
    @FXML
    private Rectangle fallbackLogo;
    @FXML
    private ImageView logoImageView;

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
    private TableColumn<Student, String> firstNameCol;
    @FXML
    private TableColumn<Student, String> lastNameCol;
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

    // Search and pagination
    @FXML
    private TextField studentSearchField;
    @FXML
    private TextField teacherSearchField;
    @FXML
    private Pagination studentPagination;
    @FXML
    private Pagination teacherPagination;
    @FXML
    private DatePicker startDatePicker;
    @FXML
    private DatePicker endDatePicker;

    private StudentService studentService = new StudentService();
    private InstructorService instructorService = new InstructorService();
    private SubjectService subjectService = new SubjectService();
    private ClassService classService = new ClassService();
    private SessionService sessionService = new SessionService();
    private TermService termService = new TermService();
    private ResultService resultService = new ResultService();

    private ObservableList<Student> studentData = FXCollections.observableArrayList();
    private ObservableList<Instructor> teacherData = FXCollections.observableArrayList();
    private FilteredList<Student> filteredStudentList;
    private FilteredList<Instructor> filteredTeacherList;
    private static final int PAGE_SIZE = 10;
    private boolean dashboardContentLoaded = false;

    @FXML
    public void initialize() {
        loadLogoSafely();
        setupWindowSizeWhenReady();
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
                    logoImageView.setVisible(false);
                    fallbackLogo.setVisible(true);
                }
            } else {
                logoImageView.setVisible(false);
                fallbackLogo.setVisible(true);
            }
        } catch (Exception e) {
            logger.warn("Could not load logo", e);
            logoImageView.setVisible(false);
            fallbackLogo.setVisible(true);
        }
    }

    /*private void setupWindowSizeWhenReady() {
        javafx.application.Platform.runLater(() -> {
            try {
                Stage stage = (Stage) menuContainer.getScene().getWindow();
                Screen screen = Screen.getPrimary();
                javafx.geometry.Rectangle2D bounds = screen.getVisualBounds();

                double windowWidth = bounds.getWidth() * 0.85;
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
    }*/

    private void setupWindowSizeWhenReady() {
        // Use Platform.runLater with proper null checking
        javafx.application.Platform.runLater(() -> {
            try {
                if (menuContainer != null && menuContainer.getScene() != null) {
                    Stage stage = (Stage) menuContainer.getScene().getWindow();
                    if (stage != null) {
                        Screen screen = Screen.getPrimary();
                        javafx.geometry.Rectangle2D bounds = screen.getVisualBounds();

                        double windowWidth = bounds.getWidth() * 0.85;
                        double windowHeight = bounds.getHeight() * 0.90;

                        stage.setMinWidth(1100);
                        stage.setMinHeight(750);
                        stage.setWidth(windowWidth);
                        stage.setHeight(windowHeight);

                        stage.setX(bounds.getMinX() + (bounds.getWidth() - windowWidth) / 2);
                        stage.setY(bounds.getMinY() + (bounds.getHeight() - windowHeight) / 2);

                        logger.debug("Window size set successfully: {}x{}", windowWidth, windowHeight);
                    } else {
                        logger.warn("Stage is null, using fallback window size");
                        setFallbackWindowSize();
                    }
                } else {
                    logger.warn("Menu container or scene is null, using fallback window size");
                    setFallbackWindowSize();
                }
            } catch (Exception e) {
                logger.warn("Could not set window size, using fallback: {}", e.getMessage());
                setFallbackWindowSize();
            }
        });
    }

    private void setFallbackWindowSize() {
        try {
            if (menuContainer != null && menuContainer.getScene() != null) {
                Stage stage = (Stage) menuContainer.getScene().getWindow();
                if (stage != null) {
                    stage.setMinWidth(1100);
                    stage.setMinHeight(750);
                    stage.setWidth(1200);
                    stage.setHeight(850);
                    logger.debug("Fallback window size set: 1200x850");
                }
            }
        } catch (Exception e) {
            logger.warn("Could not set fallback window size: {}", e.getMessage());
        }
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

            updateWindowTitle("College Management System - " + viewName.replace("-", " "));

        } catch (IOException e) {
            logger.error("Error loading view: {}", viewName, e);
            AlertUtil.showError("Navigation Error", "Could not load the requested view: " + e.getMessage());
        }
    }

    /*private void showDashboardContent() {
        if (!dashboardContentLoaded) {
            createDashboardContentStructure();
            dashboardContentLoaded = true;
        }

        mainContentArea.getChildren().clear();
        mainContentArea.getChildren().addAll(
                createMetricsSection(),
                createChartsSection(),
                createStudentsTableSection(),
                createTeachersTableSection()
        );

        loadMetrics();
        clearCharts();
        loadChartData();
        loadTableData();
        setupDatePickers();
        setupSearchFields();
        setupPagination();
        resetFilters();
        updateWindowTitle("College Management System - Dashboard");
    }*/

    private void showDashboardContent() {
        try {
            if (!dashboardContentLoaded) {
                createDashboardContentStructure();
                dashboardContentLoaded = true;
            }

            mainContentArea.getChildren().clear();

            // Add dashboard sections
            VBox metricsSection = createMetricsSection();
            VBox chartsSection = createChartsSection();
            VBox studentsTableSection = createStudentsTableSection();
            VBox instructorsTableSection = createTeachersTableSection();

            mainContentArea.getChildren().addAll(
                    metricsSection,
                    chartsSection,
                    studentsTableSection,
                    instructorsTableSection
            );
            // Load data after UI is set up
            loadMetrics();
            loadChartData();
            loadTableData();
            setupSearchFields();
            setupPagination();
            resetFilters();

            updateWindowTitle("College Management System - Dashboard");
            logger.debug("Dashboard content loaded successfully");

        } catch (Exception e) {
            logger.error("Error showing dashboard content", e);
            AlertUtil.showError("Navigation Error", "Could not load dashboard content: " + e.getMessage());
        }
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
        metricsContainer.setAlignment(Pos.CENTER);
        this.metricsContainer = metricsContainer;

        section.getChildren().addAll(sectionTitle, metricsContainer);
        return section;
    }

    private VBox createChartsSection() {
        VBox section = new VBox(25);
        section.getStyleClass().add("dashboard-section");

        Label sectionTitle = new Label("Analytics");
        sectionTitle.getStyleClass().add("section-title");

        HBox chartsContainer = new HBox(25);
        chartsContainer.getStyleClass().add("charts-container");
        chartsContainer.setAlignment(Pos.CENTER);

        // Create enrollment chart with proper axes
        VBox enrollmentCard = new VBox(15);
        enrollmentCard.getStyleClass().add("chart-card");
        enrollmentCard.setPrefWidth(600);
        enrollmentCard.setMinWidth(500);

        Label enrollmentTitle = new Label("Student Enrollment Trend");
        enrollmentTitle.getStyleClass().add("chart-title");

        CategoryAxis enrollmentXAxis = new CategoryAxis();
        NumberAxis enrollmentYAxis = new NumberAxis();
        enrollmentXAxis.setLabel("Month");
        enrollmentYAxis.setLabel("Number of Students");
        enrollmentYAxis.setForceZeroInRange(false);

        LineChart<String, Number> enrollmentLineChart = new LineChart<>(enrollmentXAxis, enrollmentYAxis);
        enrollmentLineChart.setTitle("Student Enrollment Trend");
        enrollmentLineChart.setLegendVisible(false);
        enrollmentLineChart.setPrefHeight(350);
        enrollmentLineChart.setMinHeight(300);
        enrollmentLineChart.setCreateSymbols(true);
        enrollmentLineChart.setAnimated(false);

        enrollmentCard.getChildren().addAll(enrollmentTitle, enrollmentLineChart);
        this.enrollmentLineChart = enrollmentLineChart;

        // Create performance chart with proper axes
        VBox performanceCard = new VBox(15);
        performanceCard.getStyleClass().add("chart-card");
        performanceCard.setPrefWidth(600);
        performanceCard.setMinWidth(500);

        Label performanceTitle = new Label("Average Performance by Subject");
        performanceTitle.getStyleClass().add("chart-title");

        CategoryAxis performanceXAxis = new CategoryAxis();
        NumberAxis performanceYAxis = new NumberAxis();
        performanceXAxis.setLabel("Subject");
        performanceYAxis.setLabel("Average Score (%)");
        performanceYAxis.setForceZeroInRange(false);

        BarChart<String, Number> performanceBarChart = new BarChart<>(performanceXAxis, performanceYAxis);
        performanceBarChart.setTitle("Average Performance by Subject");
        performanceBarChart.setLegendVisible(false);
        performanceBarChart.setPrefHeight(350);
        performanceBarChart.setMinHeight(300);
        performanceBarChart.setBarGap(8);
        performanceBarChart.setCategoryGap(20);
        performanceBarChart.setAnimated(false);

        performanceCard.getChildren().addAll(performanceTitle, performanceBarChart);
        this.performanceBarChart = performanceBarChart;

        chartsContainer.getChildren().addAll(enrollmentCard, performanceCard);
        section.getChildren().addAll(sectionTitle, chartsContainer);

        return section;
    }

    private VBox createStudentsTableSection() {
        VBox section = new VBox(15);
        section.getStyleClass().add("dashboard-section");

        Label sectionTitle = new Label("Recent Students");
        sectionTitle.getStyleClass().add("table-title");

        HBox header = new HBox(15);
        header.setAlignment(Pos.CENTER_LEFT);
        TextField searchField = new TextField();
        searchField.setPromptText("Search students...");
        searchField.getStyleClass().add("search-field");
        header.getChildren().addAll(new Region(), searchField);
        HBox.setHgrow(header.getChildren().get(0), javafx.scene.layout.Priority.ALWAYS);

        TableView<Student> table = new TableView<>();
        table.setPrefHeight(260);
        table.setMinHeight(200);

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

        section.getChildren().addAll(sectionTitle, header, table, pagination);

        // Store references
        recentStudentsTable = table;
        studentSearchField = searchField;
        studentPagination = pagination;

        return section;
    }

    private VBox createTeachersTableSection() {
        VBox section = new VBox(15);
        section.getStyleClass().add("dashboard-section");

        Label sectionTitle = new Label("Recent Instructors");
        sectionTitle.getStyleClass().add("table-title");

        HBox header = new HBox(15);
        header.setAlignment(Pos.CENTER_LEFT);
        TextField searchField = new TextField();
        searchField.setPromptText("Search instructors...");
        searchField.getStyleClass().add("search-field");
        header.getChildren().addAll(new Region(), searchField);
        HBox.setHgrow(header.getChildren().get(0), javafx.scene.layout.Priority.ALWAYS);

        TableView<Instructor> table = new TableView<>();
        table.setPrefHeight(260);
        table.setMinHeight(200);

        // Setup columns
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

        Pagination pagination = new Pagination();
        pagination.setMaxPageIndicatorCount(5);

        section.getChildren().addAll(sectionTitle, header, table, pagination);

        // Store references
        recentTeachersTable = table;
        teacherSearchField = searchField;
        teacherPagination = pagination;

        return section;
    }

    // Chart fields
    private LineChart<String, Number> enrollmentLineChart;
    private BarChart<String, Number> performanceBarChart;

    /*private void loadMetrics() {
        try {
            if (metricsContainer != null) {
                metricsContainer.getChildren().clear();

                int totalStudents = 0;
                int totalTeachers = 0;
                int totalSubjects = 0;
                int activeSessions = 0;

                try {
                    totalStudents = studentService.getTotalStudents();
                } catch (Exception e) {
                    logger.warn("Could not load student count: {}", e.getMessage());
                    totalStudents = 0;
                }

                try {
                    totalTeachers = instructorService.getTotalInstructors();
                } catch (Exception e) {
                    logger.warn("Could not load instructor count: {}", e.getMessage());
                    totalTeachers = 0;
                }

                try {
                    totalSubjects = subjectService.getTotalSubjects();
                } catch (Exception e) {
                    logger.warn("Could not load subject count: {}", e.getMessage());
                    totalSubjects = 0;
                }

                try {
                    activeSessions = sessionService.getActiveSessionsCount();
                } catch (Exception e) {
                    logger.warn("Could not load session count: {}", e.getMessage());
                    activeSessions = 0;
                }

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
    }*/

    // Fix the loadMetrics method:
    private void loadMetrics() {
        try {
            if (metricsContainer != null) {
                metricsContainer.getChildren().clear();

                int totalStudents = 0;
                int totalInstructors = 0;
                int totalSubjects = 0;
                int activeSessions = 0;
                try {
                    totalStudents = studentService.getTotalStudents();
                } catch (Exception e) {
                    logger.warn("Could not load student count: {}", e.getMessage());
                    totalStudents = 0;
                }

                try {
                    totalInstructors = instructorService.getTotalInstructors();
                } catch (Exception e) {
                    logger.warn("Could not load instructor count: {}", e.getMessage());
                    totalInstructors = 0;
                }

                try {
                    totalSubjects = subjectService.getTotalSubjects();
                } catch (Exception e) {
                    logger.warn("Could not load subject count: {}", e.getMessage());
                    totalSubjects = 0;
                }

                try {
                    activeSessions = sessionService.getActiveSessionsCount();
                } catch (Exception e) {
                    logger.warn("Could not load session count: {}", e.getMessage());
                    activeSessions = 0;
                }

                createMetricCard("Total Students", String.valueOf(totalStudents), "students-icon");
                createMetricCard("Total Instructors", String.valueOf(totalInstructors), "teachers-icon");
                createMetricCard("Total Subjects", String.valueOf(totalSubjects), "subjects-icon");
                createMetricCard("Active Sessions", String.valueOf(activeSessions), "sessions-icon");
            } else {
                logger.warn("Metrics container is null");
            }
        } catch (Exception e) {
            logger.error("Error loading metrics", e);
            AlertUtil.showError("Data Error", "Could not load dashboard metrics");
        }
    }

    // Fix the createMetricCard method:
    private void createMetricCard(String title, String value, String iconStyle) {
        try {
            if (metricsContainer != null) {
                VBox card = new VBox(12);
                card.getStyleClass().addAll("metric-card", iconStyle);
                card.setPrefSize(220, 130);
                card.setAlignment(Pos.CENTER);

                Label titleLabel = new Label(title);
                titleLabel.getStyleClass().add("metric-title");

                Label valueLabel = new Label(value);
                valueLabel.getStyleClass().add("metric-value");

                card.getChildren().addAll(titleLabel, valueLabel);
                metricsContainer.getChildren().add(card);
            } else {
                logger.warn("Cannot create metric card: metricsContainer is null");
            }
        } catch (Exception e) {
            logger.error("Error creating metric card: {}", title, e);
        }
    }


    private void clearCharts() {
        try {
            if (enrollmentLineChart != null) {
                enrollmentLineChart.getData().clear();
            }
            if (performanceBarChart != null) {
                performanceBarChart.getData().clear();
            }
        } catch (Exception e) {
            logger.warn("Could not clear charts", e);
        }
    }

    /*private void loadChartData() {
        try {
            // Load enrollment data for line chart
            if (enrollmentLineChart != null) {
                XYChart.Series<String, Number> enrollmentSeries = new XYChart.Series<>();
                enrollmentSeries.setName("Enrollments");

                try {
                    List<Object[]> enrollmentData = studentService.getEnrollmentTrend();
                    for (Object[] data : enrollmentData) {
                        String month = (String) data[0];
                        Number count = (Number) data[1];
                        String formattedMonth = formatYearMonth(month);
                        enrollmentSeries.getData().add(new XYChart.Data<>(formattedMonth, count));
                    }
                    enrollmentLineChart.getData().add(enrollmentSeries);
                    addLineChartTooltips(enrollmentSeries);
                } catch (Exception e) {
                    logger.warn("Could not load enrollment trend data: {}", e.getMessage());
                }
            }

            // Load performance data for bar chart
            if (performanceBarChart != null) {
                XYChart.Series<String, Number> performanceSeries = new XYChart.Series<>();
                performanceSeries.setName("Performance");

                try {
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
                    performanceBarChart.getData().add(performanceSeries);
                    addBarChartTooltips(performanceSeries);
                } catch (Exception e) {
                    logger.warn("Could not load performance data: {}", e.getMessage());
                }
            }
        } catch (Exception e) {
            logger.error("Error loading chart data", e);
            AlertUtil.showError("Data Error", "Could not load chart data");
        }
    }*/

    // Fix the loadChartData method:
    private void loadChartData() {
        try {
            // Clear existing chart data first
            clearCharts();

            // Load enrollment data for line chart
            if (enrollmentLineChart != null) {
                XYChart.Series<String, Number> enrollmentSeries = new XYChart.Series<>();
                enrollmentSeries.setName("Enrollments");

                try {
                    List<Object[]> enrollmentData = studentService.getEnrollmentTrend();
                    for (Object[] data : enrollmentData) {
                        String month = (String) data[0];
                        Number count = (Number) data[1];
                        String formattedMonth = formatYearMonth(month);
                        enrollmentSeries.getData().add(new XYChart.Data<>(formattedMonth, count));
                    }
                    enrollmentLineChart.getData().add(enrollmentSeries);
                    addLineChartTooltips(enrollmentSeries);
                } catch (Exception e) {
                    logger.warn("Could not load enrollment trend data: {}", e.getMessage());
                }
            }

            // Load performance data for bar chart
            if (performanceBarChart != null) {
                XYChart.Series<String, Number> performanceSeries = new XYChart.Series<>();
                performanceSeries.setName("Performance");

                try {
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
                    performanceBarChart.getData().add(performanceSeries);
                    addBarChartTooltips(performanceSeries);
                } catch (Exception e) {
                    logger.warn("Could not load performance data: {}", e.getMessage());
                }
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

    private String formatYearMonth(String yearMonth) {
        if (yearMonth == null || yearMonth.isEmpty()) return "Unknown";

        try {
            // Assuming format is "YYYY-MM"
            String[] parts = yearMonth.split("-");
            if (parts.length == 2) {
                int year = Integer.parseInt(parts[0]);
                int month = Integer.parseInt(parts[1]);

                String[] monthNames = {"Jan", "Feb", "Mar", "Apr", "May", "Jun",
                        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};

                if (month >= 1 && month <= 12) {
                    return monthNames[month - 1] + " " + year;
                }
            }
        } catch (Exception e) {
            // Return original if parsing fails
        }
        return yearMonth;
    }

    /*private void loadTableData() {
        try {
            // Load students
            studentData.clear();
            try {
                List<Student> students = studentService.getRecentStudents(50);
                studentData.addAll(students);
            } catch (Exception e) {
                logger.warn("Could not load recent students: {}", e.getMessage());
            }
            updateStudentPagination();

            // Load teachers
            teacherData.clear();
            try {
                List<Instructor> teachers = instructorService.getRecentInstructors(50);
                teacherData.addAll(teachers);
            } catch (Exception e) {
                logger.warn("Could not load recent teachers: {}", e.getMessage());
            }
            updateTeacherPagination();
        } catch (Exception e) {
            logger.error("Error loading table data", e);
            AlertUtil.showError("Data Error", "Could not load table data");
        }
    }*/


    // Fix the loadTableData method:
    private void loadTableData() {
        try {
            // Load students
            if (studentData != null) {
                studentData.clear();
                try {
                    List<Student> students = studentService.getRecentStudents(50);
                    studentData.addAll(students);
                } catch (Exception e) {
                    logger.warn("Could not load recent students: {}", e.getMessage());
                }
                updateStudentPagination();
            }
            // Load instructors
            if (teacherData != null) {
                teacherData.clear();
                try {
                    List<Instructor> instructors = instructorService.getRecentInstructors(50);
                    teacherData.addAll(instructors);
                } catch (Exception e) {
                    logger.warn("Could not load recent instructors: {}", e.getMessage());
                }
                updateTeacherPagination();
            }
        } catch (Exception e) {
            logger.error("Error loading table data", e);
            AlertUtil.showError("Data Error", "Could not load table data");
        }
    }

    // Fix the setupSearchFields method:
    /*private void setupSearchFields() {
        try {
            if (studentSearchField != null) {
                studentSearchField.textProperty().addListener((obs, oldVal, newVal) -> filterStudents());
            }
            if (teacherSearchField != null) {
                teacherSearchField.textProperty().addListener((obs, oldVal, newVal) -> filterTeachers());
            }
        } catch (Exception e) {
            logger.warn("Could not setup search fields", e);
        }
    }*/

// Fix the setupPagination method:
/*private void setupPagination() {
    try {
        if (studentPagination != null) {
            studentPagination.currentPageIndexProperty().addListener((obs, oldVal, newVal) -> updateStudentTable());
        }
        if (teacherPagination != null) {
            teacherPagination.currentPageIndexProperty().addListener((obs, oldVal, newVal) -> updateTeacherTable());
        }
    } catch (Exception e) {
        logger.warn("Could not setup pagination", e);
    }
}*/


    // In DashboardController.java, replace the filterStudents method:
    private void filterStudents() {
        try {
            // Safe null checking for all UI components
            if (studentSearchField == null || recentStudentsTable == null) {
                logger.warn("Student search components not initialized");
                return;
            }

            String searchText = studentSearchField.getText().toLowerCase().trim();
            LocalDate startDate = null;
            LocalDate endDate = null;

            // Safe date picker access
            if (startDatePicker != null) {
                startDate = startDatePicker.getValue();
            }
            if (endDatePicker != null) {
                endDate = endDatePicker.getValue();
            }

            ObservableList<Student> filtered = FXCollections.observableArrayList();

            for (Student student : studentData) {
                boolean matchesSearch = searchText.isEmpty() ||
                        (student.getStudentId() != null && student.getStudentId().toLowerCase().contains(searchText)) ||
                        (student.getFirstName() != null && student.getFirstName().toLowerCase().contains(searchText)) ||
                        (student.getLastName() != null && student.getLastName().toLowerCase().contains(searchText)) ||
                        (student.getClassName() != null && student.getClassName().toLowerCase().contains(searchText)) ||
                        (student.getEmail() != null && student.getEmail().toLowerCase().contains(searchText));

                boolean matchesDate = true;

                // Safe date comparison
                if (student.getCreatedAt() != null) {
                    LocalDate createdDate = student.getCreatedAt().toLocalDate();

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

            // Safe pagination update
            if (studentPagination != null) {
                studentPagination.setPageCount((int) Math.ceil((double) filtered.size() / PAGE_SIZE));
                studentPagination.setCurrentPageIndex(0);
            }

            // Safe table update
            if (recentStudentsTable != null) {
                recentStudentsTable.setItems(getPage(filtered, 0, PAGE_SIZE));
            }

        } catch (Exception e) {
            logger.error("Error filtering students", e);
            AlertUtil.showError("Filter Error", "Could not filter students: " + e.getMessage());
        }
    }

    // In DashboardController.java, replace the filterTeachers method:
    private void filterTeachers() {
        try {
            // Safe null checking for all UI components
            if (teacherSearchField == null || recentTeachersTable == null) {
                logger.warn("Teacher search components not initialized");
                return;
            }

            String searchText = teacherSearchField.getText().toLowerCase().trim();
            LocalDate startDate = null;
            LocalDate endDate = null;

            // Safe date picker access
            if (startDatePicker != null) {
                startDate = startDatePicker.getValue();
            }
            if (endDatePicker != null) {
                endDate = endDatePicker.getValue();
            }

            ObservableList<Instructor> filtered = FXCollections.observableArrayList();

            for (Instructor teacher : teacherData) {
                boolean matchesSearch = searchText.isEmpty() ||
                        (teacher.getTeacherId() != null && teacher.getTeacherId().toLowerCase().contains(searchText)) ||
                        (teacher.getFirstName() != null && teacher.getFirstName().toLowerCase().contains(searchText)) ||
                        (teacher.getLastName() != null && teacher.getLastName().toLowerCase().contains(searchText)) ||
                        (teacher.getSubjectName() != null && teacher.getSubjectName().toLowerCase().contains(searchText)) ||
                        (teacher.getEmail() != null && teacher.getEmail().toLowerCase().contains(searchText));

                boolean matchesDate = true;

                // Safe date comparison
                if (teacher.getCreatedAt() != null) {
                    LocalDate createdDate = teacher.getCreatedAt().toLocalDate();

                    if (startDate != null && createdDate.isBefore(startDate)) {
                        matchesDate = false;
                    }
                    if (endDate != null && createdDate.isAfter(endDate)) {
                        matchesDate = false;
                    }
                }

                if (matchesSearch && matchesDate) {
                    filtered.add(teacher);
                }
            }

            // Safe pagination update
            if (teacherPagination != null) {
                teacherPagination.setPageCount((int) Math.ceil((double) filtered.size() / PAGE_SIZE));
                teacherPagination.setCurrentPageIndex(0);
            }

            // Safe table update
            if (recentTeachersTable != null) {
                recentTeachersTable.setItems(getPage(filtered, 0, PAGE_SIZE));
            }

        } catch (Exception e) {
            logger.error("Error filtering teachers", e);
            AlertUtil.showError("Filter Error", "Could not filter teachers: " + e.getMessage());
        }
    }

    // In DashboardController.java, update setupDatePickers method:
    private void setupDatePickers() {
        try {
            // Safe null checking
            if (startDatePicker != null && endDatePicker != null) {
                // Set default date range to last 30 days
                endDatePicker.setValue(LocalDate.now());
                startDatePicker.setValue(LocalDate.now().minusDays(30));

                startDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> filterTables());
                endDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> filterTables());
            } else {
                logger.warn("Date pickers not initialized");
            }
        } catch (Exception e) {
            logger.error("Error setting up date pickers", e);
        }
    }

    // In DashboardController.java, update setupSearchFields method:
    private void setupSearchFields() {
        try {
            if (studentSearchField != null) {
                studentSearchField.textProperty().addListener((obs, oldVal, newVal) -> filterStudents());
            }
            if (teacherSearchField != null) {
                teacherSearchField.textProperty().addListener((obs, oldVal, newVal) -> filterTeachers());
            }
        } catch (Exception e) {
            logger.error("Error setting up search fields", e);
        }
    }

    // In DashboardController.java, update setupPagination method:
    private void setupPagination() {
        try {
            if (studentPagination != null) {
                studentPagination.currentPageIndexProperty().addListener((obs, oldVal, newVal) -> updateStudentTable());
            }
            if (teacherPagination != null) {
                teacherPagination.currentPageIndexProperty().addListener((obs, oldVal, newVal) -> updateTeacherTable());
            }
        } catch (Exception e) {
            logger.error("Error setting up pagination", e);
        }
    }

    // In DashboardController.java, replace filterTables method:
    private void filterTables() {
        try {
            filterStudents();
            filterTeachers();
        } catch (Exception e) {
            logger.error("Error filtering tables", e);
            AlertUtil.showError("Filter Error", "Could not filter tables: " + e.getMessage());
        }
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

    // In DashboardController.java, update updateStudentTable method:
    private void updateStudentTable() {
        try {
            if (studentPagination == null || recentStudentsTable == null) {
                logger.warn("Student table components not initialized");
                return;
            }

            int currentPage = studentPagination.getCurrentPageIndex();
            recentStudentsTable.setItems(getPage(studentData, currentPage, PAGE_SIZE));
        } catch (Exception e) {
            logger.error("Error updating student table", e);
        }
    }

    // In DashboardController.java, update updateTeacherTable method:
    private void updateTeacherTable() {
        try {
            if (teacherPagination == null || recentTeachersTable == null) {
                logger.warn("Teacher table components not initialized");
                return;
            }

            int currentPage = teacherPagination.getCurrentPageIndex();
            recentTeachersTable.setItems(getPage(teacherData, currentPage, PAGE_SIZE));
        } catch (Exception e) {
            logger.error("Error updating teacher table", e);
        }
    }

    // In DashboardController.java, replace resetFilters method:
    private void resetFilters() {
        try {
            if (studentSearchField != null) studentSearchField.clear();
            if (teacherSearchField != null) teacherSearchField.clear();

            // Safe date picker reset
            if (startDatePicker != null) startDatePicker.setValue(LocalDate.now().minusDays(30));
            if (endDatePicker != null) endDatePicker.setValue(LocalDate.now());
        } catch (Exception e) {
            logger.warn("Could not reset filters", e);
        }
    }

// Fix the resetFilters method:
/*private void resetFilters() {
    try {
        if (studentSearchField != null) studentSearchField.clear();
        if (teacherSearchField != null) teacherSearchField.clear();
        if (startDatePicker != null) startDatePicker.setValue(LocalDate.now().minusDays(30));
        if (endDatePicker != null) endDatePicker.setValue(LocalDate.now());
    } catch (Exception e) {
        logger.warn("Could not reset filters", e);
    }
}*/

    /*private void setupDatePickers() {
        // Set default date range to last 30 days
        endDatePicker.setValue(LocalDate.now());
        startDatePicker.setValue(LocalDate.now().minusDays(30));

        startDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> filterTables());
        endDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> filterTables());
    }*/

    /*private void setupSearchFields() {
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
    }*/

   /* private void filterTables() {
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
            LocalDateTime createdAt = teacher.getCreatedAt();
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
                filtered.add(teacher);
            }
        }

        teacherPagination.setPageCount((int) Math.ceil((double) filtered.size() / PAGE_SIZE));
        teacherPagination.setCurrentPageIndex(0);
        recentTeachersTable.setItems(getPage(filtered, 0, PAGE_SIZE));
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
    }*/

    private <T> ObservableList<T> getPage(ObservableList<T> data, int page, int size) {
        int fromIndex = page * size;
        int toIndex = Math.min(fromIndex + size, data.size());
        if (fromIndex >= data.size()) {
            return FXCollections.observableArrayList();
        }
        return FXCollections.observableArrayList(data.subList(fromIndex, toIndex));
    }

    /*private void resetFilters() {
        if (studentSearchField != null) studentSearchField.clear();
        if (teacherSearchField != null) teacherSearchField.clear();
        if (startDatePicker != null) startDatePicker.setValue(LocalDate.now().minusDays(30));
        if (endDatePicker != null) endDatePicker.setValue(LocalDate.now());
    }*/

    private void updateWindowTitle(String title) {
        try {
            Stage stage = (Stage) menuContainer.getScene().getWindow();
            stage.setTitle(title);
        } catch (Exception e) {
            logger.warn("Could not update window title", e);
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