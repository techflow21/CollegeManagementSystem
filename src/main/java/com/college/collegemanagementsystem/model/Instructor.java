package com.college.collegemanagementsystem.model;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Instructor {
    private SimpleIntegerProperty id;
    private SimpleStringProperty teacherId;
    private SimpleStringProperty firstName;
    private SimpleStringProperty lastName;
    private SimpleObjectProperty<LocalDate> dateOfBirth;
    private SimpleStringProperty gender;
    private SimpleStringProperty address;
    private SimpleStringProperty phone;
    private SimpleStringProperty email;
    private SimpleIntegerProperty subjectId;
    private SimpleStringProperty subjectName;
    private SimpleObjectProperty<LocalDateTime> createdAt;
    private SimpleStringProperty imagePath; // For image path storage

    public Instructor() {
        this.id = new SimpleIntegerProperty();
        this.teacherId = new SimpleStringProperty();
        this.firstName = new SimpleStringProperty();
        this.lastName = new SimpleStringProperty();
        this.dateOfBirth = new SimpleObjectProperty<>();
        this.gender = new SimpleStringProperty();
        this.address = new SimpleStringProperty();
        this.phone = new SimpleStringProperty();
        this.email = new SimpleStringProperty();
        this.subjectId = new SimpleIntegerProperty();
        this.subjectName = new SimpleStringProperty();
        this.createdAt = new SimpleObjectProperty<>();
        this.imagePath = new SimpleStringProperty(); // Initialize image path
    }

    // Getters and Setters
    public int getId() { return id.get(); }
    public void setId(int id) { this.id.set(id); }
    public SimpleIntegerProperty idProperty() { return id; }

    public String getTeacherId() { return teacherId.get(); }
    public void setTeacherId(String teacherId) { this.teacherId.set(teacherId); }
    public SimpleStringProperty teacherIdProperty() { return teacherId; }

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

    public int getSubjectId() { return subjectId.get(); }
    public void setSubjectId(int subjectId) { this.subjectId.set(subjectId); }
    public SimpleIntegerProperty subjectIdProperty() { return subjectId; }

    public String getSubjectName() { return subjectName.get(); }
    public void setSubjectName(String subjectName) { this.subjectName.set(subjectName); }
    public SimpleStringProperty subjectNameProperty() { return subjectName; }

    public LocalDateTime getCreatedAt() { return createdAt.get(); }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt.set(createdAt); }
    public SimpleObjectProperty<LocalDateTime> createdAtProperty() { return createdAt; }

    public String getImagePath() { return imagePath.get(); }
    public void setImagePath(String imagePath) { this.imagePath.set(imagePath); }
    public SimpleStringProperty imagePathProperty() { return imagePath; }

    @Override
    public String toString() {
        return firstName.get() + " " + lastName.get();
    }
}