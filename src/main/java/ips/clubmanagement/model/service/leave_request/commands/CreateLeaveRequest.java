
package ips.clubmanagement.model.service.leave_request.commands;

import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.leave_request.LeaveRequestGateway;
import ips.clubmanagement.db.tdg.leave_request.LeaveRequestGateway.LeaveRequestDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.LeaveStatus;
import ips.clubmanagement.model.entity.LeaveType;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.leave_request.CreateLeaveRequestResult;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class CreateLeaveRequest implements Command<CreateLeaveRequestResult> {

    private static final String MESSAGE_OVERLAPPING_REQUEST =
            "Ya existe una solicitud aprobada que se solapa con las fechas indicadas.";

    private static final String MESSAGE_SUCCESS =
            "La solicitud se ha creado correctamente y está pendiente de aprobación.";

    private static final String MESSAGE_REJECTION_PREFIX =
            "La solicitud se ha creado automáticamente como rechazada.\nMotivo(s): \n";

    private final int employeeId;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final LeaveType type;

    private final EmployeeGateway employees =
            Factories.persistence.createEmployeeGateway();

    private final LeaveRequestGateway requests =
            Factories.persistence.createLeaveRequestGateway();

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

    @Override
    public CreateLeaveRequestResult execute(Connection conn) {
        validateInput();

        if (!employees.existsActive(employeeId, conn)) {
            throw new BusinessException(
                    "El empleado no existe o está inactivo");
        }

        EmployeeGateway.EmployeeDto employee =
                employees.findById(employeeId, conn).orElseThrow(() ->
                        new BusinessException(
                                "No se ha encontrado el empleado"));

        List<String> rejectionReasons = new ArrayList<>();

        List<LeaveRequestDto> overlappingRequests =
                requests.findOverlappingByEmployeeId(
                        employeeId, startDate, endDate, conn);

        boolean hasApprovedOverlap = overlappingRequests.stream()
                .anyMatch(request ->
                        LeaveStatus.APPROVED.name().equals(request.status()));

        if (hasApprovedOverlap) {
            rejectionReasons.add(MESSAGE_OVERLAPPING_REQUEST);
        }

        addAnnualBalanceRejection(rejectionReasons, conn);

        if (employee.teamId() != null) {
            addTeamCoverageRejection(
                    rejectionReasons, employee.teamId(), conn);
        }

        LeaveStatus status = rejectionReasons.isEmpty()
                ? LeaveStatus.PENDING
                : LeaveStatus.REJECTED;

        LeaveRequestDto request = new LeaveRequestDto(
                null,
                employeeId,
                startDate,
                endDate,
                type.name(),
                status.name()
        );

        int requestId = requests.insert(request, conn);

        String message = rejectionReasons.isEmpty()
                ? MESSAGE_SUCCESS
                : MESSAGE_REJECTION_PREFIX
                + String.join("\n", rejectionReasons);

        return new CreateLeaveRequestResult(
                requestId,
                status.name(),
                message
        );
    }

    private void addAnnualBalanceRejection(
            List<String> rejectionReasons,
            Connection conn) {

        try {
            LeaveRequestRules.validateAnnualBalance(
                    employeeId, startDate, endDate, type, conn);
        } catch (BusinessException exception) {
            rejectionReasons.add(exception.getMessage());
        }
    }

    private void addTeamCoverageRejection(
            List<String> rejectionReasons,
            int teamId,
            Connection conn) {

        try {
            LeaveRequestRules.validateTeamCoverage(
                    employeeId, teamId, startDate, endDate, conn);
        } catch (BusinessException exception) {
            rejectionReasons.add(exception.getMessage());
        }
    }

    private void validateInput() {
        checkParams(employeeId, startDate, endDate, type);
    }
}
