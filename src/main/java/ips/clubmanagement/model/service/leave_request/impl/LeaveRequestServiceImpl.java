
package ips.clubmanagement.model.service.leave_request.impl;

import ips.clubmanagement.model.entity.LeaveRequest;
import ips.clubmanagement.model.entity.LeaveStatus;
import ips.clubmanagement.model.entity.LeaveType;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.leave_request.CreateLeaveRequestResult;
import ips.clubmanagement.model.service.leave_request.LeaveRequestService;
import ips.clubmanagement.model.service.leave_request.commands.CreateLeaveRequest;
import ips.clubmanagement.model.service.leave_request.commands.FindAllPendingLeaveRequests;
import ips.clubmanagement.model.service.leave_request.commands.FindLeaveRequestsByEmployee;
import ips.clubmanagement.model.service.leave_request.commands.FindPendingLeaveRequestsByTeam;
import ips.clubmanagement.model.service.leave_request.commands.UpdateLeaveRequestStatus;

import java.time.LocalDate;
import java.util.List;

public class LeaveRequestServiceImpl implements LeaveRequestService {

    @Override
    public CreateLeaveRequestResult createRequest(int employeeId, LocalDate startDate, LocalDate endDate, LeaveType type) {
        return CommandExecutor.execute(new CreateLeaveRequest(employeeId, startDate, endDate, type));
    }

    @Override
    public List<LeaveRequest> findByEmployeeId(int employeeId) {
        return CommandExecutor.execute(new FindLeaveRequestsByEmployee(employeeId));
    }

    @Override
    public void updateStatus(int requestId, LeaveStatus status) {
        CommandExecutor.execute(new UpdateLeaveRequestStatus(requestId, status));
    }

    @Override
    public List<LeaveRequest> findPendingByTeamId(int teamId) {
        return CommandExecutor.execute(new FindPendingLeaveRequestsByTeam(teamId));
    }

    @Override
    public List<LeaveRequest> findAllPending() {
        return CommandExecutor.execute(new FindAllPendingLeaveRequests());
    }
}
