package ips.clubmanagement.model.service.leave_request;

import ips.clubmanagement.db.tdg.LeaveRequestGateway.LeaveRequestDto;
import ips.clubmanagement.model.entity.LeaveStatus;
import ips.clubmanagement.model.entity.LeaveType;

import java.time.LocalDate;
import java.util.List;

public interface LeaveRequestService {

    int createRequest(
            int employeeId,
            LocalDate startDate,
            LocalDate endDate,
            LeaveType type
    );

    List<LeaveRequestDto> findByEmployeeId(int employeeId);

    void updateStatus(int requestId, LeaveStatus status);
}