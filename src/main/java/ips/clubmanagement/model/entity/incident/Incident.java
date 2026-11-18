package ips.clubmanagement.model.entity.incident;

import java.time.LocalDateTime;
import java.util.List;

public record Incident(
  int id,
  LocalDateTime createdAt,
  IncidentType type,
  List<Comment> comments,
  List<Change> changes
) {
    public record Comment(
            String content,
            Integer employeeId,
            LocalDateTime commentedAt
    )
    {}

    public record Change(
            IncidentChangeType changeType,
            int authorId,
            String oldValue,
            String newValue,
            LocalDateTime changedAt
    ){}
}