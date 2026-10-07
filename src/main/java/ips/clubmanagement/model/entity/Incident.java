package ips.clubmanagement.model.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Incident {

    private Integer id;

    private Facility facility;
    private Employee creator;
    private Employee assignee;

    private IncidentType type;
    private IncidentStatus status;

    private String description;
    private LocalDateTime createdAt;

    private List<IncidentComment> comments = new ArrayList<>();
    private List<IncidentHistory> history = new ArrayList<>();

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Facility getFacility() {
        return facility;
    }

    public void setFacility(Facility facility) {
        this.facility = facility;
    }

    public Employee getCreator() {
        return creator;
    }

    public void setCreator(Employee creator) {
        this.creator = creator;
    }

    public Employee getAssignee() {
        return assignee;
    }

    public void setAssignee(Employee assignee) {
        this.assignee = assignee;
    }

    public IncidentType getType() {
        return type;
    }

    public void setType(IncidentType type) {
        this.type = type;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public void setStatus(IncidentStatus status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<IncidentComment> getComments() {
        return comments;
    }

    public void setComments(List<IncidentComment> comments) {
        this.comments = comments;
    }

    public List<IncidentHistory> getHistory() {
        return history;
    }

    public void setHistory(List<IncidentHistory> history) {
        this.history = history;
    }
}