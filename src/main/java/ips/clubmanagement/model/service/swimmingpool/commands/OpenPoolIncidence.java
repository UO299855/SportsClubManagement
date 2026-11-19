
package ips.clubmanagement.model.service.swimmingpool.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.incident.IncidentType;
import ips.clubmanagement.model.entity.WaterMeasurement;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.incident.commands.CreateIncident;
import ips.clubmanagement.model.service.swimmingpool.PoolMonitorService;

import java.sql.Connection;

public class OpenPoolIncidence implements Command<Void> {

    private final PoolMonitorService pms =
            Factories.service.createPoolMonitor();

    private final WaterMeasurement measurement;

    public OpenPoolIncidence(WaterMeasurement measurement) {
        this.measurement = measurement;
    }

    @Override
    public Void execute(Connection conn) {
        int creatorId = measurement.getEmployee().getId();
        int facilityId = measurement.getFacility().getId();
        IncidentType incidentType = IncidentType.FACILITIES;
        String description = pms.getIncidentMessage(measurement);

        new CreateIncident(
                creatorId,
                facilityId,
                incidentType,
                description
        ).execute(conn);

        return null;
    }
}
