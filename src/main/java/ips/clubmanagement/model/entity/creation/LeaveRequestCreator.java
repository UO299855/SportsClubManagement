
package ips.clubmanagement.model.entity.creation;

import ips.clubmanagement.db.tdg.leave_request.LeaveRequestGateway.LeaveRequestDto;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.LeaveRequest;
import ips.clubmanagement.model.entity.LeaveStatus;
import ips.clubmanagement.model.entity.LeaveType;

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
