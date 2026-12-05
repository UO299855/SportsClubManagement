package clubmanagement.model.service.incident.commands;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.employee.EmployeeGateway;
import clubmanagement.db.tdg.incident.IncidentGateway;
import clubmanagement.db.tdg.incident.IncidentGateway.IncidentDto;
import clubmanagement.factory.Factories;
import clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.List;

public class FindIncidentsCreatedBy implements Command<List<IncidentDto>> {

    private final int employeeId;

    // Gateways
    private final EmployeeGateway employees =
            Factories.persistence.createEmployeeGateway();

    private final IncidentGateway incidents =
            Factories.persistence.createIncidentGateway();

    public FindIncidentsCreatedBy(int employeeId) {
        this.employeeId = employeeId;
    }

    @Override
    public List<IncidentDto> execute(Connection conn) throws PersistenceException {
        checkParams();

        if (!employees.existsActive(employeeId, conn)) {

            throw new IllegalArgumentException(
                    "Employee does not exist or is inactive"
            );
        }

        return incidents.findByCreator(employeeId, conn);
    }

    private void checkParams(){
        if (employeeId <= 0) {
            throw new IllegalArgumentException("Invalid employee id");
        }
    }
}
