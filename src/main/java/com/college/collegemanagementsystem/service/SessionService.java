package com.college.collegemanagementsystem.service;

import com.college.collegemanagementsystem.database.DatabaseManager;
import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Session;
import com.college.collegemanagementsystem.util.Validator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SessionService {
    private static final Logger logger = LogManager.getLogger(SessionService.class);

    public void createSession(Session session) throws BusinessException, DatabaseException {
        validateSession(session);

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sql = "INSERT INTO sessions (session_name, start_date, end_date, is_active) VALUES (?, ?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, session.getSessionName().trim());
                    stmt.setDate(2, Date.valueOf(session.getStartDate()));
                    stmt.setDate(3, Date.valueOf(session.getEndDate()));
                    stmt.setBoolean(4, session.isActive());

                    int affectedRows = stmt.executeUpdate();
                    if (affectedRows == 0) {
                        throw new SQLException("Creating session failed, no rows affected.");
                    }

                    // Get the last inserted row ID for SQLite
                    try (Statement keyStmt = conn.createStatement();
                         ResultSet rs = keyStmt.executeQuery("SELECT last_insert_rowid()")) {
                        if (rs.next()) {
                            session.setId(rs.getInt(1));
                        }
                    }

                    conn.commit();
                    logger.info("Session {} created successfully", session.getSessionName());
                }
            } catch (SQLException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    logger.error("Rollback failed", rollbackEx);
                }
                if (e.getMessage() != null && e.getMessage().contains("UNIQUE constraint failed")) {
                    if (e.getMessage().contains("session_name")) {
                        throw new BusinessException("Session name already exists");
                    }
                }
                logger.error("Database error during session creation", e);
                throw new DatabaseException("Failed to create session", e);
            }
        } catch (SQLException e) {
            logger.error("Connection error during session creation", e);
            throw new DatabaseException("Failed to create session", e);
        }
    }

    public List<Session> getAllSessions() throws DatabaseException {
        List<Session> sessions = new ArrayList<>();
        String sql = "SELECT id, session_name, start_date, end_date, is_active, created_at FROM sessions ORDER BY start_date DESC";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Session session = mapResultSetToSession(rs);
                sessions.add(session);
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching sessions", e);
            throw new DatabaseException("Failed to retrieve sessions", e);
        }
        return sessions;
    }

    public Session getSessionById(int id) throws BusinessException, DatabaseException {
        if (id <= 0) {
            throw new BusinessException("Invalid session ID");
        }

        String sql = "SELECT id, session_name, start_date, end_date, is_active, created_at FROM sessions WHERE id = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToSession(rs);
                } else {
                    throw new BusinessException("Session not found");
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching session", e);
            throw new DatabaseException("Failed to retrieve session", e);
        }
    }

    public void updateSession(Session session) throws BusinessException, DatabaseException {
        if (session.getId() <= 0) {
            throw new BusinessException("Invalid session ID");
        }

        validateSession(session);

        try (Connection conn = DatabaseManager.getConnection()) {
            String sql = "UPDATE sessions SET session_name = ?, start_date = ?, end_date = ?, is_active = ? WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, session.getSessionName().trim());
                stmt.setDate(2, Date.valueOf(session.getStartDate()));
                stmt.setDate(3, Date.valueOf(session.getEndDate()));
                stmt.setBoolean(4, session.isActive());
                stmt.setInt(5, session.getId());

                int affectedRows = stmt.executeUpdate();
                if (affectedRows == 0) {
                    throw new BusinessException("Session not found");
                }
                logger.info("Session {} updated successfully", session.getSessionName());
            }
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE constraint failed")) {
                if (e.getMessage().contains("session_name")) {
                    throw new BusinessException("Session name already exists");
                }
            }
            logger.error("Database error during session update", e);
            throw new DatabaseException("Failed to update session", e);
        }
    }

    public void deleteSession(int id) throws BusinessException, DatabaseException {
        if (id <= 0) {
            throw new BusinessException("Invalid session ID");
        }

        try (Connection conn = DatabaseManager.getConnection()) {
            // Check if session exists
            if (!sessionExists(id, conn)) {
                throw new BusinessException("Session not found");
            }

            // Check if session has terms or results (prevent deletion if they do)
            if (hasSessionTerms(id, conn) || hasSessionResults(id, conn)) {
                throw new BusinessException("Cannot delete session with associated terms or results");
            }

            String sql = "DELETE FROM sessions WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, id);
                stmt.executeUpdate();
                logger.info("Session with ID {} deleted successfully", id);
            }
        } catch (SQLException e) {
            logger.error("Database error during session deletion", e);
            throw new DatabaseException("Failed to delete session", e);
        }
    }

    public int getActiveSessionsCount() throws DatabaseException {
        String sql = "SELECT COUNT(*) FROM sessions WHERE is_active = 1";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            logger.error("Database error while counting active sessions", e);
            throw new DatabaseException("Failed to count active sessions", e);
        }
    }

    public List<Session> getActiveSessions() throws DatabaseException {
        List<Session> sessions = new ArrayList<>();
        String sql = "SELECT id, session_name, start_date, end_date, is_active, created_at FROM sessions WHERE is_active = 1 ORDER BY start_date DESC";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                sessions.add(mapResultSetToSession(rs));
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching active sessions", e);
            throw new DatabaseException("Failed to retrieve active sessions", e);
        }
        return sessions;
    }

    private boolean sessionExists(int id, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM sessions WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private boolean hasSessionTerms(int sessionId, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM terms WHERE session_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, sessionId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private boolean hasSessionResults(int sessionId, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM results WHERE session_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, sessionId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private Session mapResultSetToSession(ResultSet rs) throws SQLException {
        Session session = new Session();
        session.setId(rs.getInt("id"));
        session.setSessionName(rs.getString("session_name"));
        session.setStartDate(rs.getDate("start_date").toLocalDate());
        session.setEndDate(rs.getDate("end_date").toLocalDate());
        session.setActive(rs.getBoolean("is_active"));
        session.setCreatedAt(rs.getString("created_at"));
        return session;
    }

    private void validateSession(Session session) throws BusinessException {
        // Required fields
        Validator.validateNotBlank(session.getSessionName(), "Session Name");
        Validator.validateNotNull(session.getStartDate(), "Start Date");
        Validator.validateNotNull(session.getEndDate(), "End Date");

        // Session name validation
        String sessionName = session.getSessionName().trim();
        if (sessionName.length() < 4 || sessionName.length() > 50) {
            throw new BusinessException("Session name must be between 4 and 50 characters");
        }

        // Date validation
        Validator.validateDateNotFuture(session.getStartDate(), "Start Date");
        Validator.validateDateRange(session.getStartDate(), session.getEndDate(), "Start Date", "End Date");
    }
}