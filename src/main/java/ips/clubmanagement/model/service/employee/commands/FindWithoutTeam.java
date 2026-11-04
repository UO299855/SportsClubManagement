package ips.clubmanagement.model.service.employee.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.List;

public class FindWithoutTeam implements Command<List<Employee>> {

    private final boolean leaveAdminsOut;

    public FindWithoutTeam(boolean leaveAdminsOut) {
        this.leaveAdminsOut = leaveAdminsOut;
    }

    @Override
    public List<Employee> execute(Connection conn) throws PersistenceException {
        var result = Factories.persistence.createEmployeeGateway()
                .findWithoutTeam(conn)
                .stream()
                .filter(dto -> !Role.TRAINER.name().equals(dto.role()))
                .map(EmployeeCreator::createWitoutTeam)
                .toList();
        if(leaveAdminsOut) {
            result = result.stream().filter(e -> e.getRole() != Role.ADMIN).toList();
        }
        return result;
    }

}
