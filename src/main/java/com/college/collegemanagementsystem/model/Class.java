package com.college.collegemanagementsystem.model;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;

public class Class {
    private SimpleIntegerProperty id;
    private SimpleStringProperty className;
    private SimpleStringProperty classCode;
    private SimpleIntegerProperty teacherId;
    private SimpleStringProperty teacherName;
    private SimpleStringProperty createdAt;

    public Class() {
        this.id = new SimpleIntegerProperty();
        this.className = new SimpleStringProperty();
        this.classCode = new SimpleStringProperty();
        this.teacherId = new SimpleIntegerProperty();
        this.teacherName = new SimpleStringProperty();
        this.createdAt = new SimpleStringProperty();
    }

    // Getters and Setters
    public int getId() { return id.get(); }
    public void setId(int id) { this.id.set(id); }
    public SimpleIntegerProperty idProperty() { return id; }

    public String getClassName() { return className.get(); }
    public void setClassName(String className) { this.className.set(className); }
    public SimpleStringProperty classNameProperty() { return className; }

    public String getClassCode() { return classCode.get(); }
    public void setClassCode(String classCode) { this.classCode.set(classCode); }
    public SimpleStringProperty classCodeProperty() { return classCode; }

    public int getTeacherId() { return teacherId.get(); }
    public void setTeacherId(int teacherId) { this.teacherId.set(teacherId); }
    public SimpleIntegerProperty teacherIdProperty() { return teacherId; }

    public String getTeacherName() { return teacherName.get(); }
    public void setTeacherName(String teacherName) { this.teacherName.set(teacherName); }
    public SimpleStringProperty teacherNameProperty() { return teacherName; }

    public String getCreatedAt() { return createdAt.get(); }
    public void setCreatedAt(String createdAt) { this.createdAt.set(createdAt); }
    public SimpleStringProperty createdAtProperty() { return createdAt; }

    @Override
    public String toString() {
        return className.get() + " (" + classCode.get() + ")";
    }
}