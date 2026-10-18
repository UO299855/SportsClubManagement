
package ips.clubmanagement.model.service.leave_request.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.AppDbSetupException;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.db.tdg.LeaveRequestGateway.LeaveRequestDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.LeaveRequest;
import ips.clubmanagement.model.entity.creation.EmployeeBuilder;
import ips.clubmanagement.model.entity.creation.LeaveRequestCreator;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FindLeaveRequestsByEmployee {

    private final int employeeId;

    public FindLeaveRequestsByEmployee(int employeeId) {
        this.employeeId = employeeId;
    }

    public List<LeaveRequest> execute() {
        try (Connection conn = new AppDatabase().getConnection()) {
            List<LeaveRequestDto> dtos =
                    Factories.persistence.createLeaveRequestGateway()
                            .findByEmployeeId(employeeId, conn);

            return createRequests(dtos, conn);
        } catch (SQLException e) {
            throw new AppDbSetupException(e);
        } catch (PersistenceException e) {
            throw new BusinessException(e);
        }
    }

    private List<LeaveRequest> createRequests(
            List<LeaveRequestDto> dtos, Connection conn)
            throws PersistenceException {

        List<LeaveRequest> requests = new ArrayList<>();

        for (LeaveRequestDto dto : dtos) {
            Employee employee = findEmployee(dto.employeeId(), conn);
            requests.add(
                    LeaveRequestCreator.createLeaveRequest(dto, employee));
        }

        return requests;
    }

    private Employee findEmployee(Integer id, Connection conn)
            throws PersistenceException {

        if (id == null) {
            return null;
        }

        Optional<EmployeeDto> dto =
                Factories.persistence.createEmployeeGateway()
                        .findById(id, conn);

        return dto.map(EmployeeBuilder::createEmployee).orElse(null);
    }
}
