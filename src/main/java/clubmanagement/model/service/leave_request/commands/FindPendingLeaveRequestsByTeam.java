
package clubmanagement.model.service.leave_request.commands;

import clubmanagement.db.tdg.employee.EmployeeGateway.EmployeeDto;
import clubmanagement.db.tdg.leave_request.LeaveRequestGateway;
import clubmanagement.db.tdg.leave_request.LeaveRequestGateway.LeaveRequestDto;
import clubmanagement.factory.Factories;
import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.LeaveRequest;
import clubmanagement.model.entity.creation.EmployeeBuilder;
import clubmanagement.model.entity.creation.LeaveRequestCreator;
import clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FindPendingLeaveRequestsByTeam implements Command<List<LeaveRequest>> {

    private final int teamId;
    private final LeaveRequestGateway leaveRequestGateway = Factories.persistence.createLeaveRequestGateway();

    public FindPendingLeaveRequestsByTeam(int teamId) {
        this.teamId = teamId;
    }

    @Override
    public List<LeaveRequest> execute(Connection conn) {
        List<LeaveRequestDto> dtos = leaveRequestGateway.findPendingByTeamId(teamId, conn);
        return createRequests(dtos, conn);
    }

    private List<LeaveRequest> createRequests(List<LeaveRequestDto> dtos, Connection conn) {
        List<LeaveRequest> requests = new ArrayList<>();
        for (LeaveRequestDto dto : dtos) {
            Employee employee = findEmployee(dto.employeeId(), conn);
            requests.add(LeaveRequestCreator.createLeaveRequest(dto, employee));
        }
        return requests;
    }

    private Employee findEmployee(Integer id, Connection conn) {
        if (id == null) {
            return null;
        }
        Optional<EmployeeDto> dto = Factories.persistence.createEmployeeGateway().findById(id, conn);
        return dto.map(EmployeeBuilder::createEmployee).orElse(null);
    }
}
