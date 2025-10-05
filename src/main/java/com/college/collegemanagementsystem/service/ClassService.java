// src/main/java/com/college/collegemanagementsystem/service/ClassService.java
package com.college.collegemanagementsystem.service;

import com.college.collegemanagementsystem.database.DatabaseManager;
import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Class;
import com.college.collegemanagementsystem.util.Validator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ClassService {
    private static final Logger logger = LogManager.getLogger(ClassService.class);

    public void createClass(Class clazz) throws BusinessException, DatabaseException {
        validateClass(clazz);

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sql = "INSERT INTO classes (class_name, class_code, teacher_id) VALUES (?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, clazz.getClassName().trim());
                    stmt.setString(2, clazz.getClassCode().trim().toUpperCase());
                    stmt.setInt(3, clazz.getTeacherId());

                    stmt.executeUpdate();

                    // Get the last inserted row ID (SQLite compatible)
                    try (Statement keyStmt = conn.createStatement();
                         ResultSet rs = keyStmt.executeQuery("SELECT last_insert_rowid()")) {
                        if (rs.next()) {
                            clazz.setId(rs.getInt(1));
                        }
                    }

                    conn.commit();
                    logger.info("Class {} created successfully", clazz.getClassName());
                }
            } catch (SQLException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    logger.error("Rollback failed", rollbackEx);
                }
                if (e.getMessage() != null && e.getMessage().contains("UNIQUE constraint failed")) {
                    if (e.getMessage().contains("class_name")) {
                        throw new BusinessException("Class name already exists");
                    }
                    if (e.getMessage().contains("class_code")) {
                        throw new BusinessException("Class code already exists");
                    }
                }
                logger.error("Database error during class creation", e);
                throw new DatabaseException("Failed to create class", e);
            }
        } catch (SQLException e) {
            logger.error("Connection error during class creation", e);
            throw new DatabaseException("Failed to create class", e);
        }
    }

    public List<Class> getAllClasses() throws DatabaseException {
        List<Class> classes = new ArrayList<>();
        // Updated SQL to join with instructors table instead of teachers
        String sql = """
            SELECT c.id, c.class_name, c.class_code, c.teacher_id, i.first_name, i.last_name
            FROM classes c
            LEFT JOIN instructors i ON c.teacher_id = i.id
            ORDER BY c.class_name
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Class clazz = mapResultSetToClass(rs);
                classes.add(clazz);
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching classes", e);
            throw new DatabaseException("Failed to retrieve classes", e);
        }
        return classes;
    }

    public Class getClassById(int id) throws BusinessException, DatabaseException {
        if (id <= 0) {
            throw new BusinessException("Invalid class ID");
        }

        // Updated SQL to join with instructors table instead of teachers
        String sql = """
            SELECT c.id, c.class_name, c.class_code, c.teacher_id, i.first_name, i.last_name
            FROM classes c
            LEFT JOIN instructors i ON c.teacher_id = i.id
            WHERE c.id = ?
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToClass(rs);
                } else {
                    throw new BusinessException("Class not found");
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching class", e);
            throw new DatabaseException("Failed to retrieve class", e);
        }
    }

    public void updateClass(Class clazz) throws BusinessException, DatabaseException {
        if (clazz.getId() <= 0) {
            throw new BusinessException("Invalid class ID");
        }

        validateClass(clazz);

        try (Connection conn = DatabaseManager.getConnection()) {
            String sql = "UPDATE classes SET class_name = ?, class_code = ?, teacher_id = ? WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, clazz.getClassName().trim());
                stmt.setString(2, clazz.getClassCode().trim().toUpperCase());
                stmt.setInt(3, clazz.getTeacherId());
                stmt.setInt(4, clazz.getId());

                int affectedRows = stmt.executeUpdate();
                if (affectedRows == 0) {
                    throw new BusinessException("Class not found");
                }
                logger.info("Class {} updated successfully", clazz.getClassName());
            }
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE constraint failed")) {
                if (e.getMessage().contains("class_name")) {
                    throw new BusinessException("Class name already exists");
                }
                if (e.getMessage().contains("class_code")) {
                    throw new BusinessException("Class code already exists");
                }
            }
            logger.error("Database error during class update", e);
            throw new DatabaseException("Failed to update class", e);
        }
    }

    public void deleteClass(int id) throws BusinessException, DatabaseException {
        if (id <= 0) {
            throw new BusinessException("Invalid class ID");
        }

        try (Connection conn = DatabaseManager.getConnection()) {
            // Check if class exists
            if (!classExists(id, conn)) {
                throw new BusinessException("Class not found");
            }

            // Check if class has students assigned (prevent deletion if they do)
            if (hasClassStudents(id, conn)) {
                throw new BusinessException("Cannot delete class with assigned students");
            }

            String sql = "DELETE FROM classes WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, id);
                stmt.executeUpdate();
                logger.info("Class with ID {} deleted successfully", id);
            }
        } catch (SQLException e) {
            logger.error("Database error during class deletion", e);
            throw new DatabaseException("Failed to delete class", e);
        }
    }

    public int getTotalClasses() throws DatabaseException {
        String sql = "SELECT COUNT(*) FROM classes";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            logger.error("Database error while counting classes", e);
            throw new DatabaseException("Failed to count classes", e);
        }
    }

    private boolean classExists(int id, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM classes WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private boolean hasClassStudents(int classId, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM students WHERE class_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, classId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private Class mapResultSetToClass(ResultSet rs) throws SQLException {
        Class clazz = new Class();
        clazz.setId(rs.getInt("id"));
        clazz.setClassName(rs.getString("class_name"));
        clazz.setClassCode(rs.getString("class_code"));
        clazz.setTeacherId(rs.getInt("teacher_id"));
        if (rs.getInt("teacher_id") > 0) {
            clazz.setTeacherName(rs.getString("first_name") + " " + rs.getString("last_name"));
        }
        return clazz;
    }

    private void validateClass(Class clazz) throws BusinessException {
        // Required fields
        Validator.validateNotBlank(clazz.getClassName(), "Class Name");
        Validator.validateNotBlank(clazz.getClassCode(), "Class Code");

        // Class name validation
        String className = clazz.getClassName().trim();
        if (className.length() < 2 || className.length() > 50) {
            throw new BusinessException("Class name must be between 2 and 50 characters");
        }

        // Class code validation
        String classCode = clazz.getClassCode().trim();
        if (classCode.length() < 2 || classCode.length() > 20) {
            throw new BusinessException("Class code must be between 2 and 20 characters");
        }

        if (!classCode.matches("^[A-Z0-9-]+$")) {
            throw new BusinessException("Class code can only contain uppercase letters, numbers, and hyphens");
        }

        // Teacher validation
        if (clazz.getTeacherId() < 0) {
            throw new BusinessException("Invalid instructor selection");
        }
    }
}