package com.college.collegemanagementsystem.service;

import com.college.collegemanagementsystem.database.DatabaseManager;
import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Student;
import com.college.collegemanagementsystem.util.Validator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class StudentService {
    private static final Logger logger = LogManager.getLogger(StudentService.class);

    public void createStudent(Student student) throws BusinessException, DatabaseException {
        validateStudent(student);

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sql = "INSERT INTO students (student_id, first_name, last_name, date_of_birth, gender, address, phone, email, class_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, student.getStudentId().trim().toUpperCase());
                    stmt.setString(2, capitalizeFirstLetter(student.getFirstName().trim()));
                    stmt.setString(3, capitalizeFirstLetter(student.getLastName().trim()));
                    stmt.setDate(4, student.getDateOfBirth() != null ?
                            Date.valueOf(student.getDateOfBirth()) : null);
                    stmt.setString(5, student.getGender().trim().toUpperCase());
                    stmt.setString(6, student.getAddress() != null ? student.getAddress().trim() : null);
                    stmt.setString(7, student.getPhone() != null ? student.getPhone().trim() : null);
                    stmt.setString(8, student.getEmail() != null ? student.getEmail().trim().toLowerCase() : null);
                    stmt.setInt(9, student.getClassId());

                    int affectedRows = stmt.executeUpdate();
                    if (affectedRows == 0) {
                        throw new SQLException("Creating student failed, no rows affected.");
                    }

                    // Get the last inserted row ID for SQLite
                    try (Statement keyStmt = conn.createStatement();
                         ResultSet rs = keyStmt.executeQuery("SELECT last_insert_rowid()")) {
                        if (rs.next()) {
                            student.setId(rs.getInt(1));
                        }
                    }

                    conn.commit();
                    logger.info("Student {} created successfully", student.getStudentId());
                }
            } catch (SQLException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    logger.error("Rollback failed", rollbackEx);
                }
                if (e.getMessage() != null && e.getMessage().contains("UNIQUE constraint failed")) {
                    if (e.getMessage().contains("student_id")) {
                        throw new BusinessException("Student ID already exists");
                    }
                }
                logger.error("Database error during student creation", e);
                throw new DatabaseException("Failed to create student", e);
            }
        } catch (SQLException e) {
            logger.error("Connection error during student creation", e);
            throw new DatabaseException("Failed to create student", e);
        }
    }

    public List<Student> getAllStudents() throws DatabaseException {
        List<Student> students = new ArrayList<>();
        String sql = """
            SELECT s.id, s.student_id, s.first_name, s.last_name, s.date_of_birth, 
                   s.gender, s.address, s.phone, s.email, s.class_id, c.class_name, s.created_at
            FROM students s
            LEFT JOIN classes c ON s.class_id = c.id
            ORDER BY s.last_name, s.first_name
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Student student = mapResultSetToStudent(rs);
                students.add(student);
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching students", e);
            throw new DatabaseException("Failed to retrieve students", e);
        }
        return students;
    }

    public Student getStudentById(int id) throws BusinessException, DatabaseException {
        if (id <= 0) {
            throw new BusinessException("Invalid student ID");
        }

        String sql = """
            SELECT s.id, s.student_id, s.first_name, s.last_name, s.date_of_birth, 
                   s.gender, s.address, s.phone, s.email, s.class_id, c.class_name, s.created_at
            FROM students s
            LEFT JOIN classes c ON s.class_id = c.id
            WHERE s.id = ?
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToStudent(rs);
                } else {
                    throw new BusinessException("Student not found");
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching student", e);
            throw new DatabaseException("Failed to retrieve student", e);
        }
    }

    public void updateStudent(Student student) throws BusinessException, DatabaseException {
        if (student.getId() <= 0) {
            throw new BusinessException("Invalid student ID");
        }

        validateStudent(student);

        try (Connection conn = DatabaseManager.getConnection()) {
            String sql = "UPDATE students SET student_id = ?, first_name = ?, last_name = ?, date_of_birth = ?, gender = ?, address = ?, phone = ?, email = ?, class_id = ? WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, student.getStudentId().trim().toUpperCase());
                stmt.setString(2, capitalizeFirstLetter(student.getFirstName().trim()));
                stmt.setString(3, capitalizeFirstLetter(student.getLastName().trim()));
                stmt.setDate(4, student.getDateOfBirth() != null ?
                        Date.valueOf(student.getDateOfBirth()) : null);
                stmt.setString(5, student.getGender());
                stmt.setString(6, student.getAddress() != null ? student.getAddress().trim() : null);
                stmt.setString(7, student.getPhone() != null ? student.getPhone().trim() : null);
                stmt.setString(8, student.getEmail() != null ? student.getEmail().trim().toLowerCase() : null);
                stmt.setInt(9, student.getClassId());
                stmt.setInt(10, student.getId());

                int affectedRows = stmt.executeUpdate();
                if (affectedRows == 0) {
                    throw new BusinessException("Student not found");
                }
                logger.info("Student {} updated successfully", student.getStudentId());
            }
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE constraint failed")) {
                if (e.getMessage().contains("student_id")) {
                    throw new BusinessException("Student ID already exists");
                }
            }
            logger.error("Database error during student update", e);
            throw new DatabaseException("Failed to update student", e);
        }
    }

    public void deleteStudent(int id) throws BusinessException, DatabaseException {
        if (id <= 0) {
            throw new BusinessException("Invalid student ID");
        }

        try (Connection conn = DatabaseManager.getConnection()) {
            // Check if student exists
            if (!studentExists(id, conn)) {
                throw new BusinessException("Student not found");
            }

            // Check if student has results (prevent deletion if they do)
            if (hasResults(id, conn)) {
                throw new BusinessException("Cannot delete student with existing results");
            }

            String sql = "DELETE FROM students WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, id);
                stmt.executeUpdate();
                logger.info("Student with ID {} deleted successfully", id);
            }
        } catch (SQLException e) {
            logger.error("Database error during student deletion", e);
            throw new DatabaseException("Failed to delete student", e);
        }
    }

    public int getTotalStudents() throws DatabaseException {
        String sql = "SELECT COUNT(*) FROM students";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            logger.error("Database error while counting students", e);
            throw new DatabaseException("Failed to count students", e);
        }
    }

    public List<Object[]> getEnrollmentTrend() throws DatabaseException {
        // Get enrollment data for the last 6 months
        String sql = """
            SELECT 
                strftime('%Y-%m', created_at) as month,
                COUNT(*) as count
            FROM students 
            WHERE created_at >= date('now', '-6 months')
            GROUP BY strftime('%Y-%m', created_at)
            ORDER BY month
            """;

        List<Object[]> data = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                data.add(new Object[]{rs.getString("month"), rs.getInt("count")});
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching enrollment trend", e);
            throw new DatabaseException("Failed to fetch enrollment trend", e);
        }
        return data;
    }

    public List<Student> getRecentStudents(int limit) throws DatabaseException {
        String sql = """
            SELECT s.id, s.student_id, s.first_name, s.last_name, s.date_of_birth, 
                   s.gender, s.address, s.phone, s.email, s.class_id, c.class_name, s.created_at
            FROM students s
            LEFT JOIN classes c ON s.class_id = c.id
            ORDER BY s.created_at DESC
            LIMIT ?
            """;

        List<Student> students = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Student student = mapResultSetToStudent(rs);
                    students.add(student);
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching recent students", e);
            throw new DatabaseException("Failed to fetch recent students", e);
        }
        return students;
    }

    private boolean studentExists(int id, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM students WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private boolean hasResults(int studentId, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM results WHERE student_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private Student mapResultSetToStudent(ResultSet rs) throws SQLException {
        Student student = new Student();
        student.setId(rs.getInt("id"));
        student.setStudentId(rs.getString("student_id"));
        student.setFirstName(rs.getString("first_name"));
        student.setLastName(rs.getString("last_name"));
        student.setDateOfBirth(rs.getDate("date_of_birth") != null ?
                rs.getDate("date_of_birth").toLocalDate() : null);
        student.setGender(rs.getString("gender"));
        student.setAddress(rs.getString("address"));
        student.setPhone(rs.getString("phone"));
        student.setEmail(rs.getString("email"));
        student.setClassId(rs.getInt("class_id"));
        student.setClassName(rs.getString("class_name"));
        Timestamp createdAtTimestamp = rs.getTimestamp("created_at");
        if (createdAtTimestamp != null) {
            student.setCreatedAt(createdAtTimestamp.toLocalDateTime());
        }

        return student;
    }

    private void validateStudent(Student student) throws BusinessException {
        // Required fields
        Validator.validateNotBlank(student.getStudentId(), "Student ID");
        Validator.validateNotBlank(student.getFirstName(), "First Name");
        Validator.validateNotBlank(student.getLastName(), "Last Name");

        // Student ID validation
        String studentId = student.getStudentId().trim();
        if (studentId.length() < 3 || studentId.length() > 20) {
            throw new BusinessException("Student ID must be between 3 and 20 characters");
        }

        if (!studentId.matches("^[A-Z0-9-]+$")) {
            throw new BusinessException("Student ID can only contain uppercase letters, numbers, and hyphens");
        }

        // Name validation
        Validator.validateLength(student.getFirstName().trim(), 1, 50, "First Name");
        Validator.validateLength(student.getLastName().trim(), 1, 50, "Last Name");

        // Date validation
        Validator.validateDateNotFuture(student.getDateOfBirth(), "Date of Birth");

        // Gender validation
        if (student.getGender() != null && !student.getGender().isEmpty()) {
            String gender = student.getGender().toUpperCase();
            if (!"MALE".equals(gender) && !"FEMALE".equals(gender) && !"OTHER".equals(gender)) {
                throw new BusinessException("Gender must be Male, Female, or Other");
            }
        }

        // Contact validation
        Validator.validateEmail(student.getEmail(), "Email");
        Validator.validatePhone(student.getPhone(), "Phone");

        // Class validation
        if (student.getClassId() <= 0) {
            throw new BusinessException("Please select a class");
        }
    }

    private String capitalizeFirstLetter(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }
}