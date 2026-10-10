package ips.clubmanagement.persistence.incidentcomment;

public interface IncidentCommentGateway {

    void add(
            int incidentId,
            int authorId,
            String content
    );
}