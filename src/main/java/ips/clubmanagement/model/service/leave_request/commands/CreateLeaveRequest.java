package ips.clubmanagement.model.service.leave_request.commands;

import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.LeaveRequestGateway;
import ips.clubmanagement.db.tdg.LeaveRequestGateway.LeaveRequestDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.LeaveStatus;
import ips.clubmanagement.model.entity.LeaveType;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public class CreateLeaveRequest implements Command<Integer> {

    private final int employeeId;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final LeaveType type;

    private final EmployeeGateway employees =
            Factories.persistence.createEmployeeGateway();

    private final LeaveRequestGateway requests =
            Factories.persistence.createLeaveRequestGateway();

    private static void checkParams(
            int employeeId,
            LocalDate startDate,
            LocalDate endDate,
            LeaveType type) {

        if (employeeId <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del empleado no es válido");
        }
        if (startDate == null) {
            throw new IllegalArgumentException(
                    "La fecha de inicio es obligatoria");
        }
        if (endDate == null) {
            throw new IllegalArgumentException(
                    "La fecha de fin es obligatoria");
        }
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException(
                    "La fecha de fin no puede ser anterior a la fecha de inicio");
        }
        if (type == null) {
            throw new IllegalArgumentException(
                    "El tipo de solicitud es obligatorio");
        }
    }

    public CreateLeaveRequest(
            int employeeId,
            LocalDate startDate,
            LocalDate endDate,
            LeaveType type) {

        checkParams(employeeId, startDate, endDate, type);

        this.employeeId = employeeId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.type = type;
    }

    @Override
    public Integer execute(Connection conn) {
        validateInput();

        if (!employees.existsActive(employeeId, conn)) {
            throw new BusinessException(
                    "El empleado no existe o está inactivo");
        }

        EmployeeGateway.EmployeeDto employee = employees.findById(
                employeeId, conn
        ).orElseThrow(() -> new BusinessException(
                "No se ha encontrado el empleado"));

        List<LeaveRequestDto> overlappingRequests =
                requests.findOverlappingByEmployeeId(
                        employeeId, startDate, endDate, conn);

        boolean rejected = !overlappingRequests.isEmpty();

        if (violatesAnnualBalance(conn)) {
            rejected = true;
        }

        if (employee.teamId() != null
                && violatesTeamCoverage(employee.teamId(), conn)) {
            rejected = true;
        }

        LeaveStatus status = rejected
                ? LeaveStatus.REJECTED
                : LeaveStatus.PENDING;

        LeaveRequestDto request = new LeaveRequestDto(
                null,
                employeeId,
                startDate,
                endDate,
                type.name(),
                status.name()
        );

        return requests.insert(request, conn);
    }

    private boolean violatesAnnualBalance(Connection conn) {
        try {
            LeaveRequestRules.validateAnnualBalance(
                    employeeId, startDate, endDate, type, conn);
            return false;
        } catch (BusinessException e) {
            return true;
        }
    }

    private boolean violatesTeamCoverage(
            int teamId,
            Connection conn) {

        try {
            LeaveRequestRules.validateTeamCoverage(
                    employeeId, teamId, startDate, endDate, conn);
            return false;
        } catch (BusinessException e) {
            return true;
        }
    }

    private void validateInput() {
        if (employeeId <= 0) {
            throw new BusinessException(
                    "El identificador del empleado no es válido");
        }
        if (startDate == null || endDate == null) {
            throw new BusinessException(
                    "Las fechas de inicio y fin son obligatorias");
        }
        if (endDate.isBefore(startDate)) {
            throw new BusinessException(
                    "La fecha de fin no puede ser anterior a la fecha de inicio");
        }
        if (type == null) {
            throw new BusinessException(
                    "El tipo de solicitud es obligatorio");
        }
    }
}