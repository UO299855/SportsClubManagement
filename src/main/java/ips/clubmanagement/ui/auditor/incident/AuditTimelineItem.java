package ips.clubmanagement.ui.auditor.incident;

import ips.clubmanagement.model.entity.incident.Incident;
import java.time.LocalDateTime;

public sealed interface AuditTimelineItem {
    LocalDateTime timestamp();

    record CommentEntry(Incident.Comment comment) implements AuditTimelineItem {
        @Override
        public LocalDateTime timestamp() {
            return comment.commentedAt();
        }
    }

    record ChangeEntry(Incident.Change change) implements AuditTimelineItem {
        @Override
        public LocalDateTime timestamp() {
            return change.changedAt();
        }
    }
}