package com.college.collegemanagementsystem.service;

import com.college.collegemanagementsystem.model.Instructor;
import com.college.collegemanagementsystem.database.DatabaseManager;
import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.util.Validator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class InstructorService {
    private static final Logger logger = LogManager.getLogger(InstructorService.class);

    public void createTeacher(Instructor teacher) throws BusinessException, DatabaseException {
        validateTeacher(teacher);

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sql = "INSERT INTO teachers (teacher_id, first_name, last_name, date_of_birth, gender, address, phone, email, subject_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, teacher.getTeacherId().trim().toUpperCase());
                    stmt.setString(2, capitalizeFirstLetter(teacher.getFirstName().trim()));
                    stmt.setString(3, capitalizeFirstLetter(teacher.getLastName().trim()));
                    stmt.setDate(4, teacher.getDateOfBirth() != null ?
                            Date.valueOf(teacher.getDateOfBirth()) : null);
                    stmt.setString(5, teacher.getGender().trim().toUpperCase());
                    stmt.setString(6, teacher.getAddress() != null ? teacher.getAddress().trim() : null);
                    stmt.setString(7, teacher.getPhone() != null ? teacher.getPhone().trim() : null);
                    stmt.setString(8, teacher.getEmail() != null ? teacher.getEmail().trim().toLowerCase() : null);
                    stmt.setInt(9, teacher.getSubjectId());

                    int affectedRows = stmt.executeUpdate();
                    if (affectedRows == 0) {
                        throw new SQLException("Creating teacher failed, no rows affected.");
                    }

                    // Get the last inserted row ID for SQLite
                    try (Statement keyStmt = conn.createStatement();
                         ResultSet rs = keyStmt.executeQuery("SELECT last_insert_rowid()")) {
                        if (rs.next()) {
                            teacher.setId(rs.getInt(1));
                        }
                    }

                    conn.commit();
                    logger.info("Teacher {} created successfully", teacher.getTeacherId());
                }
            } catch (SQLException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    logger.error("Rollback failed", rollbackEx);
                }
                if (e.getMessage() != null && e.getMessage().contains("UNIQUE constraint failed")) {
                    if (e.getMessage().contains("teacher_id")) {
                        throw new BusinessException("Teacher ID already exists");
                    }
                }
                logger.error("Database error during teacher creation", e);
                throw new DatabaseException("Failed to create teacher", e);
            }
        } catch (SQLException e) {
            logger.error("Connection error during teacher creation", e);
            throw new DatabaseException("Failed to create teacher", e);
        }
    }

    public List<Instructor> getAllTeachers() throws DatabaseException {
        List<Instructor> teachers = new ArrayList<>();
        String sql = """
            SELECT t.id, t.teacher_id, t.first_name, t.last_name, t.date_of_birth, 
                   t.gender, t.address, t.phone, t.email, t.subject_id, s.subject_name, t.created_at
            FROM teachers t
            LEFT JOIN subjects s ON t.subject_id = s.id
            ORDER BY t.last_name, t.first_name
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Instructor teacher = mapResultSetToTeacher(rs);
                teachers.add(teacher);
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching teachers", e);
            throw new DatabaseException("Failed to retrieve teachers", e);
        }
        return teachers;
    }

    public Instructor getTeacherById(int id) throws BusinessException, DatabaseException {
        if (id <= 0) {
            throw new BusinessException("Invalid teacher ID");
        }

        String sql = """
            SELECT t.id, t.teacher_id, t.first_name, t.last_name, t.date_of_birth, 
                   t.gender, t.address, t.phone, t.email, t.subject_id, s.subject_name, t.created_at
            FROM teachers t
            LEFT JOIN subjects s ON t.subject_id = s.id
            WHERE t.id = ?
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToTeacher(rs);
                } else {
                    throw new BusinessException("Teacher not found");
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching teacher", e);
            throw new DatabaseException("Failed to retrieve teacher", e);
        }
    }

    public void updateTeacher(Instructor teacher) throws BusinessException, DatabaseException {
        if (teacher.getId() <= 0) {
            throw new BusinessException("Invalid teacher ID");
        }

        validateTeacher(teacher);

        try (Connection conn = DatabaseManager.getConnection()) {
            String sql = "UPDATE teachers SET teacher_id = ?, first_name = ?, last_name = ?, date_of_birth = ?, gender = ?, address = ?, phone = ?, email = ?, subject_id = ? WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, teacher.getTeacherId().trim().toUpperCase());
                stmt.setString(2, capitalizeFirstLetter(teacher.getFirstName().trim()));
                stmt.setString(3, capitalizeFirstLetter(teacher.getLastName().trim()));
                stmt.setDate(4, teacher.getDateOfBirth() != null ?
                        Date.valueOf(teacher.getDateOfBirth()) : null);
                stmt.setString(5, teacher.getGender().trim().toUpperCase());
                stmt.setString(6, teacher.getAddress() != null ? teacher.getAddress().trim() : null);
                stmt.setString(7, teacher.getPhone() != null ? teacher.getPhone().trim() : null);
                stmt.setString(8, teacher.getEmail() != null ? teacher.getEmail().trim().toLowerCase() : null);
                stmt.setInt(9, teacher.getSubjectId());
                stmt.setInt(10, teacher.getId());

                int affectedRows = stmt.executeUpdate();
                if (affectedRows == 0) {
                    throw new BusinessException("Teacher not found");
                }
                logger.info("Teacher {} updated successfully", teacher.getTeacherId());
            }
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE constraint failed")) {
                if (e.getMessage().contains("teacher_id")) {
                    throw new BusinessException("Teacher ID already exists");
                }
            }
            logger.error("Database error during teacher update", e);
            throw new DatabaseException("Failed to update teacher", e);
        }
    }

    public void deleteTeacher(int id) throws BusinessException, DatabaseException {
        if (id <= 0) {
            throw new BusinessException("Invalid teacher ID");
        }

        try (Connection conn = DatabaseManager.getConnection()) {
            // Check if teacher exists
            if (!teacherExists(id, conn)) {
                throw new BusinessException("Teacher not found");
            }

            // Check if teacher is assigned to any classes (prevent deletion if they are)
            if (isTeacherAssignedToClasses(id, conn)) {
                throw new BusinessException("Cannot delete teacher assigned to classes");
            }

            String sql = "DELETE FROM teachers WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, id);
                stmt.executeUpdate();
                logger.info("Teacher with ID {} deleted successfully", id);
            }
        } catch (SQLException e) {
            logger.error("Database error during teacher deletion", e);
            throw new DatabaseException("Failed to delete teacher", e);
        }
    }

    public int getTotalTeachers() throws DatabaseException {
        String sql = "SELECT COUNT(*) FROM teachers";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            logger.error("Database error while counting teachers", e);
            throw new DatabaseException("Failed to count teachers", e);
        }
    }

    public List<Instructor> getRecentTeachers(int limit) throws DatabaseException {
        String sql = """
            SELECT t.id, t.teacher_id, t.first_name, t.last_name, t.date_of_birth, 
                   t.gender, t.address, t.phone, t.email, t.subject_id, s.subject_name, t.created_at
            FROM teachers t
            LEFT JOIN subjects s ON t.subject_id = s.id
            ORDER BY t.created_at DESC
            LIMIT ?
            """;

        List<Instructor> teachers = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Instructor teacher = mapResultSetToTeacher(rs);
                    teachers.add(teacher);
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching recent teachers", e);
            throw new DatabaseException("Failed to fetch recent teachers", e);
        }
        return teachers;
    }

    private boolean teacherExists(int id, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM teachers WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private boolean isTeacherAssignedToClasses(int teacherId, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM classes WHERE teacher_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, teacherId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private Instructor mapResultSetToTeacher(ResultSet rs) throws SQLException {
        Instructor teacher = new Instructor();
        teacher.setId(rs.getInt("id"));
        teacher.setTeacherId(rs.getString("teacher_id"));
        teacher.setFirstName(rs.getString("first_name"));
        teacher.setLastName(rs.getString("last_name"));
        teacher.setDateOfBirth(rs.getDate("date_of_birth") != null ?
                rs.getDate("date_of_birth").toLocalDate() : null);
        teacher.setGender(rs.getString("gender"));
        teacher.setAddress(rs.getString("address"));
        teacher.setPhone(rs.getString("phone"));
        teacher.setEmail(rs.getString("email"));
        teacher.setSubjectId(rs.getInt("subject_id"));
        teacher.setSubjectName(rs.getString("subject_name"));
        teacher.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return teacher;
    }

    private void validateTeacher(Instructor teacher) throws BusinessException {
        // Required fields
        Validator.validateNotBlank(teacher.getTeacherId(), "Teacher ID");
        Validator.validateNotBlank(teacher.getFirstName(), "First Name");
        Validator.validateNotBlank(teacher.getLastName(), "Last Name");

        // Teacher ID validation
        String teacherId = teacher.getTeacherId().trim();
        if (teacherId.length() < 3 || teacherId.length() > 20) {
            throw new BusinessException("Teacher ID must be between 3 and 20 characters");
        }

        if (!teacherId.matches("^[A-Z0-9-]+$")) {
            throw new BusinessException("Teacher ID can only contain uppercase letters, numbers, and hyphens");
        }

        // Name validation
        Validator.validateLength(teacher.getFirstName().trim(), 1, 50, "First Name");
        Validator.validateLength(teacher.getLastName().trim(), 1, 50, "Last Name");

        // Date validation
        Validator.validateDateNotFuture(teacher.getDateOfBirth(), "Date of Birth");

        // Gender validation
        if (teacher.getGender() != null && !teacher.getGender().isEmpty()) {
            String gender = teacher.getGender().toUpperCase();
            if (!"MALE".equals(gender) && !"FEMALE".equals(gender) && !"OTHER".equals(gender)) {
                throw new BusinessException("Gender must be Male, Female, or Other");
            }
        }

        // Contact validation
        Validator.validateEmail(teacher.getEmail(), "Email");
        Validator.validatePhone(teacher.getPhone(), "Phone");

        // Subject validation
        if (teacher.getSubjectId() <= 0) {
            throw new BusinessException("Please select a subject");
        }
    }

    private String capitalizeFirstLetter(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }
}