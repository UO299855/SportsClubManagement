package clubmanagement.model.service.leave_request;

import clubmanagement.model.entity.LeaveRequest;
import clubmanagement.model.entity.LeaveStatus;
import clubmanagement.model.entity.LeaveType;

import java.time.LocalDate;
import java.util.List;

public interface LeaveRequestService {

    CreateLeaveRequestResult createRequest(
            int employeeId,
            LocalDate startDate,
            LocalDate endDate,
            LeaveType type
    );

    List<LeaveRequest> findByEmployeeId(int employeeId);

    void updateStatus(int requestId, LeaveStatus status);

    List<LeaveRequest> findPendingByTeamId(int teamId);

    List<LeaveRequest> findAllPending();
}