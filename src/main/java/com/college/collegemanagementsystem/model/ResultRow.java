// src/main/java/com/college/collegemanagementsystem/model/ResultRow.java
package com.college.collegemanagementsystem.model;

import javafx.beans.property.*;
import java.text.DecimalFormat;

public class ResultRow {
    private SimpleIntegerProperty resultId;
    private SimpleStringProperty studentId;
    private SimpleStringProperty studentName;
    private SimpleIntegerProperty subjectId;
    private SimpleStringProperty subjectName;
    private SimpleIntegerProperty classId;
    private SimpleIntegerProperty termId;
    private SimpleIntegerProperty sessionId;
    private SimpleStringProperty test;  // Store as String for TextField binding
    private SimpleStringProperty ca;    // Store as String for TextField binding
    private SimpleStringProperty exam;  // Store as String for TextField binding
    private SimpleStringProperty total;
    private SimpleStringProperty grade;

    // Formatter for displaying whole numbers
    private static final DecimalFormat WHOLE_NUMBER_FORMAT = new DecimalFormat("#");
    private static final DecimalFormat DECIMAL_FORMAT = new DecimalFormat("#.##");

    public ResultRow() {
        this.resultId = new SimpleIntegerProperty(0);
        this.studentId = new SimpleStringProperty("");
        this.studentName = new SimpleStringProperty("");
        this.subjectId = new SimpleIntegerProperty(0);
        this.subjectName = new SimpleStringProperty("");
        this.classId = new SimpleIntegerProperty(0);
        this.termId = new SimpleIntegerProperty(0);
        this.sessionId = new SimpleIntegerProperty(0);
        this.test = new SimpleStringProperty("0");    // Initialize with default value
        this.ca = new SimpleStringProperty("0");      // Initialize with default value
        this.exam = new SimpleStringProperty("0");    // Initialize with default value
        this.total = new SimpleStringProperty("0");   // Initialize with default value
        this.grade = new SimpleStringProperty("F");   // Initialize with default grade
    }

    // Getters and Setters (unchanged)
    public int getResultId() { return resultId.get(); }
    public void setResultId(int resultId) { this.resultId.set(resultId); }
    public SimpleIntegerProperty resultIdProperty() { return resultId; }

    public String getStudentId() { return studentId.get(); }
    public void setStudentId(String studentId) { this.studentId.set(studentId); }
    public SimpleStringProperty studentIdProperty() { return studentId; }

    public String getStudentName() { return studentName.get(); }
    public void setStudentName(String studentName) { this.studentName.set(studentName); }
    public SimpleStringProperty studentNameProperty() { return studentName; }

    public int getSubjectId() { return subjectId.get(); }
    public void setSubjectId(int subjectId) { this.subjectId.set(subjectId); }
    public SimpleIntegerProperty subjectIdProperty() { return subjectId; }

    public String getSubjectName() { return subjectName.get(); }
    public void setSubjectName(String subjectName) { this.subjectName.set(subjectName); }
    public SimpleStringProperty subjectNameProperty() { return subjectName; }

    public int getClassId() { return classId.get(); }
    public void setClassId(int classId) { this.classId.set(classId); }
    public SimpleIntegerProperty classIdProperty() { return classId; }

    public int getTermId() { return termId.get(); }
    public void setTermId(int termId) { this.termId.set(termId); }
    public SimpleIntegerProperty termIdProperty() { return termId; }

    public int getSessionId() { return sessionId.get(); }
    public void setSessionId(int sessionId) { this.sessionId.set(sessionId); }
    public SimpleIntegerProperty sessionIdProperty() { return sessionId; }

    // Test field - stored as String for TextField binding
    public String getTest() { return test.get(); }
    public void setTest(String test) { this.test.set(test); }
    public SimpleStringProperty testProperty() { return test; }

    // CA field - stored as String for TextField binding
    public String getCa() { return ca.get(); }
    public void setCa(String ca) { this.ca.set(ca); }
    public SimpleStringProperty caProperty() { return ca; }

