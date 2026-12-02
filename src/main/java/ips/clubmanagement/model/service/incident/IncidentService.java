package ips.clubmanagement.model.service.incident;


import ips.clubmanagement.db.tdg.incident.IncidentGateway;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.incident.Incident;
import ips.clubmanagement.model.entity.incident.IncidentType;
import ips.clubmanagement.db.tdg.incident.IncidentCommentGateway.IncidentCommentDto;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway.IncidentHistoryDto;
import ips.clubmanagement.db.tdg.incident.IncidentGateway.IncidentDto;
import ips.clubmanagement.db.tdg.incident.IncidentGateway.AdminIncidentDto;
import ips.clubmanagement.db.tdg.incident.RepairOrderGateway.OpenOrderDto;
import ips.clubmanagement.db.tdg.incident.RepairOrderGateway.FacilityRepairDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface IncidentService {

    int createIncident(int creatorId, int facilityId, IncidentType type, String description);
    record IncidentCreationResult(int id, boolean duplicate) {}
    IncidentCreationResult createIncidentDetailed(int creatorId, int facilityId, IncidentType type, String description);
    void addComment(int incidentId, int employeeId, String comment);

    List<IncidentDto> findIncidentsCreatedBy(int employeeId);

    List<Facility> findAllFacilities();

    List<IncidentDto> findIncidentsAssignedTo(int employeeId);
    void closeIncident(int incidentId, int employeeId, String resolution);
    int issueRepairOrder(int incidentId, int employeeId, BigDecimal estimatedPersonHours);
    int issueRepairOrder(int incidentId, int employeeId, LocalDateTime startsAt, BigDecimal estimatedPersonHours);
    int extendRepairOrder(int repairOrderId, int employeeId, BigDecimal additionalPersonHours);
    void closeRepairOrder(int repairOrderId, int employeeId);
    int resolveDueRepairOrders();
    List<OpenOrderDto> findOpenRepairOrders(int incidentId, int employeeId);
    void requestIncidentDetails(int incidentId, int employeeId, String message);
    List<IncidentHistoryDto> findIncidentHistory(int incidentId, int employeeId);
    List<IncidentCommentDto> findIncidentComments(int incidentId, int employeeId);
    List<AdminIncidentDto> findIncidentsForAdmin(int adminId, LocalDate date, IncidentType type,
                                                 Integer creatorId, Integer assigneeID);
    List<IncidentGateway.IncidentRecord> findAll();

    AdminIncidentDto findIncidentDetailsForAdmin(int adminId, int incidentId);
    void reassignIncident(int adminId, int incidentId, Integer newEmployeeId);
    List<IncidentHistoryDto> findReassignmentsForAdmin(
            int adminId,
            int incidentId
    );

    List<IncidentGateway.IncidentSnapshotDto> findSnapshot(LocalDate start, LocalDate end);
    List<Incident> findIncidentsDuring(LocalDate start, LocalDate end);
    List<FacilityRepairDto> findOpenRepairsForFacilityOn(int facilityId, LocalDate date);
}
