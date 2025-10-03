module CollegeManagementSystem {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    requires org.xerial.sqlitejdbc;
    // Requires JDBC/SQLite and Logging
    requires java.sql;
    requires org.apache.logging.log4j;
    requires bcrypt;
    requires java.desktop;
    requires javafx.swing;

    // Opens packages for FXML reflection and exports for external use
    opens com.college.collegemanagementsystem to javafx.fxml;
    opens com.college.collegemanagementsystem.model to javafx.base;
    exports com.college.collegemanagementsystem;
    exports com.college.collegemanagementsystem.controller;
    opens com.college.collegemanagementsystem.controller to javafx.fxml;

}