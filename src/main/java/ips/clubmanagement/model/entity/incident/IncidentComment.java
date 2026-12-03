package ips.clubmanagement.model.entity.incident;

import ips.clubmanagement.model.entity.Employee;

import java.time.LocalDateTime;
import java.util.Objects;

public class IncidentComment {

    private Integer id;
    private Employee author;
    private String content;
    private LocalDateTime createdAt;

    public IncidentComment() {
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

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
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
        IncidentComment other = (IncidentComment) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "IncidentComment{" +
                "id=" + id +
                ", content='" + content + "'" +
                ", createdAt=" + createdAt +
                "}";
    }
}
