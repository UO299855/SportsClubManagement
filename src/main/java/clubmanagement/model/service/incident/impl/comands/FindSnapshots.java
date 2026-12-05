package clubmanagement.model.service.incident.impl.comands;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.incident.IncidentGateway;
import clubmanagement.factory.Factories;
import clubmanagement.model.BusinessException;
import clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public class FindSnapshots implements Command<List<IncidentGateway.IncidentSnapshotDto>> {
    private final LocalDate start;
    private final LocalDate end;
    private final static IncidentGateway incident = Factories.persistence.createIncidentGateway();

    public FindSnapshots(LocalDate start, LocalDate end) {
        this.start = start;
        this.end = end;
    }

    @Override
    public List<IncidentGateway.IncidentSnapshotDto> execute(Connection conn) throws PersistenceException, BusinessException {
        return incident.findSnapshotsInTimeInterval(this.start, this.end, conn);
    }
}
