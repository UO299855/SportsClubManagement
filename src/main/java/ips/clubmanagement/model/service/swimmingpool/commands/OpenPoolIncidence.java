package ips.clubmanagement.model.service.swimmingpool.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.IncidentType;
import ips.clubmanagement.model.entity.WaterMeasurement;
import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.model.service.swimmingpool.PoolMonitorService;

public class OpenPoolIncidence {
    private final IncidentService is = Factories.service.forIncident();
    private final PoolMonitorService pms = Factories.service.createPoolMonitor();
    private final WaterMeasurement measurement;

    public OpenPoolIncidence(WaterMeasurement measurement) {
        this.measurement = measurement;
    }

    public void execute() {
        int creatorId = measurement.getEmployee().getId();
        int facilityId = measurement.getFacility().getId();
        IncidentType incidentType = IncidentType.FACILITIES;
        String description = pms.getIncidentMessage(measurement);
        is.createIncident(creatorId, facilityId, incidentType, description);
    }


}
