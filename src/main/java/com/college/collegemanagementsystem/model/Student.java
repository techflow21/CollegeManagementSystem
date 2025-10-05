package com.college.collegemanagementsystem.model;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class Student {
    private SimpleIntegerProperty id;
    private SimpleStringProperty studentId;
    private SimpleStringProperty firstName;
    private SimpleStringProperty lastName;
    private SimpleObjectProperty<LocalDate> dateOfBirth;
    private SimpleStringProperty gender;
    private SimpleStringProperty address;
    private SimpleStringProperty phone;
    private SimpleStringProperty email;
    private SimpleIntegerProperty classId;
    private SimpleStringProperty className;
    private SimpleObjectProperty<LocalDateTime> createdAt;
    private SimpleStringProperty imagePath; // New property for image path

    public Student() {
        this.id = new SimpleIntegerProperty();
        this.studentId = new SimpleStringProperty();
        this.firstName = new SimpleStringProperty();
        this.lastName = new SimpleStringProperty();
        this.dateOfBirth = new SimpleObjectProperty<>();
        this.gender = new SimpleStringProperty();
        this.address = new SimpleStringProperty();
        this.phone = new SimpleStringProperty();
        this.email = new SimpleStringProperty();
        this.classId = new SimpleIntegerProperty();
        this.className = new SimpleStringProperty();
        this.createdAt = new SimpleObjectProperty<>();
        this.imagePath = new SimpleStringProperty(); // Initialize image path
    }

    // Getters and Setters
    public int getId() { return id.get(); }
    public void setId(int id) { this.id.set(id); }
    public SimpleIntegerProperty idProperty() { return id; }

    public String getStudentId() { return studentId.get(); }
    public void setStudentId(String studentId) { this.studentId.set(studentId); }
    public SimpleStringProperty studentIdProperty() { return studentId; }

    public String getFirstName() { return firstName.get(); }
    public void setFirstName(String firstName) { this.firstName.set(firstName); }
    public SimpleStringProperty firstNameProperty() { return firstName; }

    public String getLastName() { return lastName.get(); }
    public void setLastName(String lastName) { this.lastName.set(lastName); }
    public SimpleStringProperty lastNameProperty() { return lastName; }

    public LocalDate getDateOfBirth() { return dateOfBirth.get(); }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth.set(dateOfBirth); }
    public SimpleObjectProperty<LocalDate> dateOfBirthProperty() { return dateOfBirth; }

    public String getGender() { return gender.get(); }
    public void setGender(String gender) { this.gender.set(gender); }
    public SimpleStringProperty genderProperty() { return gender; }

    public String getAddress() { return address.get(); }
    public void setAddress(String address) { this.address.set(address); }
    public SimpleStringProperty addressProperty() { return address; }

    public String getPhone() { return phone.get(); }
    public void setPhone(String phone) { this.phone.set(phone); }
    public SimpleStringProperty phoneProperty() { return phone; }

    public String getEmail() { return email.get(); }
    public void setEmail(String email) { this.email.set(email); }
    public SimpleStringProperty emailProperty() { return email; }

    public int getClassId() { return classId.get(); }
    public void setClassId(int classId) { this.classId.set(classId); }
    public SimpleIntegerProperty classIdProperty() { return classId; }

    public String getClassName() { return className.get(); }
    public void setClassName(String className) { this.className.set(className); }
    public SimpleStringProperty classNameProperty() { return className; }

    // LocalDateTime getter and setter for createdAt
    public LocalDateTime getCreatedAt() { return createdAt.get(); }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt.set(createdAt); }
    public SimpleObjectProperty<LocalDateTime> createdAtProperty() { return createdAt; }

    // Helper method to get formatted date string for display
    public String getFormattedCreatedAt() {
        LocalDateTime created = createdAt.get();
        if (created != null) {
            return created.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        }
        return "";
    }

    // Helper method to set createdAt from database string
    public void setCreatedAtFromString(String createdAtStr) {
        if (createdAtStr == null || createdAtStr.trim().isEmpty()) {
            this.createdAt.set(null);
            return;
        }

        try {
            // Try different date formats that SQLite might return
            if (createdAtStr.contains(" ")) {
                // Format: "2023-12-01 14:30:45.123"
                this.createdAt.set(LocalDateTime.parse(createdAtStr, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")));
            } else {
                // Format: "2023-12-01"
                this.createdAt.set(LocalDateTime.parse(createdAtStr + " 00:00:00", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            }
        } catch (DateTimeParseException e) {
            try {
                // Fallback: try without milliseconds
                this.createdAt.set(LocalDateTime.parse(createdAtStr, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            } catch (DateTimeParseException e2) {
                // If all parsing fails, set to null
                this.createdAt.set(null);
            }
        }
    }

    // New getter and setter for imagePath
    public String getImagePath() { return imagePath.get(); }
    public void setImagePath(String imagePath) { this.imagePath.set(imagePath); }
    public SimpleStringProperty imagePathProperty() { return imagePath; }

    @Override
    public String toString() {
        return firstName.get() + " " + lastName.get();
    }
}