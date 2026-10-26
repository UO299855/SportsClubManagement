package ips.clubmanagement.model.service.swimmingpool;

import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.entity.WaterMeasurement;

import java.util.List;

public interface PoolMonitorService {
    boolean checkPoolValues(WaterMeasurement measurement);
    void openPoolIncidence(WaterMeasurement measurement);
    void addWaterMeasurement(WaterMeasurement measurement);
    List<Facility> findSwimmingPools(Team team);
    String getIncidentMessage(WaterMeasurement measurement);
    boolean makesSense(WaterMeasurement measurement);
    boolean recordMeasurement(WaterMeasurement measurement);
}
