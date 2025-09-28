package com.college.collegemanagementsystem.model;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;

public class Subject {
    private SimpleIntegerProperty id;
    private SimpleStringProperty subjectCode;
    private SimpleStringProperty subjectName;
    private SimpleStringProperty description;
    private SimpleIntegerProperty creditHours;
    private SimpleStringProperty createdAt;

    public Subject() {
        this.id = new SimpleIntegerProperty();
        this.subjectCode = new SimpleStringProperty();
        this.subjectName = new SimpleStringProperty();
        this.description = new SimpleStringProperty();
        this.creditHours = new SimpleIntegerProperty(3);
        this.createdAt = new SimpleStringProperty();
    }

    // Getters and Setters
    public int getId() { return id.get(); }
    public void setId(int id) { this.id.set(id); }
    public SimpleIntegerProperty idProperty() { return id; }

    public String getSubjectCode() { return subjectCode.get(); }
    public void setSubjectCode(String subjectCode) { this.subjectCode.set(subjectCode); }
    public SimpleStringProperty subjectCodeProperty() { return subjectCode; }

    public String getSubjectName() { return subjectName.get(); }
    public void setSubjectName(String subjectName) { this.subjectName.set(subjectName); }
    public SimpleStringProperty subjectNameProperty() { return subjectName; }

    public String getDescription() { return description.get(); }
    public void setDescription(String description) { this.description.set(description); }
    public SimpleStringProperty descriptionProperty() { return description; }

    public int getCreditHours() { return creditHours.get(); }
    public void setCreditHours(int creditHours) { this.creditHours.set(creditHours); }
    public SimpleIntegerProperty creditHoursProperty() { return creditHours; }

    public String getCreatedAt() { return createdAt.get(); }
    public void setCreatedAt(String createdAt) { this.createdAt.set(createdAt); }
    public SimpleStringProperty createdAtProperty() { return createdAt; }

    @Override
    public String toString() {
        return subjectName.get() + " (" + subjectCode.get() + ")";
    }
}
