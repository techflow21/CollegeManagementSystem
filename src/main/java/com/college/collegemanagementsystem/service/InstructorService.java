package com.college.collegemanagementsystem.service;

import com.college.collegemanagementsystem.database.DatabaseManager;
import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Instructor;
import com.college.collegemanagementsystem.util.Validator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class InstructorService {
    private static final Logger logger = LogManager.getLogger(InstructorService.class);

    public void createInstructor(Instructor instructor) throws BusinessException, DatabaseException {
        validateInstructor(instructor);

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sql = "INSERT INTO instructors (teacher_id, first_name, last_name, date_of_birth, gender, address, phone, email, subject_id, image_path) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, instructor.getTeacherId().trim().toUpperCase());
                    stmt.setString(2, capitalizeFirstLetter(instructor.getFirstName().trim()));
                    stmt.setString(3, capitalizeFirstLetter(instructor.getLastName().trim()));
                    stmt.setDate(4, instructor.getDateOfBirth() != null ?
                            Date.valueOf(instructor.getDateOfBirth()) : null);
                    stmt.setString(5, instructor.getGender().toUpperCase());
                    stmt.setString(6, instructor.getAddress() != null ? instructor.getAddress().trim() : null);
                    stmt.setString(7, instructor.getPhone() != null ? instructor.getPhone().trim() : null);
                    stmt.setString(8, instructor.getEmail() != null ? instructor.getEmail().trim().toLowerCase() : null);
                    stmt.setInt(9, instructor.getSubjectId());
                    stmt.setString(10, instructor.getImagePath());

                    int affectedRows = stmt.executeUpdate();
                    if (affectedRows == 0) {
                        throw new SQLException("Creating instructor failed, no rows affected.");
                    }

                    try (Statement keyStmt = conn.createStatement();
                         ResultSet rs = keyStmt.executeQuery("SELECT last_insert_rowid()")) {
                        if (rs.next()) {
                            instructor.setId(rs.getInt(1));
                        }
                    }

                    conn.commit();
                    logger.info("Instructor {} created successfully", instructor.getTeacherId());
                }
            } catch (SQLException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    logger.error("Rollback failed", rollbackEx);
                }
                if (e.getMessage() != null && e.getMessage().contains("UNIQUE constraint failed")) {
                    if (e.getMessage().contains("teacher_id")) {
                        throw new BusinessException("Instructor ID already exists");
                    }
                }
                logger.error("Database error during instructor creation", e);
                throw new DatabaseException("Failed to create instructor", e);
            }
        } catch (SQLException e) {
            logger.error("Connection error during instructor creation", e);
            throw new DatabaseException("Failed to create instructor", e);
        }
    }

    public List<Instructor> getAllInstructors() throws DatabaseException {
        List<Instructor> instructors = new ArrayList<>();
        String sql = """
            SELECT i.id, i.teacher_id, i.first_name, i.last_name, i.date_of_birth, 
                   i.gender, i.address, i.phone, i.email, i.subject_id, s.subject_name, i.image_path, i.created_at
            FROM instructors i
            LEFT JOIN subjects s ON i.subject_id = s.id
            ORDER BY i.last_name, i.first_name
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Instructor instructor = mapResultSetToInstructor(rs);
                instructors.add(instructor);
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching instructors", e);
            throw new DatabaseException("Failed to retrieve instructors", e);
        }
        return instructors;
    }

    public Instructor getInstructorById(int id) throws BusinessException, DatabaseException {
        if (id <= 0) {
            throw new BusinessException("Invalid instructor ID");
        }

        String sql = """
            SELECT i.id, i.teacher_id, i.first_name, i.last_name, i.date_of_birth, 
                   i.gender, i.address, i.phone, i.email, i.subject_id, s.subject_name, i.image_path, i.created_at
            FROM instructors i
            LEFT JOIN subjects s ON i.subject_id = s.id
            WHERE i.id = ?
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToInstructor(rs);
                } else {
                    throw new BusinessException("Instructor not found");
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching instructor", e);
            throw new DatabaseException("Failed to retrieve instructor", e);
        }
    }

    public void updateInstructor(Instructor instructor) throws BusinessException, DatabaseException {
        if (instructor.getId() <= 0) {
            throw new BusinessException("Invalid instructor ID");
        }

        validateInstructor(instructor);

        try (Connection conn = DatabaseManager.getConnection()) {
            String sql = "UPDATE instructors SET teacher_id = ?, first_name = ?, last_name = ?, date_of_birth = ?, gender = ?, address = ?, phone = ?, email = ?, subject_id = ?, image_path = ? WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, instructor.getTeacherId().trim().toUpperCase());
                stmt.setString(2, capitalizeFirstLetter(instructor.getFirstName().trim()));
                stmt.setString(3, capitalizeFirstLetter(instructor.getLastName().trim()));
                stmt.setDate(4, instructor.getDateOfBirth() != null ?
                        Date.valueOf(instructor.getDateOfBirth()) : null);
                stmt.setString(5, instructor.getGender().toUpperCase());
                stmt.setString(6, instructor.getAddress() != null ? instructor.getAddress().trim() : null);
                stmt.setString(7, instructor.getPhone() != null ? instructor.getPhone().trim() : null);
                stmt.setString(8, instructor.getEmail() != null ? instructor.getEmail().trim().toLowerCase() : null);
                stmt.setInt(9, instructor.getSubjectId());
                stmt.setString(10, instructor.getImagePath());
                stmt.setInt(11, instructor.getId());

                int affectedRows = stmt.executeUpdate();
                if (affectedRows == 0) {
                    throw new BusinessException("Instructor not found");
                }
                logger.info("Instructor {} updated successfully", instructor.getTeacherId());
            }
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE constraint failed")) {
                if (e.getMessage().contains("teacher_id")) {
                    throw new BusinessException("Instructor ID already exists");
                }
            }
            logger.error("Database error during instructor update", e);
            throw new DatabaseException("Failed to update instructor", e);
        }
    }

    public void deleteInstructor(int id) throws BusinessException, DatabaseException {
        if (id <= 0) {
            throw new BusinessException("Invalid instructor ID");
        }

        try (Connection conn = DatabaseManager.getConnection()) {
            // Check if instructor exists
            if (!instructorExists(id, conn)) {
                throw new BusinessException("Instructor not found");
            }

            // Check if instructor is assigned to any classes (prevent deletion if they are)
            if (isInstructorAssignedToClasses(id, conn)) {
                throw new BusinessException("Cannot delete instructor assigned to classes");
            }

            String sql = "DELETE FROM instructors WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, id);
                stmt.executeUpdate();
                logger.info("Instructor with ID {} deleted successfully", id);
            }
        } catch (SQLException e) {
            logger.error("Database error during instructor deletion", e);
            throw new DatabaseException("Failed to delete instructor", e);
        }
    }

    public int getTotalInstructors() throws DatabaseException {
        String sql = "SELECT COUNT(*) FROM instructors";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            logger.error("Database error while counting instructors", e);
            throw new DatabaseException("Failed to count instructors", e);
        }
    }

    public List<Instructor> getRecentInstructors(int limit) throws DatabaseException {
        List<Instructor> instructors = new ArrayList<>();
        String sql = """
            SELECT i.id, i.teacher_id, i.first_name, i.last_name, i.date_of_birth, 
                   i.gender, i.address, i.phone, i.email, i.subject_id, s.subject_name, i.image_path, i.created_at
            FROM instructors i
            LEFT JOIN subjects s ON i.subject_id = s.id
            ORDER BY i.created_at DESC
            LIMIT ?
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Instructor instructor = mapResultSetToInstructor(rs);
                    instructors.add(instructor);
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching recent instructors", e);
            throw new DatabaseException("Failed to fetch recent instructors", e);
        }
        return instructors;
    }

    private boolean instructorExists(int id, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM instructors WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private boolean isInstructorAssignedToClasses(int instructorId, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM classes WHERE teacher_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, instructorId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private Instructor mapResultSetToInstructor(ResultSet rs) throws SQLException {
        Instructor instructor = new Instructor();
        instructor.setId(rs.getInt("id"));
        instructor.setTeacherId(rs.getString("teacher_id"));
        instructor.setFirstName(rs.getString("first_name"));
        instructor.setLastName(rs.getString("last_name"));
        instructor.setDateOfBirth(rs.getDate("date_of_birth") != null ?
                rs.getDate("date_of_birth").toLocalDate() : null);
        instructor.setGender(rs.getString("gender"));
        instructor.setAddress(rs.getString("address"));
        instructor.setPhone(rs.getString("phone"));
        instructor.setEmail(rs.getString("email"));
        instructor.setSubjectId(rs.getInt("subject_id"));
        instructor.setSubjectName(rs.getString("subject_name"));
        instructor.setImagePath(rs.getString("image_path"));

        Timestamp createdAtTimestamp = rs.getTimestamp("created_at");
        if (createdAtTimestamp != null) {
            instructor.setCreatedAt(createdAtTimestamp.toLocalDateTime());
        }

        return instructor;
    }

    private void validateInstructor(Instructor instructor) throws BusinessException {
        // Required fields
        Validator.validateNotBlank(instructor.getTeacherId(), "Instructor ID");
        Validator.validateNotBlank(instructor.getFirstName(), "First Name");
        Validator.validateNotBlank(instructor.getLastName(), "Last Name");

        // Instructor ID validation
        String instructorId = instructor.getTeacherId().trim();
        if (instructorId.length() < 3 || instructorId.length() > 20) {
            throw new BusinessException("Instructor ID must be between 3 and 20 characters");
        }

        if (!instructorId.matches("^[A-Z0-9-]+$")) {
            throw new BusinessException("Instructor ID can only contain uppercase letters, numbers, and hyphens");
        }

        // Name validation
        Validator.validateLength(instructor.getFirstName().trim(), 1, 50, "First Name");
        Validator.validateLength(instructor.getLastName().trim(), 1, 50, "Last Name");

        // Date validation
        Validator.validateDateNotFuture(instructor.getDateOfBirth(), "Date of Birth");

        // Gender validation
        if (instructor.getGender() != null && !instructor.getGender().isEmpty()) {
            String gender = instructor.getGender().toUpperCase();
            if (!"MALE".equals(gender) && !"FEMALE".equals(gender) && !"OTHER".equals(gender)) {
                throw new BusinessException("Gender must be Male, Female, or Other");
            }
        }

        // Contact validation
        Validator.validateEmail(instructor.getEmail(), "Email");
        Validator.validatePhone(instructor.getPhone(), "Phone");

        // Subject validation
        if (instructor.getSubjectId() <= 0) {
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