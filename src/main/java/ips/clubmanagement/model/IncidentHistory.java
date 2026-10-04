package ips.clubmanagement.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class IncidentHistory {

    private Integer id;
    private Employee author;
    private String action;
    private LocalDateTime createdAt;

    public IncidentHistory() {
    }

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

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        IncidentHistory other = (IncidentHistory) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "IncidentHistory{" +
                "id=" + id +
                ", action='" + action + "'" +
                ", createdAt=" + createdAt +
                "}";
    }
}
