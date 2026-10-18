
package ips.clubmanagement.model.service.swimmingpool.commands;

import ips.clubmanagement.model.entity.IncidentType;
import ips.clubmanagement.model.entity.WaterMeasurement;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.incident.commands.CreateIncident;

import java.sql.Connection;

public class RecordWaterMeasurement implements Command<Boolean> {

    private final WaterMeasurement measurement;

    public RecordWaterMeasurement(WaterMeasurement measurement) {
        this.measurement = measurement;
    }

    @Override
    public Boolean execute(Connection conn) {
        new AddWaterMeasurement(measurement).execute(conn);

        boolean valuesValid =
                new CheckPoolValues(measurement).execute();

        if (!valuesValid) {
            String description =
                    new GetIncidentMessage(measurement).execute();

            new CreateIncident(
                    measurement.getEmployee().getId(),
                    measurement.getFacility().getId(),
                    IncidentType.FACILITIES,
                    description
            ).execute(conn);
        }

        return valuesValid;
    }
}
