package ips.clubmanagement.model.service.leave_request.commands;

import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.leave_request.LeaveRequestGateway;
import ips.clubmanagement.db.tdg.leave_request.LeaveRequestGateway.LeaveRequestDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.LeaveStatus;
import ips.clubmanagement.model.entity.LeaveType;

import java.sql.Connection;
import java.util.List;

public class RevalidateTeamLeaveRequests {

    private final int teamId;

    public RevalidateTeamLeaveRequests(int teamId) {
        this.teamId = teamId;
    }

    public void execute(Connection conn) {
        if (teamId <= 0) {
            throw new BusinessException(
                    "El identificador del equipo no es válido");
        }

        LeaveRequestGateway requests =
                Factories.persistence.createLeaveRequestGateway();

        EmployeeGateway employees =
                Factories.persistence.createEmployeeGateway();

        List<LeaveRequestDto> pendingRequests =
                requests.findPendingByTeamId(teamId, conn);

        for (LeaveRequestDto request : pendingRequests) {
            try {
                validateRequest(request, employees, requests, conn);
            } catch (BusinessException e) {
                requests.updateStatus(
                        request.id(),
                        LeaveStatus.REJECTED.name(),
                        conn);
            }
        }
    }

    private void validateRequest(
            LeaveRequestDto request,
            EmployeeGateway employees,
            LeaveRequestGateway requests,
            Connection conn) {

        List<LeaveRequestDto> overlappingRequests =
                requests.findOverlappingByEmployeeId(
                        request.employeeId(),
                        request.startDate(),
                        request.endDate(),
                        conn);

        if (!overlappingRequests.isEmpty()) {
            throw new BusinessException(
                    "La solicitud se solapa con una ausencia aprobada");
        }

        LeaveType type;

        try {
            type = LeaveType.valueOf(request.type());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new BusinessException(
                    "El tipo de solicitud no es válido");
        }

        LeaveRequestRules.validateAnnualBalance(
                request.employeeId(),
                request.startDate(),
                request.endDate(),
                type,
                conn);

        EmployeeGateway.EmployeeDto employee =
                employees.findById(request.employeeId(), conn)
                        .orElseThrow(() -> new BusinessException(
                                "No se ha encontrado el empleado"));

        if (employee.teamId() != null) {
            LeaveRequestRules.validateTeamCoverage(
                    request.employeeId(),
                    employee.teamId(),
                    request.startDate(),
                    request.endDate(),
                    conn);
        }
    }
}