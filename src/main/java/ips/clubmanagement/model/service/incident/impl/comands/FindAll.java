package ips.clubmanagement.model.service.incident.impl.comands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.incident.IncidentGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public class FindAll implements Command<List<IncidentGateway.IncidentRecord>> {
    private final static IncidentGateway incident = Factories.persistence.createIncidentGateway();

    public FindAll() {
    }

    @Override
    public List<IncidentGateway.IncidentRecord> execute(Connection conn) throws PersistenceException, BusinessException {
        return incident.findAll(conn);
    }
}
