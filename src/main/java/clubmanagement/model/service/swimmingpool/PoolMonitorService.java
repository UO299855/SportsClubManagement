package clubmanagement.model.service.swimmingpool;

import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.Facility;
import clubmanagement.model.entity.Team;
import clubmanagement.model.entity.WaterMeasurement;

import java.util.List;

public interface PoolMonitorService {
    List<Facility> findSwimmingPools(Team team);
    String getIncidentMessage(WaterMeasurement measurement);
    boolean makesSense(WaterMeasurement measurement);
    Employee recordMeasurement(WaterMeasurement measurement);
}
