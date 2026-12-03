package ips.clubmanagement.model.service.incident.impl.comands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.incident.IncidentCommentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.creation.IncidentCreator;
import ips.clubmanagement.model.entity.incident.Incident;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class FindDuring implements Command<List<Incident>> {
    private final IncidentGateway incidentGateway = Factories.persistence.createIncidentGateway();
    private final IncidentCommentGateway commentGateway = Factories.persistence.createIncidentCommentGateway();
    private final IncidentHistoryGateway historyGateway = Factories.persistence.createIncidentHistoryGateway();

    private final LocalDate start;
    private final LocalDate end;

    public FindDuring(LocalDate start, LocalDate end) {
        this.start = start;
        this.end = end;
    }

    @Override
    public List<Incident> execute(Connection conn) throws PersistenceException, BusinessException {
        List<Incident> incidentList = new ArrayList<>();
        var incidentDtos = incidentGateway.findDuring(start, end, conn);
        for(var dto : incidentDtos) {
            var dtoComments = commentGateway.findIncidentId(dto.id(), conn);
            var dtoChanges = historyGateway.findByIncidentId(dto.id(), conn);
            incidentList.add(IncidentCreator.createIncident(dto, dtoComments, dtoChanges));
        }
        return incidentList;
    }
}
