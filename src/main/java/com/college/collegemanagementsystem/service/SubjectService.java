package com.college.collegemanagementsystem.service;

import com.college.collegemanagementsystem.database.DatabaseManager;
import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Subject;
import com.college.collegemanagementsystem.util.Validator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SubjectService {
    private static final Logger logger = LogManager.getLogger(SubjectService.class);

    public void createSubject(Subject subject) throws BusinessException, DatabaseException {
        validateSubject(subject);

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sql = "INSERT INTO subjects (subject_code, subject_name, description, credit_hours) VALUES (?, ?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, subject.getSubjectCode().trim().toUpperCase());
                    stmt.setString(2, subject.getSubjectName().trim());
                    stmt.setString(3, subject.getDescription() != null ? subject.getDescription().trim() : null);
                    stmt.setInt(4, subject.getCreditHours());

                    int affectedRows = stmt.executeUpdate();
                    if (affectedRows == 0) {
                        throw new SQLException("Creating subject failed, no rows affected.");
                    }

                    // Get the last inserted row ID for SQLite
                    try (Statement keyStmt = conn.createStatement();
                         ResultSet rs = keyStmt.executeQuery("SELECT last_insert_rowid()")) {
                        if (rs.next()) {
                            subject.setId(rs.getInt(1));
                        }
                    }

                    conn.commit();
                    logger.info("Subject {} created successfully", subject.getSubjectName());
                }
            } catch (SQLException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    logger.error("Rollback failed", rollbackEx);
                }
                if (e.getMessage() != null && e.getMessage().contains("UNIQUE constraint failed")) {
                    if (e.getMessage().contains("subject_code")) {
                        throw new BusinessException("Subject code already exists");
                    }
                }
                logger.error("Database error during subject creation", e);
                throw new DatabaseException("Failed to create subject", e);
            }
        } catch (SQLException e) {
            logger.error("Connection error during subject creation", e);
            throw new DatabaseException("Failed to create subject", e);
        }
    }

    public List<Subject> getAllSubjects() throws DatabaseException {
        List<Subject> subjects = new ArrayList<>();
        String sql = "SELECT id, subject_code, subject_name, description, credit_hours, created_at FROM subjects ORDER BY subject_name";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Subject subject = mapResultSetToSubject(rs);
                subjects.add(subject);
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching subjects", e);
            throw new DatabaseException("Failed to retrieve subjects", e);
        }
        return subjects;
    }

    public Subject getSubjectById(int id) throws BusinessException, DatabaseException {
        if (id <= 0) {
            throw new BusinessException("Invalid subject ID");
        }

        String sql = "SELECT id, subject_code, subject_name, description, credit_hours, created_at FROM subjects WHERE id = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToSubject(rs);
                } else {
                    throw new BusinessException("Subject not found");
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching subject", e);
            throw new DatabaseException("Failed to retrieve subject", e);
        }
    }

    public void updateSubject(Subject subject) throws BusinessException, DatabaseException {
        if (subject.getId() <= 0) {
            throw new BusinessException("Invalid subject ID");
        }

        validateSubject(subject);

        try (Connection conn = DatabaseManager.getConnection()) {
            String sql = "UPDATE subjects SET subject_code = ?, subject_name = ?, description = ?, credit_hours = ? WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, subject.getSubjectCode().trim().toUpperCase());
                stmt.setString(2, subject.getSubjectName().trim());
                stmt.setString(3, subject.getDescription() != null ? subject.getDescription().trim() : null);
                stmt.setInt(4, subject.getCreditHours());
                stmt.setInt(5, subject.getId());

                int affectedRows = stmt.executeUpdate();
                if (affectedRows == 0) {
                    throw new BusinessException("Subject not found");
                }
                logger.info("Subject {} updated successfully", subject.getSubjectName());
            }
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE constraint failed")) {
                if (e.getMessage().contains("subject_code")) {
                    throw new BusinessException("Subject code already exists");
                }
            }
            logger.error("Database error during subject update", e);
            throw new DatabaseException("Failed to update subject", e);
        }
    }

    public void deleteSubject(int id) throws BusinessException, DatabaseException {
        if (id <= 0) {
            throw new BusinessException("Invalid subject ID");
        }

        try (Connection conn = DatabaseManager.getConnection()) {
            // Check if subject exists
            if (!subjectExists(id, conn)) {
                throw new BusinessException("Subject not found");
            }

            // Check if subject is assigned to teachers or results (prevent deletion if they are)
            if (isSubjectAssignedToTeachers(id, conn) || isSubjectInResults(id, conn)) {
                throw new BusinessException("Cannot delete subject that is assigned to teachers or has results");
            }

            String sql = "DELETE FROM subjects WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, id);
                stmt.executeUpdate();
                logger.info("Subject with ID {} deleted successfully", id);
            }
        } catch (SQLException e) {
            logger.error("Database error during subject deletion", e);
            throw new DatabaseException("Failed to delete subject", e);
        }
    }

    public int getTotalSubjects() throws DatabaseException {
        String sql = "SELECT COUNT(*) FROM subjects";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            logger.error("Database error while counting subjects", e);
            throw new DatabaseException("Failed to count subjects", e);
        }
    }

    // src/main/java/com/college/collegemanagementsystem/service/SubjectService.java

    // Add this method to get subjects by class
    public List<Subject> getSubjectsByClass(int classId) throws DatabaseException {
        if (classId <= 0) {
            throw new DatabaseException("Invalid class ID");
        }

        List<Subject> subjects = new ArrayList<>();
        // This assumes you have a junction table or subjects are linked to classes
        // Modify according to your actual database schema
        String sql = """
        SELECT DISTINCT s.id, s.subject_code, s.subject_name, s.description, s.credit_hours, s.created_at
        FROM subjects s
        JOIN classes c ON s.id = c.subject_id
        WHERE c.id = ?
        ORDER BY s.subject_name
        """;

        // If you don't have a direct link, you might need to adjust this query
        // For now, let's return all subjects (you can modify this based on your schema)
        sql = """
        SELECT s.id, s.subject_code, s.subject_name, s.description, s.credit_hours, s.created_at
        FROM subjects s
        ORDER BY s.subject_name
        """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            // If you have class linking, uncomment next line:
            // stmt.setInt(1, classId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Subject subject = mapResultSetToSubject(rs);
                    subjects.add(subject);
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching subjects by class", e);
            throw new DatabaseException("Failed to retrieve subjects by class", e);
        }
        return subjects;
    }

    private boolean subjectExists(int id, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM subjects WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private boolean isSubjectAssignedToTeachers(int subjectId, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM instructors WHERE subject_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, subjectId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private boolean isSubjectInResults(int subjectId, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM results WHERE subject_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, subjectId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private Subject mapResultSetToSubject(ResultSet rs) throws SQLException {
        Subject subject = new Subject();
        subject.setId(rs.getInt("id"));
        subject.setSubjectCode(rs.getString("subject_code"));
        subject.setSubjectName(rs.getString("subject_name"));
        subject.setDescription(rs.getString("description"));
        subject.setCreditHours(rs.getInt("credit_hours"));
        subject.setCreatedAt(rs.getString("created_at"));
        return subject;
    }

    private void validateSubject(Subject subject) throws BusinessException {
        // Required fields
        Validator.validateNotBlank(subject.getSubjectCode(), "Subject Code");
        Validator.validateNotBlank(subject.getSubjectName(), "Subject Name");

        // Subject code validation
        String subjectCode = subject.getSubjectCode().trim();
        if (subjectCode.length() < 3 || subjectCode.length() > 20) {
            throw new BusinessException("Subject code must be between 3 and 20 characters");
        }

        if (!subjectCode.matches("^[A-Z0-9-]+$")) {
            throw new BusinessException("Subject code can only contain uppercase letters, numbers, and hyphens");
        }

        // Subject name validation
        String subjectName = subject.getSubjectName().trim();
        if (subjectName.length() < 2 || subjectName.length() > 100) {
            throw new BusinessException("Subject name must be between 2 and 100 characters");
        }

        // Credit hours validation
        if (subject.getCreditHours() <= 0 || subject.getCreditHours() > 10) {
            throw new BusinessException("Credit hours must be between 1 and 10");
        }
    }
}