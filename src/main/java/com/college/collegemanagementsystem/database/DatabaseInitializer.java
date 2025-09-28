package com.college.collegemanagementsystem.database;

import com.college.collegemanagementsystem.security.PasswordUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DatabaseInitializer {
    private static final Logger logger = LogManager.getLogger(DatabaseInitializer.class);

    public static void initializeDatabase(Connection conn) throws SQLException {
        createTables(conn);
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
}