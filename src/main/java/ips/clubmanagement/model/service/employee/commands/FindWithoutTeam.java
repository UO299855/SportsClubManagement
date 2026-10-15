package ips.clubmanagement.model.service.employee.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.AppDbSetupException;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class FindWithoutTeam {

    public List<Employee> findWithoutTeam() {
        try (Connection conn = new AppDatabase().getConnection()) {
        return Factories.persistence.createEmployeeGateway()
                .findWithoutTeam(conn)
                .stream()
                .map(EmployeeCreator::createWitoutTeam)
                .toList();
        } catch (SQLException e) {
            throw new AppDbSetupException(e);
        } catch (PersistenceException e) {
            throw new BusinessException(e);
        }
    }

}
