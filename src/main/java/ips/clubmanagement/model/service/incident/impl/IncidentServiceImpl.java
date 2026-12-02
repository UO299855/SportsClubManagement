package ips.clubmanagement.model.service.incident.impl;

import ips.clubmanagement.db.tdg.incident.IncidentGateway;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.incident.Incident;
import ips.clubmanagement.model.entity.incident.IncidentType;
import ips.clubmanagement.db.tdg.incident.IncidentCommentGateway.IncidentCommentDto;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway.IncidentHistoryDto;
import ips.clubmanagement.db.tdg.incident.IncidentGateway.IncidentDto;
import ips.clubmanagement.db.tdg.incident.RepairOrderGateway.OpenOrderDto;
import ips.clubmanagement.db.tdg.incident.RepairOrderGateway;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.model.service.incident.commands.*;
import ips.clubmanagement.model.service.incident.impl.comands.FindAll;
import ips.clubmanagement.model.service.incident.impl.comands.FindDuring;
import ips.clubmanagement.model.service.incident.impl.comands.FindSnapshots;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class IncidentServiceImpl implements IncidentService {

    @Override
    public int createIncident(int creatorId, int facilityId, IncidentType type, String description) {
        return createIncidentDetailed(creatorId, facilityId, type, description).id();
    }

    @Override
    public IncidentCreationResult createIncidentDetailed(int creatorId, int facilityId, IncidentType type, String description) {
        CreateIncident command = new CreateIncident(creatorId, facilityId, type, description);
        int id = CommandExecutor.execute(command);
        return new IncidentCreationResult(id, command.wasDuplicate());
    }

    @Override
    public void addComment(int incidentId, int employeeId, String comment) {
        CommandExecutor.execute(new AddComment(incidentId, employeeId, comment));
    }

    @Override
    public List<IncidentDto> findIncidentsCreatedBy(int employeeId) {
        return CommandExecutor.execute(new FindIncidentsCreatedBy(employeeId));
    }

    @Override
    public List<Facility> findAllFacilities() {
        return CommandExecutor.execute(new FindAllFacilities());
    }

    @Override
    public List<IncidentDto> findIncidentsAssignedTo(int employeeId) {
        return CommandExecutor.execute(new FindIncidentsAssignedTo(employeeId));
    }

    @Override
    public void closeIncident(int incidentId, int employeeId, String resolution) {
        CommandExecutor.execute(new CloseIncident(incidentId, employeeId, resolution));
    }

    @Override
    public int issueRepairOrder(int incidentId, int employeeId, BigDecimal estimatedPersonHours) {
        return CommandExecutor.execute(new IssueRepairOrder(incidentId, employeeId, estimatedPersonHours));
    }

    @Override
    public int issueRepairOrder(int incidentId, int employeeId, LocalDateTime startsAt, BigDecimal estimatedPersonHours) {
        return CommandExecutor.execute(new IssueRepairOrder(incidentId, employeeId, startsAt, estimatedPersonHours));
    }

    @Override
    public int extendRepairOrder(int repairOrderId, int employeeId, BigDecimal additionalPersonHours) {
        return CommandExecutor.execute(new ExtendRepairOrder(repairOrderId, employeeId, additionalPersonHours));
    }

    @Override
    public void closeRepairOrder(int repairOrderId, int employeeId) {
        CommandExecutor.execute(new CloseRepairOrder(repairOrderId, employeeId));
    }

    @Override
    public int resolveDueRepairOrders() {
        return CommandExecutor.execute(new ResolveDueRepairOrders());
    }

    @Override
    public List<OpenOrderDto> findOpenRepairOrders(int incidentId, int employeeId) {
        return CommandExecutor.execute(new FindOpenRepairOrders(incidentId, employeeId));
    }

    @Override
    public void requestIncidentDetails(int incidentId, int employeeId, String message) {
        CommandExecutor.execute(new RequestIncidentDetails(incidentId, employeeId, message));
    }

    @Override
    public List<IncidentHistoryDto> findIncidentHistory(int incidentId, int employeeId) {
        return CommandExecutor.execute(new FindIncidentHistory(incidentId, employeeId));
    }

    @Override
    public List<IncidentCommentDto> findIncidentComments(int incidentId, int employeeId) {
        return CommandExecutor.execute(new FindIncidentComments(incidentId, employeeId));
    }

    @Override
    public List<IncidentGateway.AdminIncidentDto> findIncidentsForAdmin(int adminId, LocalDate date, IncidentType type,
                                                                            Integer creatorId, Integer assigneeID) {
        return CommandExecutor.execute(new FindIncidentsForAdmin(adminId, date, type, creatorId, assigneeID));
    }

    @Override
    public IncidentGateway.AdminIncidentDto findIncidentDetailsForAdmin(int adminId, int incidentId) {
        return CommandExecutor.execute(new FindIncidentDetailsForAdmin(adminId, incidentId));
    }

    @Override
    public void reassignIncident(int adminId, int incidentId, Integer newEmployeeId) {
        CommandExecutor.execute(new ReassignIncident(adminId, incidentId, newEmployeeId));
    }

    @Override
    public List<IncidentHistoryDto> findReassignmentsForAdmin(int adminId, int incidentId) {
        return CommandExecutor.execute(new FindReassignmentsForAdmin(adminId, incidentId));
    }

    @Override
    public List<IncidentGateway.IncidentSnapshotDto> findSnapshot(LocalDate start, LocalDate end) {
        return CommandExecutor.execute(new FindSnapshots(start, end));
    }

    @Override
    public List<Incident> findIncidentsDuring(LocalDate start, LocalDate end) {
        return CommandExecutor.execute(new FindDuring(start, end));
    }

    @Override
    public List<RepairOrderGateway.FacilityRepairDto> findOpenRepairsForFacilityOn(int facilityId, LocalDate date) {
        return CommandExecutor.execute(new FindOpenRepairsForFacilityOn(facilityId, date));
    }

    @Override
    public List<IncidentGateway.IncidentRecord> findAll() {
        return CommandExecutor.execute(new FindAll());
    }

}
