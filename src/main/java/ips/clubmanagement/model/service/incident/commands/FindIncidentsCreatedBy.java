package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.factory.Factories;

import java.util.List;

public class FindIncidentsCreatedBy {
    private final int employeeId;

    public FindIncidentsCreatedBy(int employeeId) {
        this.employeeId = employeeId;
    }

    public List<Object[]> execute() {
        if (!Factories.persistence.forEmployee().existsActive(employeeId)) {
            throw new IllegalArgumentException("Employee does not exist or is inactive");
        }
        return Factories.persistence.forIncident().findByCreator(employeeId);
    }
}
