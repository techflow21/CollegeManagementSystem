package com.college.collegemanagementsystem.service;

import com.college.collegemanagementsystem.database.DatabaseManager;
import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.User;
import com.college.collegemanagementsystem.security.PasswordUtil;
import com.college.collegemanagementsystem.util.Validator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserService {
    private static final Logger logger = LogManager.getLogger(UserService.class);

    public User authenticate(String username, String password) throws BusinessException, DatabaseException {
        Validator.validateNotBlank(username, "Username");
        Validator.validateNotBlank(password, "Password");

        try (Connection conn = DatabaseManager.getConnection()) {
            String sql = "SELECT id, username, password, role, created_at FROM users WHERE username = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, username.trim().toLowerCase());

                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        String storedHash = rs.getString("password");
                        if (PasswordUtil.verifyPassword(password, storedHash)) {
                            User user = new User();
                            user.setId(rs.getInt("id"));
                            user.setUsername(rs.getString("username"));
                            user.setRole(rs.getString("role"));
                            user.setCreatedAt(rs.getString("created_at"));
                            logger.info("User {} authenticated successfully", username);
                            return user;
                        }
                    }
                }
            }
            logger.warn("Authentication failed for username: {}", username);
            throw new BusinessException("Invalid username or password");
        } catch (SQLException e) {
            logger.error("Database error during authentication", e);
            throw new DatabaseException("Authentication failed due to database error", e);
        }
    }
    public void createUser(User user, String plainPassword) throws BusinessException, DatabaseException {
        validateUser(user, plainPassword);

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sql = "INSERT INTO users (username, password, role) VALUES (?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, user.getUsername().trim().toLowerCase());
                    stmt.setString(2, PasswordUtil.hashPassword(plainPassword));
                    stmt.setString(3, user.getRole());

                    int affectedRows = stmt.executeUpdate();
                    if (affectedRows == 0) {
                        throw new SQLException("Creating user failed, no rows affected.");
                    }

                    // Get the last inserted row ID for SQLite
                    try (Statement keyStmt = conn.createStatement();
                         ResultSet rs = keyStmt.executeQuery("SELECT last_insert_rowid()")) {
                        if (rs.next()) {
                            user.setId(rs.getInt(1));
                        } else {
                            throw new SQLException("Creating user failed, no ID obtained.");
                        }
                    }

                    conn.commit();
                    logger.info("User {} created successfully", user.getUsername());
                }
            } catch (SQLException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    logger.error("Rollback failed", rollbackEx);
                }
                if (e.getMessage() != null && (e.getMessage().contains("UNIQUE constraint failed") ||
                        e.getMessage().contains("username") || e.getMessage().contains("USERNAME"))) {
                    logger.warn("Attempt to create duplicate user: {}", user.getUsername());
                    throw new BusinessException("Username already exists");
                }
                logger.error("Database error during user creation", e);
                throw new DatabaseException("Failed to create user", e);
            }
        } catch (SQLException e) {
            logger.error("Connection error during user creation", e);
            throw new DatabaseException("Failed to create user", e);
        }
    }

    public List<User> getAllUsers() throws DatabaseException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT id, username, role, created_at FROM users ORDER BY username";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                User user = new User();
                user.setId(rs.getInt("id"));
                user.setUsername(rs.getString("username"));
                user.setRole(rs.getString("role"));
                user.setCreatedAt(rs.getString("created_at"));
                users.add(user);
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching users", e);
            throw new DatabaseException("Failed to retrieve users", e);
        }
        return users;
    }

    public User getUserById(int userId) throws BusinessException, DatabaseException {
        if (userId <= 0) {
            throw new BusinessException("Invalid user ID");
        }

        String sql = "SELECT id, username, role, created_at FROM users WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    User user = new User();
                    user.setId(rs.getInt("id"));
                    user.setUsername(rs.getString("username"));
                    user.setRole(rs.getString("role"));
                    user.setCreatedAt(rs.getString("created_at"));
                    return user;
                } else {
                    throw new BusinessException("User not found");
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching user", e);
            throw new DatabaseException("Failed to retrieve user", e);
        }
    }

    public void updateUser(User user) throws BusinessException, DatabaseException {
        if (user.getId() <= 0) {
            throw new BusinessException("Invalid user ID");
        }

        // Don't allow changing the role of the last admin
        if (isLastAdmin(user.getId()) && !"ADMIN".equals(user.getRole())) {
            throw new BusinessException("Cannot change the role of the last admin user");
        }

        validateUserForUpdate(user);

        try (Connection conn = DatabaseManager.getConnection()) {
            String sql = "UPDATE users SET username = ?, role = ? WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, user.getUsername().trim().toLowerCase());
                stmt.setString(2, user.getRole());
                stmt.setInt(3, user.getId());

                int affectedRows = stmt.executeUpdate();
                if (affectedRows == 0) {
                    throw new BusinessException("User not found");
                }
                logger.info("User {} updated successfully", user.getUsername());
            }
        } catch (SQLException e) {
            if (e.getMessage() != null && (e.getMessage().contains("UNIQUE constraint failed") ||
                    e.getMessage().contains("username") || e.getMessage().contains("USERNAME"))) {
                logger.warn("Attempt to update user to duplicate username: {}", user.getUsername());
                throw new BusinessException("Username already exists");
            }
            logger.error("Database error during user update", e);
            throw new DatabaseException("Failed to update user", e);
        }
    }

    public void deleteUser(int userId) throws BusinessException, DatabaseException {
        if (userId <= 0) {
            throw new BusinessException("Invalid user ID");
        }

        // Prevent deleting the last admin
        if (isLastAdmin(userId)) {
            throw new BusinessException("Cannot delete the last admin user");
        }

        try (Connection conn = DatabaseManager.getConnection()) {
            String sql = "DELETE FROM users WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, userId);
                int affectedRows = stmt.executeUpdate();
                if (affectedRows == 0) {
                    throw new BusinessException("User not found");
                }
                logger.info("User with ID {} deleted successfully", userId);
            }
        } catch (SQLException e) {
            logger.error("Database error during user deletion", e);
            throw new DatabaseException("Failed to delete user", e);
        }
    }

    private boolean isLastAdmin(int userId) throws DatabaseException {
        String sql = "SELECT role FROM users WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next() && "ADMIN".equals(rs.getString("role"))) {
                    // Count other admin users
                    String countSql = "SELECT COUNT(*) FROM users WHERE role = 'ADMIN' AND id != ?";
                    try (PreparedStatement countStmt = conn.prepareStatement(countSql)) {
                        countStmt.setInt(1, userId);
                        try (ResultSet countRs = countStmt.executeQuery()) {
                            return countRs.next() && countRs.getInt(1) == 0;
                        }
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while checking admin status", e);
            throw new DatabaseException("Failed to check admin status", e);
        }
        return false;
    }

    private void validateUser(User user, String password) throws BusinessException {
        Validator.validateNotBlank(user.getUsername(), "Username");
        Validator.validateNotBlank(user.getRole(), "Role");
        Validator.validateNotBlank(password, "Password");

        // Username validation
        String username = user.getUsername().trim();
        if (username.length() < 3 || username.length() > 50) {
            throw new BusinessException("Username must be between 3 and 50 characters");
        }

        if (!username.matches("^[a-zA-Z0-9._-]+$")) {
            throw new BusinessException("Username can only contain letters, numbers, dots, underscores, and hyphens");
        }

        // Password validation
        if (password.length() < 6) {
            throw new BusinessException("Password must be at least 6 characters long");
        }

        // Role validation
        if (!"ADMIN".equals(user.getRole()) && !"USER".equals(user.getRole())) {
            throw new BusinessException("Invalid role. Must be ADMIN or USER");
        }
    }

    private void validateUserForUpdate(User user) throws BusinessException {
        Validator.validateNotBlank(user.getUsername(), "Username");
        Validator.validateNotBlank(user.getRole(), "Role");

        // Username validation
        String username = user.getUsername().trim();
        if (username.length() < 3 || username.length() > 50) {
            throw new BusinessException("Username must be between 3 and 50 characters");
        }

        if (!username.matches("^[a-zA-Z0-9._-]+$")) {
            throw new BusinessException("Username can only contain letters, numbers, dots, underscores, and hyphens");
        }

        // Role validation
        if (!"ADMIN".equals(user.getRole()) && !"USER".equals(user.getRole())) {
            throw new BusinessException("Invalid role. Must be ADMIN or USER");
        }
    }
}