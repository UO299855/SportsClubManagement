
package clubmanagement.model.entity.creation;

import clubmanagement.db.tdg.leave_request.LeaveRequestGateway.LeaveRequestDto;
import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.LeaveRequest;
import clubmanagement.model.entity.LeaveStatus;
import clubmanagement.model.entity.LeaveType;

public class LeaveRequestCreator {

    public static LeaveRequest createLeaveRequest(LeaveRequestDto dto) {
        return createWithoutEmployee(dto);
    }

    public static LeaveRequest createLeaveRequest(
            LeaveRequestDto dto, Employee employee) {
        LeaveRequest leaveRequest = createWithoutEmployee(dto);
        leaveRequest.setEmployee(employee);
        return leaveRequest;
    }

    public static LeaveRequest createWithoutEmployee(LeaveRequestDto dto) {
        if (dto == null) {
            throw new IllegalArgumentException();
        }

        LeaveRequest request = new LeaveRequest();
        request.setId(dto.id());
        request.setStartDate(dto.startDate());
        request.setEndDate(dto.endDate());
        request.setType(LeaveType.valueOf(dto.type()));
        request.setStatus(LeaveStatus.valueOf(dto.status()));
        return request;
    }
}
