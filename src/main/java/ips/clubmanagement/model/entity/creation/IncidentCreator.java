package ips.clubmanagement.model.entity.creation;

import ips.clubmanagement.db.tdg.incident.IncidentCommentGateway.IncidentCommentDto;
import ips.clubmanagement.db.tdg.incident.IncidentGateway.*;
import ips.clubmanagement.db.tdg.incident.IncidentGateway.IncidentDto;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway.IncidentHistoryDto;
import ips.clubmanagement.model.entity.incident.Incident;
import ips.clubmanagement.model.entity.incident.Incident.Change;
import ips.clubmanagement.model.entity.incident.Incident.Comment;
import ips.clubmanagement.model.entity.incident.IncidentChangeType;
import ips.clubmanagement.model.entity.incident.IncidentType;

import java.util.List;
public class IncidentCreator {

    public static Incident createIncident(
           IncidentRecord dto,
           List<IncidentCommentDto> commentDtos,
           List<IncidentHistoryDto> changeDtos) {

        var comments = commentDtos
                .stream()
                .map(IncidentCreator::createComment)
                .toList();

        var changes = changeDtos
                .stream()
                .map(IncidentCreator::createChange)
                .toList();

        return new Incident(
                dto.id(),
                dto.createdAt().toLocalDateTime(),
                IncidentType.valueOf(dto.type()),
                comments,
                changes
        );
    }

    public static Comment createComment(IncidentCommentDto dto) {
        return new Comment(
            dto.content(),
            dto.authorId(),
            dto.createdAt().toLocalDateTime()
        );
    }

    public static Change createChange(IncidentHistoryDto dto) {
        var author = dto.authorId();
        return new Change(
            IncidentChangeType.valueOf(dto.changeType()),
            author != null ? author : -1,
            dto.previousValue(),
            dto.newValue(),
            dto.createdAt().toLocalDateTime()
        );
    }

}
