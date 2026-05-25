// src/main/java/com/college/database/DatabaseInitializer.java
package com.college.collegemanagementsystem.database;

import com.college.collegemanagementsystem.security.PasswordUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseInitializer {
    private static final Logger logger = LogManager.getLogger(DatabaseInitializer.class);

    public static void initializeDatabase(Connection conn) throws SQLException {
        createTables(conn);
        addMissingColumns(conn);
        insertDefaultData(conn);
    }

    private static void createTables(Connection conn) throws SQLException {
        // Users table
        String createUserTable = """
            CREATE TABLE IF NOT EXISTS users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT UNIQUE NOT NULL,
                password TEXT NOT NULL,
                role TEXT NOT NULL CHECK(role IN ('ADMIN', 'USER')),
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """;

        // Students table - with image_path
        String createStudentTable = """
            CREATE TABLE IF NOT EXISTS students (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id TEXT UNIQUE NOT NULL,
                first_name TEXT NOT NULL,
                last_name TEXT NOT NULL,
                date_of_birth DATE,
                gender TEXT CHECK(gender IN ('MALE', 'FEMALE', 'OTHER')),
                address TEXT,
                phone TEXT,
                email TEXT,
                class_id INTEGER,
                image_path TEXT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (class_id) REFERENCES classes(id) ON DELETE SET NULL
            )
            """;

        // Instructors table - with image_path
        String createInstructorTable = """
            CREATE TABLE IF NOT EXISTS instructors (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                teacher_id TEXT UNIQUE NOT NULL,
                first_name TEXT NOT NULL,
                last_name TEXT NOT NULL,
                date_of_birth DATE,
                gender TEXT CHECK(gender IN ('MALE', 'FEMALE', 'OTHER')),
                address TEXT,
                phone TEXT,
                email TEXT,
                subject_id INTEGER,
                image_path TEXT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE SET NULL
            )
            """;

        // Subjects table
        String createSubjectTable = """
            CREATE TABLE IF NOT EXISTS subjects (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                subject_code TEXT UNIQUE NOT NULL,
                subject_name TEXT NOT NULL,
                description TEXT,
                credit_hours INTEGER DEFAULT 3 CHECK(credit_hours > 0),
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """;

        // Classes table
        String createClassTable = """
            CREATE TABLE IF NOT EXISTS classes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                class_name TEXT UNIQUE NOT NULL,
                class_code TEXT UNIQUE NOT NULL,
                teacher_id INTEGER,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (teacher_id) REFERENCES instructors(id) ON DELETE SET NULL
            )
            """;

        // Sessions table
        String createSessionTable = """
            CREATE TABLE IF NOT EXISTS sessions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                session_name TEXT UNIQUE NOT NULL,
                start_date DATE NOT NULL,
                end_date DATE NOT NULL,
                is_active BOOLEAN DEFAULT 0,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                CHECK (end_date >= start_date)
            )
            """;

        // Terms table
        String createTermTable = """
            CREATE TABLE IF NOT EXISTS terms (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                term_name TEXT NOT NULL,
                session_id INTEGER NOT NULL,
                start_date DATE NOT NULL,
                end_date DATE NOT NULL,
                is_active BOOLEAN DEFAULT 0,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (session_id) REFERENCES sessions(id) ON DELETE CASCADE,
                CHECK (end_date >= start_date)
            )
            """;

        // Results table
        String createResultTable = """
            CREATE TABLE IF NOT EXISTS results (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id INTEGER NOT NULL,
                subject_id INTEGER NOT NULL,
                term_id INTEGER NOT NULL,
                session_id INTEGER NOT NULL,
                class_id INTEGER NOT NULL,
                marks_obtained REAL NOT NULL CHECK(marks_obtained >= 0),
                total_marks REAL NOT NULL DEFAULT 100 CHECK(total_marks > 0),
                grade TEXT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
                FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE CASCADE,
                FOREIGN KEY (term_id) REFERENCES terms(id) ON DELETE CASCADE,
                FOREIGN KEY (session_id) REFERENCES sessions(id) ON DELETE CASCADE,
                FOREIGN KEY (class_id) REFERENCES classes(id) ON DELETE CASCADE,
                UNIQUE(student_id, subject_id, term_id, session_id)
            )
            """;

        try (PreparedStatement stmt = conn.prepareStatement(createUserTable)) {
            stmt.execute();
        }
        try (PreparedStatement stmt = conn.prepareStatement(createStudentTable)) {
            stmt.execute();
        }
        try (PreparedStatement stmt = conn.prepareStatement(createInstructorTable)) {
            stmt.execute();
        }
        try (PreparedStatement stmt = conn.prepareStatement(createSubjectTable)) {
            stmt.execute();
        }
        try (PreparedStatement stmt = conn.prepareStatement(createClassTable)) {
            stmt.execute();
        }
        try (PreparedStatement stmt = conn.prepareStatement(createSessionTable)) {
            stmt.execute();
        }
        try (PreparedStatement stmt = conn.prepareStatement(createTermTable)) {
            stmt.execute();
        }
        try (PreparedStatement stmt = conn.prepareStatement(createResultTable)) {
            stmt.execute();
        }

        logger.info("Database tables created successfully");
    }

    // Add this method to handle existing databases
    private static void addMissingColumns(Connection conn) throws SQLException {
        migrateLegacyTeacherTable(conn);

        // Add image_path to students table if missing
        addColumnIfMissing(conn, "students", "image_path", "TEXT");

        // Add image_path to instructors table if missing
        addColumnIfMissing(conn, "instructors", "image_path", "TEXT");
    }

    private static void migrateLegacyTeacherTable(Connection conn) throws SQLException {
        if (tableExists(conn, "instructors")) {
            return;
        }
        if (!tableExists(conn, "teachers")) {
            return;
        }

        try (Statement stmt = conn.createStatement()) {
            stmt.execute("ALTER TABLE teachers RENAME TO instructors");
            logger.info("Migrated legacy table name from teachers to instructors");
        }
    }

    private static boolean tableExists(Connection conn, String tableName) throws SQLException {
        String sql = "SELECT name FROM sqlite_master WHERE type='table' AND name = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, tableName);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static void addColumnIfMissing(Connection conn, String tableName, String columnName, String columnType) throws SQLException {
        try {
            // Try to select the column to see if it exists
            String checkSql = "SELECT " + columnName + " FROM " + tableName + " LIMIT 1";
            try (PreparedStatement stmt = conn.prepareStatement(checkSql);
                 ResultSet rs = stmt.executeQuery()) {
                // Column exists, do nothing
                logger.debug("Column " + columnName + " exists in " + tableName);
            }
        } catch (SQLException e) {
            // Column doesn't exist, add it
            try (Statement stmt = conn.createStatement()) {
                String alterSql = "ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + columnType;
                stmt.execute(alterSql);
                logger.info("Added " + columnName + " column to " + tableName + " table");
            } catch (SQLException ex) {
                logger.warn("Could not add " + columnName + " column to " + tableName + ": " + ex.getMessage());
            }
        }
    }

    private static void insertDefaultData(Connection conn) throws SQLException {
        insertDefaultAdmin(conn);
        insertSampleSubjects(conn);
        insertSampleSessions(conn);
    }

    private static void insertDefaultAdmin(Connection conn) throws SQLException {
        String checkAdmin = "SELECT COUNT(*) FROM users WHERE username = 'admin'";
        try (PreparedStatement stmt = conn.prepareStatement(checkAdmin);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.getInt(1) == 0) {
                String insertAdmin = "INSERT INTO users (username, password, role) VALUES (?, ?, ?)";
                try (PreparedStatement insertStmt = conn.prepareStatement(insertAdmin)) {
                    insertStmt.setString(1, "admin");
                    insertStmt.setString(2, PasswordUtil.hashPassword("Admin@123"));
                    insertStmt.setString(3, "ADMIN");
                    insertStmt.executeUpdate();
                    logger.info("Default admin user created");
                }
            }
        }
    }

    private static void insertSampleSubjects(Connection conn) throws SQLException {
        String checkSubjects = "SELECT COUNT(*) FROM subjects";
        try (PreparedStatement stmt = conn.prepareStatement(checkSubjects);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.getInt(1) == 0) {
                String[] subjects = {
                        "MTH", "Mathematics",
                        "ENG", "English"
                };

                String insertSubject = "INSERT INTO subjects (subject_code, subject_name, credit_hours) VALUES (?, ?, ?)";
                try (PreparedStatement insertStmt = conn.prepareStatement(insertSubject)) {
                    for (int i = 0; i < subjects.length; i += 2) {
                        insertStmt.setString(1, subjects[i]);
                        insertStmt.setString(2, subjects[i + 1]);
                        insertStmt.setInt(3, 3);
                        insertStmt.addBatch();
                    }
                    insertStmt.executeBatch();
                    logger.info("Sample subjects inserted");
                }
            }
        }
    }

    private static void insertSampleSessions(Connection conn) throws SQLException {
        String checkSessions = "SELECT COUNT(*) FROM sessions";
        try (PreparedStatement stmt = conn.prepareStatement(checkSessions);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.getInt(1) == 0) {
                String insertSession = """
                    INSERT INTO sessions (session_name, start_date, end_date, is_active) 
                    VALUES (?, ?, ?, ?)
                    """;
                try (PreparedStatement insertStmt = conn.prepareStatement(insertSession)) {
                    // Current academic year
                    java.sql.Date startDate = new java.sql.Date(System.currentTimeMillis());
                    java.sql.Date endDate = new java.sql.Date(
                            System.currentTimeMillis() + (365L * 24 * 60 * 60 * 1000)
                    );

                    insertStmt.setString(1, "2023-2024");
                    insertStmt.setDate(2, startDate);
                    insertStmt.setDate(3, endDate);
                    insertStmt.setBoolean(4, true);
                    insertStmt.executeUpdate();
                    logger.info("Sample session inserted");
                }
            }
        }
    }
}