    // Exam field - stored as String for TextField binding
    public String getExam() { return exam.get(); }
    public void setExam(String exam) { this.exam.set(exam); }
    public SimpleStringProperty examProperty() { return exam; }

    // Total field - calculated from test + ca + exam
    public String getTotal() { return total.get(); }
    public void setTotal(String total) { this.total.set(total); }
    public SimpleStringProperty totalProperty() { return total; }

    // Grade field - calculated from total
    public String getGrade() { return grade.get(); }
    public void setGrade(String grade) { this.grade.set(grade); }
    public SimpleStringProperty gradeProperty() { return grade; }

    // Utility methods for calculations with proper formatting
    public double calculateTotal() {
        try {
            double testValue = parseDouble(getTest());
            double caValue = parseDouble(getCa());
            double examValue = parseDouble(getExam());
            return testValue + caValue + examValue;
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    public String calculateGrade() {
        double total = calculateTotal();
        if (total >= 75) return "A";
        if (total >= 70) return "B";
        if (total >= 60) return "C";
        if (total >= 50) return "D";
        if (total >= 40) return "E";
        return "F";
    }

    // Update calculated fields with proper formatting
    public void updateCalculatedFields() {
        double totalValue = calculateTotal();
        // Format total with 2 decimal places for precision
        setTotal(DECIMAL_FORMAT.format(totalValue));
        setGrade(calculateGrade());
    }

    // Format input values to remove unnecessary decimals
    public void formatInputValues() {
        try {
            if (getTest() != null && !getTest().isEmpty()) {
                double testValue = parseDouble(getTest());
                setTest(WHOLE_NUMBER_FORMAT.format(testValue));
            }
            if (getCa() != null && !getCa().isEmpty()) {
                double caValue = parseDouble(getCa());
                setCa(WHOLE_NUMBER_FORMAT.format(caValue));
            }
            if (getExam() != null && !getExam().isEmpty()) {
                double examValue = parseDouble(getExam());
                setExam(WHOLE_NUMBER_FORMAT.format(examValue));
            }
        } catch (NumberFormatException e) {
            // Keep original values if parsing fails
        }
    }

    private double parseDouble(String value) throws NumberFormatException {
        if (value == null || value.trim().isEmpty()) {
            return 0.0;
        }
        return Double.parseDouble(value.trim());
    }

    @Override
    public String toString() {
        return "ResultRow{" +
                "studentName='" + studentName.get() + '\'' +
                ", subjectName='" + subjectName.get() + '\'' +
                ", test=" + test.get() +
                ", ca=" + ca.get() +
                ", exam=" + exam.get() +
                ", total=" + total.get() +
                ", grade='" + grade.get() + '\'' +
                '}';
    }
}

/*
package com.college.collegemanagementsystem.model;

import javafx.beans.property.*;
import javafx.scene.control.TextField;

public class ResultRow {
    private SimpleIntegerProperty resultId;
    private SimpleStringProperty studentId;
    private SimpleStringProperty studentName;
    private SimpleIntegerProperty subjectId;
    private SimpleStringProperty subjectName;
    private SimpleIntegerProperty classId;
    private SimpleIntegerProperty termId;
    private SimpleIntegerProperty sessionId;
    private SimpleStringProperty test;  // Store as String for TextField binding
    private SimpleStringProperty ca;    // Store as String for TextField binding
    private SimpleStringProperty exam;  // Store as String for TextField binding
    private SimpleStringProperty total;
    private SimpleStringProperty grade;

    public ResultRow() {
        this.resultId = new SimpleIntegerProperty(0);
        this.studentId = new SimpleStringProperty("");
        this.studentName = new SimpleStringProperty("");
        this.subjectId = new SimpleIntegerProperty(0);
        this.subjectName = new SimpleStringProperty("");
        this.classId = new SimpleIntegerProperty(0);
        this.termId = new SimpleIntegerProperty(0);
        this.sessionId = new SimpleIntegerProperty(0);
        this.test = new SimpleStringProperty("0");    // Initialize with default value
        this.ca = new SimpleStringProperty("0");      // Initialize with default value
        this.exam = new SimpleStringProperty("0");    // Initialize with default value
        this.total = new SimpleStringProperty("0");   // Initialize with default value
        this.grade = new SimpleStringProperty("F");   // Initialize with default grade
    }

    // Getters and Setters
    public int getResultId() { return resultId.get(); }
    public void setResultId(int resultId) { this.resultId.set(resultId); }
    public SimpleIntegerProperty resultIdProperty() { return resultId; }

    public String getStudentId() { return studentId.get(); }
    public void setStudentId(String studentId) { this.studentId.set(studentId); }
    public SimpleStringProperty studentIdProperty() { return studentId; }

    public String getStudentName() { return studentName.get(); }
    public void setStudentName(String studentName) { this.studentName.set(studentName); }
    public SimpleStringProperty studentNameProperty() { return studentName; }

    public int getSubjectId() { return subjectId.get(); }
    public void setSubjectId(int subjectId) { this.subjectId.set(subjectId); }
    public SimpleIntegerProperty subjectIdProperty() { return subjectId; }

    public String getSubjectName() { return subjectName.get(); }
    public void setSubjectName(String subjectName) { this.subjectName.set(subjectName); }
    public SimpleStringProperty subjectNameProperty() { return subjectName; }

    public int getClassId() { return classId.get(); }
    public void setClassId(int classId) { this.classId.set(classId); }
    public SimpleIntegerProperty classIdProperty() { return classId; }

    public int getTermId() { return termId.get(); }
    public void setTermId(int termId) { this.termId.set(termId); }
    public SimpleIntegerProperty termIdProperty() { return termId; }

    public int getSessionId() { return sessionId.get(); }
    public void setSessionId(int sessionId) { this.sessionId.set(sessionId); }
    public SimpleIntegerProperty sessionIdProperty() { return sessionId; }

    // Test field - stored as String for TextField binding
    public String getTest() { return test.get(); }
    public void setTest(String test) { this.test.set(test); }
    public SimpleStringProperty testProperty() { return test; }

    // CA field - stored as String for TextField binding
    public String getCa() { return ca.get(); }
    public void setCa(String ca) { this.ca.set(ca); }
    public SimpleStringProperty caProperty() { return ca; }

    // Exam field - stored as String for TextField binding
    public String getExam() { return exam.get(); }
    public void setExam(String exam) { this.exam.set(exam); }
    public SimpleStringProperty examProperty() { return exam; }

    // Total field - calculated from test + ca + exam
    public String getTotal() { return total.get(); }
    public void setTotal(String total) { this.total.set(total); }
    public SimpleStringProperty totalProperty() { return total; }

    // Grade field - calculated from total
    public String getGrade() { return grade.get(); }
    public void setGrade(String grade) { this.grade.set(grade); }
    public SimpleStringProperty gradeProperty() { return grade; }

    // Utility methods for calculations
    public double calculateTotal() {
        try {
            double testValue = Double.parseDouble(getTest());
            double caValue = Double.parseDouble(getCa());
            double examValue = Double.parseDouble(getExam());
            return testValue + caValue + examValue;
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    public String calculateGrade() {
        double total = calculateTotal();
        if (total >= 75) return "A";
        if (total >= 70) return "B";
        if (total >= 60) return "C";
        if (total >= 50) return "D";
        if (total >= 40) return "E";
        return "F";
    }

    // Update calculated fields
    public void updateCalculatedFields() {
        double totalValue = calculateTotal();
        setTotal(String.format("%.1f", totalValue));
        setGrade(calculateGrade());
    }

    @Override
    public String toString() {
        return "ResultRow{" +
                "studentName='" + studentName.get() + '\'' +
                ", subjectName='" + subjectName.get() + '\'' +
                ", test=" + test.get() +
                ", ca=" + ca.get() +
                ", exam=" + exam.get() +
                ", total=" + total.get() +
                ", grade='" + grade.get() + '\'' +
                '}';
    }
}*/
