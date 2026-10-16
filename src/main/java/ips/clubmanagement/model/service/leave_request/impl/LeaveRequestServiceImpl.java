package ips.clubmanagement.model.service.leave_request.impl;

import ips.clubmanagement.db.tdg.LeaveRequestGateway.LeaveRequestDto;
import ips.clubmanagement.model.entity.LeaveStatus;
import ips.clubmanagement.model.entity.LeaveType;
import ips.clubmanagement.model.service.leave_request.LeaveRequestService;
import ips.clubmanagement.model.service.leave_request.commands.CreateLeaveRequest;
import ips.clubmanagement.model.service.leave_request.commands.FindLeaveRequestsByEmployee;
import ips.clubmanagement.model.service.leave_request.commands.UpdateLeaveRequestStatus;

import java.time.LocalDate;
import java.util.List;

public class LeaveRequestServiceImpl implements LeaveRequestService {

    @Override
    public int createRequest(
            int employeeId,
            LocalDate startDate,
            LocalDate endDate,
            LeaveType type
    ) {
        return new CreateLeaveRequest(
                employeeId,
                startDate,
                endDate,
                type
        ).execute();
    }

    @Override
    public List<LeaveRequestDto> findByEmployeeId(int employeeId) {
        return new FindLeaveRequestsByEmployee(employeeId).execute();
    }

    @Override
    public void updateStatus(int requestId, LeaveStatus status) {
        new UpdateLeaveRequestStatus(requestId, status).execute();
    }
}