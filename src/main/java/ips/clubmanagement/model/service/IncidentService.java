package ips.clubmanagement.model.service;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.AppDbException;
import ips.clubmanagement.model.entity.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class IncidentService {

    private static final String EMPLOYEE_EXISTS =
            "select count(*) from employee where id = ? and is_active = true";

    private static final String FACILITY_EXISTS =
            "select count(*) from facility where id = ?";

    private static final String FIND_EXISTING_INCIDENT =
            "select id from incident "
                    + "where facility_id = ? "
                    + "and type = ? "
                    + "and status <> 'CLOSED' "
                    + "and created_at >= CURRENT_DATE "
                    + "and created_at < DATEADD('DAY', 1, CURRENT_DATE)";

    private static final String INSERT_INCIDENT =
            "insert into incident "
                    + "(facility_id, creator_id, assignee_id, type, status, description, created_at) "
                    + "values (?, ?, null, ?, ?, ?, CURRENT_TIMESTAMP)";

    private static final String FIND_LEAST_BUSY_EMPLOYEE =
            "select e.id, count(i.id) as pending_count "
                    + "from employee e "
                    + "left join incident i "
                    + "on i.assignee_id = e.id "
                    + "and i.status in ('ASSIGNED', 'PENDING_REPLY') "
                    + "where e.is_active = true "
                    + "and e.role = 'EMPLOYEE' "
                    + "group by e.id "
                    + "order by pending_count asc, e.id asc "
                    + "limit 1";

    private static final String ASSIGN_INCIDENT =
            "update incident "
                    + "set assignee_id = ?, status = 'ASSIGNED' "
                    + "where id = ?";

    private static final String INSERT_HISTORY =
            "insert into incident_history "
                    + "(incident_id, author_id, change_type, previous_value, new_value, created_at) "
                    + "values (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)";

    private static final String INSERT_COMMENT =
            "insert into incident_comment "
                    + "(incident_id, author_id, content, created_at) "
                    + "values (?, ?, ?, CURRENT_TIMESTAMP)";


    private static final String FIND_INCIDENTS_BY_CREATOR =
            "select i.id, f.name, i.type, i.status, i.description, i.created_at "
                    + "from incident i "
                    + "join facility f on f.id = i.facility_id "
                    + "where i.creator_id = ? "
                    + "order by i.created_at desc";

    private static final String FIND_INCIDENT_BY_CREATOR =
            "select status "
                    + "from incident "
                    + "where id = ? and creator_id = ?";

    private static final String SET_INCIDENT_ASSIGNED =
            "update incident "
                    + "set status = 'ASSIGNED' "
                    + "where id = ?";


    private final AppDatabase db = new AppDatabase();

    public int createIncident(int creatorId, int facilityId, IncidentType type, String description){
        // Check arguments
        if(creatorId <= 0){
            throw new IllegalArgumentException("Invalid creator id");
        }

        if(facilityId <= 0){
            throw  new IllegalArgumentException("Invalid facility id");
        }

        if(type == null){
            throw new IllegalArgumentException("Incident type cannot be null");
        }

        if(description == null || description.isBlank()){
            throw new IllegalArgumentException("Description cannot be empty");
        }


        // Check if the employee and facility exists
        if(!employeeExists(creatorId)){
            throw new IllegalArgumentException("Employee does not exist or is inactive");
        }

        if(!facilityExists(facilityId)){
            throw new IllegalArgumentException("Facility does not exist");
        }

        // Mirar si ya existe una del mismo tipo
        Integer existingIncidentId = findExistingIncident(facilityId, type);

        if(existingIncidentId != null){
            // Añadimos un comentario a una incidencia que está abierta
            addCommentToIncident(existingIncidentId, creatorId, description);
            return existingIncidentId;  //Devolvemos el id de la incidencia
        }

        // No existe, pues creamos una
        // Return the incident id
        int incidentId = createOpenIncident(creatorId, facilityId, type, description);

        int assignedId = findLeastBusyEmployee();

        assignIncident(incidentId, assignedId);

        // Añadimos al historial
        addHistory(incidentId, null, IncidentChangeType.ASSIGNMENT.name(),
                null, String.valueOf(assignedId));

        addHistory(incidentId, null,
                IncidentChangeType.STATUS.name(), IncidentStatus.OPEN.name(),
                IncidentStatus.ASSIGNED.name());

        return incidentId;
    }

    public List<Object[]> findIncidentsCreatedBy(int employeeId){
        if(!employeeExists(employeeId)){
            throw new IllegalArgumentException("Employee does not exist or is inactive");
        }

        return db.executeQueryArray(FIND_INCIDENTS_BY_CREATOR, employeeId);
    }

    public void addComment(int incidentId, int employeeId, String comment){
        if(comment == null || comment.isBlank()){
            throw new IllegalArgumentException("Comment cannot be empty");
        }

        // Check the status of the incident of the employee
        String status = findIncidentStatusIfCreator(incidentId, employeeId);
        if(status == null ){
            throw new IllegalArgumentException("Incident does not exist or was not created by this employee");
        }
        addCommentToIncident(incidentId, employeeId, comment);

        if(IncidentStatus.PENDING_REPLY.name().equals(status)){
            db.executeUpdate(SET_INCIDENT_ASSIGNED, incidentId);

            addHistory(incidentId, employeeId,
                    IncidentChangeType.STATUS.name(), IncidentStatus.PENDING_REPLY.name(),
                    IncidentStatus.ASSIGNED.name());
        }
    }

    public List<Facility> findAllFacilities() {

        List<Object[]> rows = db.executeQueryArray(
                "select id, name, type from facility order by name"
        );

        List<Facility> facilities = new ArrayList<>();

        for (Object[] row : rows) {

            Facility facility = new Facility();

            facility.setId(((Number) row[0]).intValue());
            facility.setName((String) row[1]);
            facility.setType(
                    FacilityType.valueOf((String) row[2])
            );

            facilities.add(facility);
        }

        return facilities;
    }

    private boolean employeeExists(int employeeId){
        List<Object[]> result = db.executeQueryArray(EMPLOYEE_EXISTS, employeeId);

        Number count = (Number) result.get(0)[0];

        return count.intValue() > 0;
    }

    private boolean facilityExists(int facilityId){
        List<Object[]> result = db.executeQueryArray(FACILITY_EXISTS, facilityId);

        Number count = (Number) result.get(0)[0];

        return count.intValue() > 0;
    }

    private Integer findExistingIncident(int facilityId, IncidentType type){
        List<Object[]> result = db.executeQueryArray(FIND_EXISTING_INCIDENT, facilityId, type.name());
        if(result.isEmpty()){
            return null;
        }

        Number id = (Number) result.get(0)[0];

        return id.intValue();
    }

    private int createOpenIncident(int creatorId, int facilityId, IncidentType type, String description){
        try(Connection conn = db.getConnection();
            PreparedStatement pst = conn.prepareStatement(INSERT_INCIDENT, Statement.RETURN_GENERATED_KEYS)){
                pst.setInt(1, facilityId);
                pst.setInt(2, creatorId);
                pst.setString(3, type.name());
                pst.setString(4, "OPEN");
                pst.setString(5, description);

                pst.executeUpdate();

                try(ResultSet keys = pst.getGeneratedKeys()){
                    if(keys.next()){
                        return keys.getInt(1);
                    }
                    throw new AppDbException("Could not obtain generated incident id");
                }
        } catch (SQLException e){
            throw new AppDbException(e);
        }
    }

    private int findLeastBusyEmployee() {
        List<Object[]> result = db.executeQueryArray(FIND_LEAST_BUSY_EMPLOYEE);

        if(result.isEmpty()){
            throw new IllegalStateException("There are no active employees avaialbale");
        }

        Number employeeId = (Number) result.get(0)[0];

        return employeeId.intValue();
    }

    private void assignIncident(int incidentId, int employeeId){
        db.executeUpdate(ASSIGN_INCIDENT, employeeId, incidentId);
    }

    private void addHistory(int incidentId, Integer authorId, String changeType,
                            String previousValue, String newValue){
        db.executeUpdate(INSERT_HISTORY, incidentId, authorId, changeType, previousValue, newValue);
    }

    private void addCommentToIncident(int incidentId, int authorId, String content){
        db.executeUpdate(INSERT_COMMENT, incidentId, authorId, content);
    }

    private String findIncidentStatusIfCreator(int incidentId, int employeeId) {

        List<Object[]> result =
                db.executeQueryArray(
                        FIND_INCIDENT_BY_CREATOR,
                        incidentId,
                        employeeId
                );

        if (result.isEmpty()) {
            return null;
        }

        return (String) result.get(0)[0];
    }
}