/*
package com.college.collegemanagementsystem.database;

import com.college.collegemanagementsystem.security.PasswordUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.*;

public class DatabaseInitializer {
    private static final Logger logger = LogManager.getLogger(DatabaseInitializer.class);

    public static void initializeDatabase(Connection conn) throws SQLException {
        createTables(conn);
        updateExistingTables(conn);
        insertDefaultData(conn);
    }

    private static void createTables(Connection conn) throws SQLException {
        // Users table
        String createUserTable = """
            CREATE TABLE IF NOT EXISTS users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT UNIQUE NOT NULL,
                password TEXT NOT NULL,
                role TEXT NOT NULL CHECK(role IN ('ADMIN', 'USER')),
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """;

        // Students table
        String createStudentTable = """
            CREATE TABLE IF NOT EXISTS students (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id TEXT UNIQUE NOT NULL,
                first_name TEXT NOT NULL,
                last_name TEXT NOT NULL,
                date_of_birth DATE,
                gender TEXT CHECK(gender IN ('MALE', 'FEMALE', 'OTHER')),
                address TEXT,
                phone TEXT,
                email TEXT,
                class_id INTEGER,
                image_path TEXT,  -- ADD THIS LINE
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (class_id) REFERENCES classes(id) ON DELETE SET NULL
            )
            """;

        // Teachers table
        String createTeacherTable = """
            CREATE TABLE IF NOT EXISTS teachers (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                teacher_id TEXT UNIQUE NOT NULL,
                first_name TEXT NOT NULL,
                last_name TEXT NOT NULL,
                date_of_birth DATE,
                gender TEXT CHECK(gender IN ('MALE', 'FEMALE', 'OTHER')),
                address TEXT,
                phone TEXT,
                email TEXT,
                subject_id INTEGER,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE SET NULL
            )
            """;

        // Subjects table
        String createSubjectTable = """
            CREATE TABLE IF NOT EXISTS subjects (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                subject_code TEXT UNIQUE NOT NULL,
                subject_name TEXT NOT NULL,
                description TEXT,
                credit_hours INTEGER DEFAULT 3 CHECK(credit_hours > 0),
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """;

        // Classes table
        String createClassTable = """
            CREATE TABLE IF NOT EXISTS classes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                class_name TEXT UNIQUE NOT NULL,
                class_code TEXT UNIQUE NOT NULL,
                teacher_id INTEGER,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (teacher_id) REFERENCES teachers(id) ON DELETE SET NULL
            )
            """;

        // Sessions table
        String createSessionTable = """
            CREATE TABLE IF NOT EXISTS sessions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                session_name TEXT UNIQUE NOT NULL,
                start_date DATE NOT NULL,
                end_date DATE NOT NULL,
                is_active BOOLEAN DEFAULT 0,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                CHECK (end_date >= start_date)
            )
            """;

        // Terms table
        String createTermTable = """
            CREATE TABLE IF NOT EXISTS terms (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                term_name TEXT NOT NULL,
                session_id INTEGER NOT NULL,
                start_date DATE NOT NULL,
                end_date DATE NOT NULL,
                is_active BOOLEAN DEFAULT 0,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (session_id) REFERENCES sessions(id) ON DELETE CASCADE,
                CHECK (end_date >= start_date)
            )
            """;

        // Results table
        String createResultTable = """
            CREATE TABLE IF NOT EXISTS results (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id INTEGER NOT NULL,
                subject_id INTEGER NOT NULL,
                term_id INTEGER NOT NULL,
                session_id INTEGER NOT NULL,
                class_id INTEGER NOT NULL,
                marks_obtained REAL NOT NULL CHECK(marks_obtained >= 0),
                total_marks REAL NOT NULL DEFAULT 100 CHECK(total_marks > 0),
                grade TEXT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
                FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE CASCADE,
                FOREIGN KEY (term_id) REFERENCES terms(id) ON DELETE CASCADE,
                FOREIGN KEY (session_id) REFERENCES sessions(id) ON DELETE CASCADE,
                FOREIGN KEY (class_id) REFERENCES classes(id) ON DELETE CASCADE,
                UNIQUE(student_id, subject_id, term_id, session_id)
            )
            """;

        try (PreparedStatement stmt = conn.prepareStatement(createUserTable)) {
            stmt.execute();
        }
        try (PreparedStatement stmt = conn.prepareStatement(createStudentTable)) {
            stmt.execute();
        }
        try (PreparedStatement stmt = conn.prepareStatement(createTeacherTable)) {
            stmt.execute();
        }
        try (PreparedStatement stmt = conn.prepareStatement(createSubjectTable)) {
            stmt.execute();
        }
        try (PreparedStatement stmt = conn.prepareStatement(createClassTable)) {
            stmt.execute();
        }
        try (PreparedStatement stmt = conn.prepareStatement(createSessionTable)) {
            stmt.execute();
        }
        try (PreparedStatement stmt = conn.prepareStatement(createTermTable)) {
            stmt.execute();
        }
        try (PreparedStatement stmt = conn.prepareStatement(createResultTable)) {
            stmt.execute();
        }

        logger.info("Database tables created successfully");
    }

    private static void insertDefaultData(Connection conn) throws SQLException {
        // Insert default admin user if not exists
        insertDefaultAdmin(conn);

        // Insert sample subjects if none exist
        insertSampleSubjects(conn);

        // Insert sample sessions if none exist
        insertSampleSessions(conn);
    }

    private static void updateExistingTables(Connection conn) throws SQLException {
        try {
            try (PreparedStatement stmt = conn.prepareStatement("SELECT image_path FROM students LIMIT 1");
                 ResultSet rs = stmt.executeQuery()) {
            }
        } catch (SQLException e) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("ALTER TABLE students ADD COLUMN image_path TEXT");
                logger.info("Added image_path column to students table");
            } catch (SQLException ex) {
                logger.warn("Could not add image_path column: " + ex.getMessage());
            }
        }
    }

    private static void insertDefaultAdmin(Connection conn) throws SQLException {
        String checkAdmin = "SELECT COUNT(*) FROM users WHERE username = 'admin'";
        try (PreparedStatement stmt = conn.prepareStatement(checkAdmin);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.getInt(1) == 0) {
                String insertAdmin = "INSERT INTO users (username, password, role) VALUES (?, ?, ?)";
                try (PreparedStatement insertStmt = conn.prepareStatement(insertAdmin)) {
                    insertStmt.setString(1, "admin");
                    insertStmt.setString(2, PasswordUtil.hashPassword("Admin@123"));
                    insertStmt.setString(3, "ADMIN");
                    insertStmt.executeUpdate();
                    logger.info("Default admin user created");
                }
            }
        }
    }

    private static void insertSampleSubjects(Connection conn) throws SQLException {
        String checkSubjects = "SELECT COUNT(*) FROM subjects";
        try (PreparedStatement stmt = conn.prepareStatement(checkSubjects);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.getInt(1) == 0) {
                String[] subjects = {
                        "MTH001", "Mathematics",
                        "ENG001", "English Language",
                        "PHY001", "Physics",
                        "CHM001", "Chemistry",
                        "CSC001", "Computer Science"
                };

                String insertSubject = "INSERT INTO subjects (subject_code, subject_name, credit_hours) VALUES (?, ?, ?)";
                try (PreparedStatement insertStmt = conn.prepareStatement(insertSubject)) {
                    for (int i = 0; i < subjects.length; i += 2) {
                        insertStmt.setString(1, subjects[i]);
                        insertStmt.setString(2, subjects[i + 1]);
                        insertStmt.setInt(3, 3);
                        insertStmt.addBatch();
                    }
                    insertStmt.executeBatch();
                    logger.info("Sample subjects inserted");
                }
            }
        }
    }

    private static void insertSampleSessions(Connection conn) throws SQLException {
        String checkSessions = "SELECT COUNT(*) FROM sessions";
        try (PreparedStatement stmt = conn.prepareStatement(checkSessions);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.getInt(1) == 0) {
                String insertSession = """
                    INSERT INTO sessions (session_name, start_date, end_date, is_active) 
                    VALUES (?, ?, ?, ?)
                    """;
                try (PreparedStatement insertStmt = conn.prepareStatement(insertSession)) {
                    // Current academic year
                    java.sql.Date startDate = new java.sql.Date(System.currentTimeMillis());
                    java.sql.Date endDate = new java.sql.Date(
                            System.currentTimeMillis() + (365L * 24 * 60 * 60 * 1000)
                    );

                    insertStmt.setString(1, "2024-2025");
                    insertStmt.setDate(2, startDate);
                    insertStmt.setDate(3, endDate);
                    insertStmt.setBoolean(4, true);
                    insertStmt.executeUpdate();
                    logger.info("Sample session inserted");
                }
            }
        }
    }
}*/
