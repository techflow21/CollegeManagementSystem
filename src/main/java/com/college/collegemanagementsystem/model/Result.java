package com.college.collegemanagementsystem.model;

import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;

public class Result {
    private SimpleIntegerProperty id;
    private SimpleIntegerProperty studentId;
    private SimpleStringProperty studentName;
    private SimpleIntegerProperty subjectId;
    private SimpleStringProperty subjectName;
    private SimpleIntegerProperty termId;
    private SimpleStringProperty termName;
    private SimpleIntegerProperty sessionId;
    private SimpleStringProperty sessionName;
    private SimpleIntegerProperty classId;
    private SimpleStringProperty className;
    private SimpleDoubleProperty marksObtained;
    private SimpleDoubleProperty totalMarks;
    private SimpleStringProperty grade;
    private SimpleStringProperty createdAt;

    public Result() {
        this.id = new SimpleIntegerProperty();
        this.studentId = new SimpleIntegerProperty();
        this.studentName = new SimpleStringProperty();
        this.subjectId = new SimpleIntegerProperty();
        this.subjectName = new SimpleStringProperty();
        this.termId = new SimpleIntegerProperty();
        this.termName = new SimpleStringProperty();
        this.sessionId = new SimpleIntegerProperty();
        this.sessionName = new SimpleStringProperty();
        this.classId = new SimpleIntegerProperty();
        this.className = new SimpleStringProperty();
        this.marksObtained = new SimpleDoubleProperty();
        this.totalMarks = new SimpleDoubleProperty(100.0);
        this.grade = new SimpleStringProperty();
        this.createdAt = new SimpleStringProperty();
    }

    // Getters and Setters
    public int getId() { return id.get(); }
    public void setId(int id) { this.id.set(id); }
    public SimpleIntegerProperty idProperty() { return id; }

    public int getStudentId() { return studentId.get(); }
    public void setStudentId(int studentId) { this.studentId.set(studentId); }
    public SimpleIntegerProperty studentIdProperty() { return studentId; }

    public String getStudentName() { return studentName.get(); }
    public void setStudentName(String studentName) { this.studentName.set(studentName); }
    public SimpleStringProperty studentNameProperty() { return studentName; }

    public int getSubjectId() { return subjectId.get(); }
    public void setSubjectId(int subjectId) { this.subjectId.set(subjectId); }
    public SimpleIntegerProperty subjectIdProperty() { return subjectId; }

    public String getSubjectName() { return subjectName.get(); }
    public void setSubjectName(String subjectName) { this.subjectName.set(subjectName); }
    public SimpleStringProperty subjectNameProperty() { return subjectName; }

    public int getTermId() { return termId.get(); }
    public void setTermId(int termId) { this.termId.set(termId); }
    public SimpleIntegerProperty termIdProperty() { return termId; }

    public String getTermName() { return termName.get(); }
    public void setTermName(String termName) { this.termName.set(termName); }
    public SimpleStringProperty termNameProperty() { return termName; }

    public int getSessionId() { return sessionId.get(); }
    public void setSessionId(int sessionId) { this.sessionId.set(sessionId); }
    public SimpleIntegerProperty sessionIdProperty() { return sessionId; }

    public String getSessionName() { return sessionName.get(); }
    public void setSessionName(String sessionName) { this.sessionName.set(sessionName); }
    public SimpleStringProperty sessionNameProperty() { return sessionName; }

    public int getClassId() { return classId.get(); }
    public void setClassId(int classId) { this.classId.set(classId); }
    public SimpleIntegerProperty classIdProperty() { return classId; }

    public String getClassName() { return className.get(); }
    public void setClassName(String className) { this.className.set(className); }
    public SimpleStringProperty classNameProperty() { return className; }

    public double getMarksObtained() { return marksObtained.get(); }
    public void setMarksObtained(double marksObtained) { this.marksObtained.set(marksObtained); }
    public SimpleDoubleProperty marksObtainedProperty() { return marksObtained; }

    public double getTotalMarks() { return totalMarks.get(); }
    public void setTotalMarks(double totalMarks) { this.totalMarks.set(totalMarks); }
    public SimpleDoubleProperty totalMarksProperty() { return totalMarks; }

    public String getGrade() { return grade.get(); }
    public void setGrade(String grade) { this.grade.set(grade); }
    public SimpleStringProperty gradeProperty() { return grade; }

    public String getCreatedAt() { return createdAt.get(); }
    public void setCreatedAt(String createdAt) { this.createdAt.set(createdAt); }
    public SimpleStringProperty createdAtProperty() { return createdAt; }

    // Calculated properties
    public double getPercentage() {
        if (totalMarks.get() > 0) {
            return (marksObtained.get() / totalMarks.get()) * 100;
        }
        return 0.0;
    }

    @Override
    public String toString() {
        return studentName.get() + " - " + subjectName.get() + ": " + marksObtained.get() + "/" + totalMarks.get();
    }
}