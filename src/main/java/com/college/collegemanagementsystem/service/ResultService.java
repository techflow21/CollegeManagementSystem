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

    /*private Result mapResultSetToResult(ResultSet rs) throws SQLException {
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
    }*/


    // src/main/java/com/college/collegemanagementsystem/service/ResultService.java

    // Add this method to your ResultService class:
    public Result getResultByStudentSubjectTermSession(int studentId, int subjectId, int termId, int sessionId)
            throws BusinessException, DatabaseException {

        if (studentId <= 0) {
            throw new BusinessException("Invalid student ID");
        }
        if (subjectId <= 0) {
            throw new BusinessException("Invalid subject ID");
        }
        if (termId <= 0) {
            throw new BusinessException("Invalid term ID");
        }
        if (sessionId <= 0) {
            throw new BusinessException("Invalid session ID");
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
        WHERE r.student_id = ? AND r.subject_id = ? AND r.term_id = ? AND r.session_id = ?
        """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, studentId);
            stmt.setInt(2, subjectId);
            stmt.setInt(3, termId);
            stmt.setInt(4, sessionId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToResult(rs);
                } else {
                    return null; // No result found for this combination
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching result by student, subject, term, and session", e);
            throw new DatabaseException("Failed to retrieve result", e);
        }
    }

    // Also add this method for getting results by student and session (useful for report cards):
    public List<Result> getResultsByStudentAndSession(int studentId, int sessionId)
            throws DatabaseException {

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
        WHERE r.student_id = ? AND r.session_id = ?
        ORDER BY sub.subject_name
        """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, studentId);
            stmt.setInt(2, sessionId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    results.add(mapResultSetToResult(rs));
                }
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching results by student and session", e);
            throw new DatabaseException("Failed to retrieve results", e);
        }
        return results;
    }

    // Add this method for getting average performance by subject:
    /*public List<Object[]> getAveragePerformanceBySubject() throws DatabaseException {
        List<Object[]> data = new ArrayList<>();
        String sql = """
        SELECT sub.subject_name, AVG((r.marks_obtained / r.total_marks) * 100) as average_score
        FROM results r
        JOIN subjects sub ON r.subject_id = sub.id
        GROUP BY sub.id, sub.subject_name
        ORDER BY average_score DESC
        """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                data.add(new Object[]{
                        rs.getString("subject_name"),
                        rs.getDouble("average_score")
                });
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching average performance by subject", e);
            throw new DatabaseException("Failed to fetch average performance", e);
        }
        return data;
    }*/

    // Add this method for getting enrollment trend:
    public List<Object[]> getEnrollmentTrend() throws DatabaseException {
        List<Object[]> data = new ArrayList<>();
        String sql = """
        SELECT strftime('%Y-%m', created_at) as month, COUNT(*) as count
        FROM students 
        WHERE created_at >= date('now', '-6 months')
        GROUP BY strftime('%Y-%m', created_at)
        ORDER BY month
        """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                data.add(new Object[]{
                        rs.getString("month"),
                        rs.getInt("count")
                });
            }
        } catch (SQLException e) {
            logger.error("Database error while fetching enrollment trend", e);
            throw new DatabaseException("Failed to fetch enrollment trend", e);
        }
        return data;
    }

    // Add this method for getting recent students:
    /*public List<Student> getRecentStudents(int limit) throws DatabaseException {
        List<Student> students = new ArrayList<>();
        String sql = """
        SELECT s.id, s.student_id, s.first_name, s.last_name, s.date_of_birth,
               s.gender, s.address, s.phone, s.email, s.class_id, c.class_name, s.image_path, s.created_at
        FROM students s
        LEFT JOIN classes c ON s.class_id = c.id
        ORDER BY s.created_at DESC
        LIMIT ?
        """;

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
            throw new DatabaseException("Failed to retrieve recent students", e);
        }
        return students;
    }

    // Add this method for getting recent instructors/teachers:
    public List<Instructor> getRecentTeachers(int limit) throws DatabaseException {
        List<Instructor> instructors = new ArrayList<>();
        String sql = """
        SELECT t.id, t.teacher_id, t.first_name, t.last_name, t.date_of_birth,
               t.gender, t.address, t.phone, t.email, t.subject_id, s.subject_name, t.image_path, t.created_at
        FROM instructors t
        LEFT JOIN subjects s ON t.subject_id = s.id
        ORDER BY t.created_at DESC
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
            throw new DatabaseException("Failed to retrieve recent instructors", e);
        }
        return instructors;
    }*/

    // Helper methods (make sure these exist in your service class):
    /*private Student mapResultSetToStudent(ResultSet rs) throws SQLException {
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
        student.setImagePath(rs.getString("image_path"));

        Timestamp createdAtTimestamp = rs.getTimestamp("created_at");
        if (createdAtTimestamp != null) {
            student.setCreatedAt(createdAtTimestamp.toLocalDateTime());
        }

        return student;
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
    }*/

    private Result mapResultSetToResult(ResultSet rs) throws SQLException {
        Result result = new Result();
        result.setId(rs.getInt("id"));
        result.setStudentId(rs.getInt("student_id"));
        result.setSubjectId(rs.getInt("subject_id"));
        result.setTermId(rs.getInt("term_id"));
        result.setSessionId(rs.getInt("session_id"));
        result.setClassId(rs.getInt("class_id"));
        result.setMarksObtained(rs.getDouble("marks_obtained"));
        result.setTotalMarks(rs.getDouble("total_marks"));
        result.setGrade(rs.getString("grade"));

        // Set related data
        result.setStudentName(rs.getString("first_name") + " " + rs.getString("last_name"));
        result.setSubjectName(rs.getString("subject_name"));
        result.setTermName(rs.getString("term_name"));
        result.setSessionName(rs.getString("session_name"));
        result.setClassName(rs.getString("class_name"));

        Timestamp createdAtTimestamp = rs.getTimestamp("created_at");
        if (createdAtTimestamp != null) {
            //result.setCreatedAt(createdAtTimestamp.toLocalDateTime());
            result.setCreatedAt(rs.getString("created_at"));
        }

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
