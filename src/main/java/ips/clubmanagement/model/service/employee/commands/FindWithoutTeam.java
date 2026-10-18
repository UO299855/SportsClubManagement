package ips.clubmanagement.model.service.employee.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.AppDbSetupException;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class FindWithoutTeam {

    private final boolean leaveAdminsOut;

    public FindWithoutTeam(boolean leaveAdminsOut) {
        this.leaveAdminsOut = leaveAdminsOut;
    }

    public List<Employee> findWithoutTeam() {
        try (Connection conn = new AppDatabase().getConnection()) {
        var result = Factories.persistence.createEmployeeGateway()
                .findWithoutTeam(conn)
                .stream()
                .map(EmployeeCreator::createWitoutTeam)
                .toList();
        if(leaveAdminsOut) {
            result = result.stream().filter(e -> e.getRole() != Role.ADMIN).toList();
        }
        return result;
        } catch (SQLException e) {
            throw new AppDbSetupException(e);
        } catch (PersistenceException e) {
            throw new BusinessException(e);
        }
    }

}
