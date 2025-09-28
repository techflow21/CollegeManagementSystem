package com.college.collegemanagementsystem.service;

import com.college.collegemanagementsystem.database.DatabaseManager;
import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Result;
import com.college.collegemanagementsystem.util.Validator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ResultService {
    private static final Logger logger = LogManager.getLogger(ResultService.class);

    public void createResult(Result result) throws BusinessException, DatabaseException {
        validateResult(result);

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sql = """
                INSERT INTO results (student_id, subject_id, term_id, session_id, class_id, 
                                    marks_obtained, total_marks, grade)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setInt(1, result.getStudentId());
                    stmt.setInt(2, result.getSubjectId());
                    stmt.setInt(3, result.getTermId());
                    stmt.setInt(4, result.getSessionId());
                    stmt.setInt(5, result.getClassId());
                    stmt.setDouble(6, result.getMarksObtained());
                    stmt.setDouble(7, result.getTotalMarks());
                    stmt.setString(8, calculateGrade(result.getMarksObtained(), result.getTotalMarks()));

                    int affectedRows = stmt.executeUpdate();
                    if (affectedRows == 0) {
                        throw new SQLException("Creating result failed, no rows affected.");
                    }

                    // Get the last inserted row ID for SQLite
                    try (Statement keyStmt = conn.createStatement();
                         ResultSet rs = keyStmt.executeQuery("SELECT last_insert_rowid()")) {
                        if (rs.next()) {
                            result.setId(rs.getInt(1));
                        }
                    }

                    conn.commit();
                    logger.info("Result created successfully for student ID {}", result.getStudentId());
                }
            } catch (SQLException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    logger.error("Rollback failed", rollbackEx);
                }
                if (e.getMessage() != null && e.getMessage().contains("UNIQUE constraint failed")) {
                    throw new BusinessException("Result already exists for this student, subject, term, and session combination");
                }
                logger.error("Database error during result creation", e);
                throw new DatabaseException("Failed to create result", e);
            }
        } catch (SQLException e) {
            logger.error("Connection error during result creation", e);
            throw new DatabaseException("Failed to create result", e);
        }
    }

    public List<Result> getAllResults() throws DatabaseException {
        List<Result> results = new ArrayList<>();
        String sql = """
            SELECT r.id, r.student_id, r.subject_id, r.term_id, r.session_id, r.class_id,
                   r.marks_obtained, r.total_marks, r.grade, r.created_at,
                   s.first_name, s.last_name, sub.subject_name, t.term_name, 
                   ses.session_name, c.class_name
            FROM results r
            LEFT JOIN students s ON r.student_id = s.id
            LEFT JOIN subjects sub ON r.subject_id = sub.id
            LEFT JOIN terms t ON r.term_id = t.id
            LEFT JOIN sessions ses ON r.session_id = ses.id
            LEFT JOIN classes c ON r.class_id = c.id
            ORDER BY r.created_at DESC
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Result result = mapResultSetToResult(rs);
                results.add(result);
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching results", e);
            throw new DatabaseException("Failed to retrieve results", e);
        }
        return results;
    }

    public Result getResultById(int id) throws BusinessException, DatabaseException {
        if (id <= 0) {
            throw new BusinessException("Invalid result ID");
        }

        String sql = """
            SELECT r.id, r.student_id, r.subject_id, r.term_id, r.session_id, r.class_id,
                   r.marks_obtained, r.total_marks, r.grade, r.created_at,
                   s.first_name, s.last_name, sub.subject_name, t.term_name, 
                   ses.session_name, c.class_name
            FROM results r
            LEFT JOIN students s ON r.student_id = s.id
            LEFT JOIN subjects sub ON r.subject_id = sub.id
            LEFT JOIN terms t ON r.term_id = t.id
            LEFT JOIN sessions ses ON r.session_id = ses.id
            LEFT JOIN classes c ON r.class_id = c.id
            WHERE r.id = ?
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToResult(rs);
                } else {
                    throw new BusinessException("Result not found");
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching result", e);
            throw new DatabaseException("Failed to retrieve result", e);
        }
    }

    public void updateResult(Result result) throws BusinessException, DatabaseException {
        if (result.getId() <= 0) {
            throw new BusinessException("Invalid result ID");
        }

        validateResult(result);

        try (Connection conn = DatabaseManager.getConnection()) {
            String sql = """
                UPDATE results 
                SET student_id = ?, subject_id = ?, term_id = ?, session_id = ?, class_id = ?,
                    marks_obtained = ?, total_marks = ?, grade = ?
                WHERE id = ?
                """;
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, result.getStudentId());
                stmt.setInt(2, result.getSubjectId());
                stmt.setInt(3, result.getTermId());
                stmt.setInt(4, result.getSessionId());
                stmt.setInt(5, result.getClassId());
                stmt.setDouble(6, result.getMarksObtained());
                stmt.setDouble(7, result.getTotalMarks());
                stmt.setString(8, calculateGrade(result.getMarksObtained(), result.getTotalMarks()));
                stmt.setInt(9, result.getId());

                int affectedRows = stmt.executeUpdate();
                if (affectedRows == 0) {
                    throw new BusinessException("Result not found");
                }
                logger.info("Result updated successfully for student ID {}", result.getStudentId());
            }
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE constraint failed")) {
                throw new BusinessException("Result already exists for this student, subject, term, and session combination");
            }
            logger.error("Database error during result update", e);
            throw new DatabaseException("Failed to update result", e);
        }
    }

    public void deleteResult(int id) throws BusinessException, DatabaseException {
        if (id <= 0) {
            throw new BusinessException("Invalid result ID");
        }

        try (Connection conn = DatabaseManager.getConnection()) {
            String sql = "DELETE FROM results WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, id);
                int affectedRows = stmt.executeUpdate();
                if (affectedRows == 0) {
                    throw new BusinessException("Result not found");
                }
                logger.info("Result with ID {} deleted successfully", id);
            }
        } catch (SQLException e) {
            logger.error("Database error during result deletion", e);
            throw new DatabaseException("Failed to delete result", e);
        }
    }

    public List<Result> getResultsByStudent(int studentId) throws DatabaseException {
        List<Result> results = new ArrayList<>();
        String sql = """
            SELECT r.id, r.student_id, r.subject_id, r.term_id, r.session_id, r.class_id,
                   r.marks_obtained, r.total_marks, r.grade, r.created_at,
                   s.first_name, s.last_name, sub.subject_name, t.term_name, 
                   ses.session_name, c.class_name
            FROM results r
            LEFT JOIN students s ON r.student_id = s.id
            LEFT JOIN subjects sub ON r.subject_id = sub.id
            LEFT JOIN terms t ON r.term_id = t.id
            LEFT JOIN sessions ses ON r.session_id = ses.id
            LEFT JOIN classes c ON r.class_id = c.id
            WHERE r.student_id = ?
            ORDER BY t.start_date DESC, sub.subject_name
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, studentId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    results.add(mapResultSetToResult(rs));
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching results by student", e);
            throw new DatabaseException("Failed to retrieve results by student", e);
        }
        return results;
    }

    public List<Object[]> getAveragePerformanceBySubject() throws DatabaseException {
        String sql = """
            SELECT sub.subject_name, AVG((r.marks_obtained / r.total_marks) * 100) as average_score
            FROM results r
            JOIN subjects sub ON r.subject_id = sub.id
            GROUP BY sub.id, sub.subject_name
            ORDER BY average_score DESC
            LIMIT 10
            """;

        List<Object[]> data = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                data.add(new Object[]{rs.getString("subject_name"), rs.getDouble("average_score")});
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching average performance", e);
            throw new DatabaseException("Failed to fetch average performance", e);
        }
        return data;
    }

    public double getStudentAverage(int studentId, int sessionId, int termId) throws DatabaseException {
        String sql = """
            SELECT AVG((marks_obtained / total_marks) * 100) as average
            FROM results
            WHERE student_id = ? AND session_id = ? AND term_id = ?
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, studentId);
            stmt.setInt(2, sessionId);
            stmt.setInt(3, termId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("average");
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while calculating student average", e);
            throw new DatabaseException("Failed to calculate student average", e);
        }
        return 0.0;
    }

    private Result mapResultSetToResult(ResultSet rs) throws SQLException {
        Result result = new Result();
        result.setId(rs.getInt("id"));
        result.setStudentId(rs.getInt("student_id"));
        result.setStudentName(rs.getString("first_name") + " " + rs.getString("last_name"));
        result.setSubjectId(rs.getInt("subject_id"));
        result.setSubjectName(rs.getString("subject_name"));
        result.setTermId(rs.getInt("term_id"));
        result.setTermName(rs.getString("term_name"));
        result.setSessionId(rs.getInt("session_id"));
        result.setSessionName(rs.getString("session_name"));
        result.setClassId(rs.getInt("class_id"));
        result.setClassName(rs.getString("class_name"));
        result.setMarksObtained(rs.getDouble("marks_obtained"));
        result.setTotalMarks(rs.getDouble("total_marks"));
        result.setGrade(rs.getString("grade"));
        result.setCreatedAt(rs.getString("created_at"));
        return result;
    }

    private void validateResult(Result result) throws BusinessException {
        // Required fields
        Validator.validatePositiveNumber(result.getStudentId(), "Student ID");
        Validator.validatePositiveNumber(result.getSubjectId(), "Subject ID");
        Validator.validatePositiveNumber(result.getTermId(), "Term ID");
        Validator.validatePositiveNumber(result.getSessionId(), "Session ID");
        Validator.validatePositiveNumber(result.getClassId(), "Class ID");
        Validator.validatePositiveNumber(result.getMarksObtained(), "Marks Obtained");
        Validator.validatePositiveNumber(result.getTotalMarks(), "Total Marks");

        // Marks validation
        if (result.getMarksObtained() > result.getTotalMarks()) {
            throw new BusinessException("Marks obtained cannot be greater than total marks");
        }

        if (result.getMarksObtained() < 0) {
            throw new BusinessException("Marks obtained cannot be negative");
        }
    }

    private String calculateGrade(double marksObtained, double totalMarks) {
        if (totalMarks <= 0) return "F";

        double percentage = (marksObtained / totalMarks) * 100;

        if (percentage >= 75) return "A";
        if (percentage >= 70) return "B";
        if (percentage >= 60) return "C";
        if (percentage >= 50) return "D";
        if (percentage >= 40) return "E";
        return "F";
    }
}
