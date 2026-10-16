package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.IncidentGateway;
import ips.clubmanagement.db.tdg.IncidentGateway.IncidentDto;
import ips.clubmanagement.factory.Factories;

import java.sql.Connection;
import java.util.List;

public class FindIncidentsAssignedTo {
    private final int employeeId;
    private final IncidentGateway incident = Factories.persistence.createIncidentGateway();
    private final EmployeeGateway employee = Factories.persistence.createEmployeeGateway();

    public FindIncidentsAssignedTo(int employeeId) {
        this.employeeId = employeeId;
    }

    public List<IncidentDto> execute(){
        try (Connection conn = new AppDatabase().getConnection()){
            if(!employee.existsActive(employeeId, conn)){
                throw new IllegalArgumentException("Employee does not exist or is inactive");
            }
            return incident.findByAssignee(employeeId, conn);

        } catch (Exception e){
            if(e instanceof RuntimeException runtime){
                throw runtime;
            }
            throw new RuntimeException(e);
        }
    }
}