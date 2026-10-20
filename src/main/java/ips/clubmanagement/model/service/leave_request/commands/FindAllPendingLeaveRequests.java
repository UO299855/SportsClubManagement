
package ips.clubmanagement.model.service.leave_request.commands;

import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.db.tdg.LeaveRequestGateway;
import ips.clubmanagement.db.tdg.LeaveRequestGateway.LeaveRequestDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.LeaveRequest;
import ips.clubmanagement.model.entity.creation.EmployeeBuilder;
import ips.clubmanagement.model.entity.creation.LeaveRequestCreator;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FindAllPendingLeaveRequests implements Command<List<LeaveRequest>> {

    private final LeaveRequestGateway leaveRequestGateway = Factories.persistence.createLeaveRequestGateway();
    private final EmployeeGateway employeeGateway = Factories.persistence.createEmployeeGateway();

    @Override
    public List<LeaveRequest> execute(Connection conn) {
        List<LeaveRequestDto> dtos = leaveRequestGateway.findAllPending(conn);
        return createRequests(dtos, conn);
    }

    private List<LeaveRequest> createRequests(List<LeaveRequestDto> dtos, Connection conn) {
        List<LeaveRequest> requests = new ArrayList<>();
        for (LeaveRequestDto dto : dtos) {
            Employee employee = findEmployee(dto.employeeId(), conn);
            requests.add(
                    LeaveRequestCreator.createLeaveRequest(dto, employee));
        }
        return requests;
    }

    private Employee findEmployee(Integer employeeId, Connection conn) {
        if (employeeId == null) {
            return null;
        }
        Optional<EmployeeDto> dto = employeeGateway.findById(employeeId, conn);
        return dto.map(EmployeeBuilder::createEmployee).orElse(null);
    }
}
