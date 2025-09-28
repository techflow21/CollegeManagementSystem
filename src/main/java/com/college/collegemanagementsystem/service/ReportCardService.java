package com.college.collegemanagementsystem.service;

import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Result;
import com.college.collegemanagementsystem.model.Session;
import com.college.collegemanagementsystem.model.Student;
import com.college.collegemanagementsystem.model.Term;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;

public class ReportCardService {
    private static final Logger logger = LogManager.getLogger(ReportCardService.class);
    private final StudentService studentService = new StudentService();
    private final ResultService resultService = new ResultService();
    private final TermService termService = new TermService();
    private final SessionService sessionService = new SessionService();

    public ReportCardData generateReportCard(int studentId, int sessionId, int termId)
            throws BusinessException, DatabaseException {

        // Validate student exists
        Student student = studentService.getStudentById(studentId);

        // Get results for the student in the specified session and term
        List<Result> results = resultService.getResultsByStudent(studentId);
        List<Result> filteredResults = results.stream()
                .filter(r -> r.getSessionId() == sessionId && r.getTermId() == termId)
                .toList();

        if (filteredResults.isEmpty()) {
            throw new BusinessException("No results found for this student in the specified session and term");
        }

        // Get term and session details
        Term term = termService.getTermById(termId);
        var session = sessionService.getSessionById(sessionId);

        // Calculate overall average
        double overallAverage = resultService.getStudentAverage(studentId, sessionId, termId);
        return new ReportCardData(student, term, session, filteredResults, overallAverage);
    }

    public static class ReportCardData {
        private final Student student;
        private final Term term;
        private final Session session;
        private final List<Result> results;
        private final double overallAverage;

        public ReportCardData(Student student, Term term, Session session,
                              List<Result> results, double overallAverage) {
            this.student = student;
            this.term = term;
            this.session = session;
            this.results = results;
            this.overallAverage = overallAverage;
        }

        // Getters
        public Student getStudent() { return student; }
        public Term getTerm() { return term; }
        public Session getSession() { return session; }
        public List<Result> getResults() { return results; }
        public double getOverallAverage() { return overallAverage; }
        public String getOverallGrade() {
            if (overallAverage >= 75) return "A";
            if (overallAverage >= 70) return "B";
            if (overallAverage >= 60) return "C";
            if (overallAverage >= 50) return "D";
            if (overallAverage >= 40) return "E";
            return "F";
        }
    }
}