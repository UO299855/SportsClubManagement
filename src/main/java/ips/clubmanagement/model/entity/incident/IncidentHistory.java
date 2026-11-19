package ips.clubmanagement.model.entity.incident;

import ips.clubmanagement.model.entity.Employee;

import java.time.LocalDateTime;

public class IncidentHistory {

    private Integer id;
    private Employee author;
    private IncidentChangeType changeType;
    private String previousValue;
    private String newValue;
    private LocalDateTime createdAt;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Employee getAuthor() {
        return author;
    }

    public void setAuthor(Employee author) {
        this.author = author;
    }

    public IncidentChangeType getChangeType() {
        return changeType;
    }

    public void setChangeType(IncidentChangeType changeType) {
        this.changeType = changeType;
    }

    public String getPreviousValue() {
        return previousValue;
    }

    public void setPreviousValue(String previousValue) {
        this.previousValue = previousValue;
    }

    public String getNewValue() {
        return newValue;
    }

    public void setNewValue(String newValue) {
        this.newValue = newValue;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}