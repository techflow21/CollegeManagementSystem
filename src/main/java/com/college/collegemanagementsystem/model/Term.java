package com.college.collegemanagementsystem.model;

import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;

import java.time.LocalDate;

public class Term {
    private SimpleIntegerProperty id;
    private SimpleStringProperty termName;
    private SimpleIntegerProperty sessionId;
    private SimpleStringProperty sessionName;
    private SimpleObjectProperty<LocalDate> startDate;
    private SimpleObjectProperty<LocalDate> endDate;
    private SimpleBooleanProperty isActive;
    private SimpleStringProperty createdAt;

    public Term() {
        this.id = new SimpleIntegerProperty();
        this.termName = new SimpleStringProperty();
        this.sessionId = new SimpleIntegerProperty();
        this.sessionName = new SimpleStringProperty();
        this.startDate = new SimpleObjectProperty<>();
        this.endDate = new SimpleObjectProperty<>();
        this.isActive = new SimpleBooleanProperty(false);
        this.createdAt = new SimpleStringProperty();
    }

    // Getters and Setters
    public int getId() { return id.get(); }
    public void setId(int id) { this.id.set(id); }
    public SimpleIntegerProperty idProperty() { return id; }

    public String getTermName() { return termName.get(); }
    public void setTermName(String termName) { this.termName.set(termName); }
    public SimpleStringProperty termNameProperty() { return termName; }

    public int getSessionId() { return sessionId.get(); }
    public void setSessionId(int sessionId) { this.sessionId.set(sessionId); }
    public SimpleIntegerProperty sessionIdProperty() { return sessionId; }

    public String getSessionName() { return sessionName.get(); }
    public void setSessionName(String sessionName) { this.sessionName.set(sessionName); }
    public SimpleStringProperty sessionNameProperty() { return sessionName; }

    public LocalDate getStartDate() { return startDate.get(); }
    public void setStartDate(LocalDate startDate) { this.startDate.set(startDate); }
    public SimpleObjectProperty<LocalDate> startDateProperty() { return startDate; }

    public LocalDate getEndDate() { return endDate.get(); }
    public void setEndDate(LocalDate endDate) { this.endDate.set(endDate); }
    public SimpleObjectProperty<LocalDate> endDateProperty() { return endDate; }

    public boolean isActive() { return isActive.get(); }
    public void setActive(boolean active) { this.isActive.set(active); }
    public SimpleBooleanProperty activeProperty() { return isActive; }

    public String getCreatedAt() { return createdAt.get(); }
    public void setCreatedAt(String createdAt) { this.createdAt.set(createdAt); }
    public SimpleStringProperty createdAtProperty() { return createdAt; }

    @Override
    public String toString() {
        return termName.get() + " - " + sessionName.get() + (isActive.get() ? " (Active)" : "");
    }
}
