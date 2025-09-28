package com.college.collegemanagementsystem.service;

import com.college.collegemanagementsystem.database.DatabaseManager;
import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Term;
import com.college.collegemanagementsystem.util.Validator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class TermService {
    private static final Logger logger = LogManager.getLogger(TermService.class);

    public void createTerm(Term term) throws BusinessException, DatabaseException {
        validateTerm(term);

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sql = "INSERT INTO terms (term_name, session_id, start_date, end_date, is_active) VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, term.getTermName().trim());
                    stmt.setInt(2, term.getSessionId());
                    stmt.setDate(3, Date.valueOf(term.getStartDate()));
                    stmt.setDate(4, Date.valueOf(term.getEndDate()));
                    stmt.setBoolean(5, term.isActive());

                    int affectedRows = stmt.executeUpdate();
                    if (affectedRows == 0) {
                        throw new SQLException("Creating term failed, no rows affected.");
                    }

                    // Get the last inserted row ID for SQLite
                    try (Statement keyStmt = conn.createStatement();
                         ResultSet rs = keyStmt.executeQuery("SELECT last_insert_rowid()")) {
                        if (rs.next()) {
                            term.setId(rs.getInt(1));
                        }
                    }

                    conn.commit();
                    logger.info("Term {} created successfully", term.getTermName());
                }
            } catch (SQLException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    logger.error("Rollback failed", rollbackEx);
                }
                logger.error("Database error during term creation", e);
                throw new DatabaseException("Failed to create term", e);
            }
        } catch (SQLException e) {
            logger.error("Connection error during term creation", e);
            throw new DatabaseException("Failed to create term", e);
        }
    }

    public List<Term> getAllTerms() throws DatabaseException {
        List<Term> terms = new ArrayList<>();
        String sql = """
            SELECT t.id, t.term_name, t.session_id, t.start_date, t.end_date, t.is_active, 
                   t.created_at, s.session_name
            FROM terms t
            LEFT JOIN sessions s ON t.session_id = s.id
            ORDER BY t.start_date DESC
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Term term = mapResultSetToTerm(rs);
                terms.add(term);
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching terms", e);
            throw new DatabaseException("Failed to retrieve terms", e);
        }
        return terms;
    }

    public Term getTermById(int id) throws BusinessException, DatabaseException {
        if (id <= 0) {
            throw new BusinessException("Invalid term ID");
        }

        String sql = """
            SELECT t.id, t.term_name, t.session_id, t.start_date, t.end_date, t.is_active, 
                   t.created_at, s.session_name
            FROM terms t
            LEFT JOIN sessions s ON t.session_id = s.id
            WHERE t.id = ?
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToTerm(rs);
                } else {
                    throw new BusinessException("Term not found");
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching term", e);
            throw new DatabaseException("Failed to retrieve term", e);
        }
    }

    public void updateTerm(Term term) throws BusinessException, DatabaseException {
        if (term.getId() <= 0) {
            throw new BusinessException("Invalid term ID");
        }

        validateTerm(term);

        try (Connection conn = DatabaseManager.getConnection()) {
            String sql = "UPDATE terms SET term_name = ?, session_id = ?, start_date = ?, end_date = ?, is_active = ? WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, term.getTermName().trim());
                stmt.setInt(2, term.getSessionId());
                stmt.setDate(3, Date.valueOf(term.getStartDate()));
                stmt.setDate(4, Date.valueOf(term.getEndDate()));
                stmt.setBoolean(5, term.isActive());
                stmt.setInt(6, term.getId());

                int affectedRows = stmt.executeUpdate();
                if (affectedRows == 0) {
                    throw new BusinessException("Term not found");
                }
                logger.info("Term {} updated successfully", term.getTermName());
            }
        } catch (SQLException e) {
            logger.error("Database error during term update", e);
            throw new DatabaseException("Failed to update term", e);
        }
    }

    public void deleteTerm(int id) throws BusinessException, DatabaseException {
        if (id <= 0) {
            throw new BusinessException("Invalid term ID");
        }

        try (Connection conn = DatabaseManager.getConnection()) {
            // Check if term exists
            if (!termExists(id, conn)) {
                throw new BusinessException("Term not found");
            }

            // Check if term has results (prevent deletion if they do)
            if (hasTermResults(id, conn)) {
                throw new BusinessException("Cannot delete term with existing results");
            }

            String sql = "DELETE FROM terms WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, id);
                stmt.executeUpdate();
                logger.info("Term with ID {} deleted successfully", id);
            }
        } catch (SQLException e) {
            logger.error("Database error during term deletion", e);
            throw new DatabaseException("Failed to delete term", e);
        }
    }

    public List<Term> getActiveTerms() throws DatabaseException {
        List<Term> terms = new ArrayList<>();
        String sql = """
            SELECT t.id, t.term_name, t.session_id, t.start_date, t.end_date, t.is_active, 
                   t.created_at, s.session_name
            FROM terms t
            LEFT JOIN sessions s ON t.session_id = s.id
            WHERE t.is_active = 1
            ORDER BY t.start_date DESC
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                terms.add(mapResultSetToTerm(rs));
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching active terms", e);
            throw new DatabaseException("Failed to retrieve active terms", e);
        }
        return terms;
    }

    public List<Term> getTermsBySession(int sessionId) throws DatabaseException {
        List<Term> terms = new ArrayList<>();
        String sql = """
            SELECT t.id, t.term_name, t.session_id, t.start_date, t.end_date, t.is_active, 
                   t.created_at, s.session_name
            FROM terms t
            LEFT JOIN sessions s ON t.session_id = s.id
            WHERE t.session_id = ?
            ORDER BY t.start_date DESC
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, sessionId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    terms.add(mapResultSetToTerm(rs));
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching terms by session", e);
            throw new DatabaseException("Failed to retrieve terms by session", e);
        }
        return terms;
    }

    private boolean termExists(int id, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM terms WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private boolean hasTermResults(int termId, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM results WHERE term_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, termId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private Term mapResultSetToTerm(ResultSet rs) throws SQLException {
        Term term = new Term();
        term.setId(rs.getInt("id"));
        term.setTermName(rs.getString("term_name"));
        term.setSessionId(rs.getInt("session_id"));
        term.setStartDate(rs.getDate("start_date").toLocalDate());
        term.setEndDate(rs.getDate("end_date").toLocalDate());
        term.setActive(rs.getBoolean("is_active"));
        term.setSessionName(rs.getString("session_name"));
        term.setCreatedAt(rs.getString("created_at"));
        return term;
    }

    private void validateTerm(Term term) throws BusinessException {
        // Required fields
        Validator.validateNotBlank(term.getTermName(), "Term Name");
        Validator.validateNotNull(term.getSessionId(), "Session");
        Validator.validateNotNull(term.getStartDate(), "Start Date");
        Validator.validateNotNull(term.getEndDate(), "End Date");

        // Term name validation
        String termName = term.getTermName().trim();
        if (termName.length() < 2 || termName.length() > 50) {
            throw new BusinessException("Term name must be between 2 and 50 characters");
        }

        // Session validation
        if (term.getSessionId() <= 0) {
            throw new BusinessException("Please select a valid session");
        }

        // Date validation
        Validator.validateDateNotFuture(term.getStartDate(), "Start Date");
        Validator.validateDateRange(term.getStartDate(), term.getEndDate(), "Start Date", "End Date");
    }
}
