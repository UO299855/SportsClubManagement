
package ips.clubmanagement.model.service.swimmingpool.commands;

import ips.clubmanagement.db.tdg.incident.IncidentGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.IncidentType;
import ips.clubmanagement.model.entity.WaterMeasurement;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.incident.commands.CreateIncident;

import java.sql.Connection;
import java.util.List;

public class RecordWaterMeasurement implements Command<Employee> {

    private final WaterMeasurement measurement;

    private final IncidentGateway incidents = Factories.persistence.createIncidentGateway();

    public RecordWaterMeasurement(WaterMeasurement measurement) {
        this.measurement = measurement;
    }

    /**
     * Records a water measurement and checks if the values are valid.
     * If not, it creates an incident and returns the employee who the incident is assigned to.
     * @param conn
     * @return the employee assigned to the incident if values are invalid, null otherwise
     */
    @Override
    public Employee execute(Connection conn) {
        new AddWaterMeasurement(measurement).execute(conn);

        boolean valuesValid =
                new CheckPoolValues(measurement).execute();
        Integer incidentId;

        if (!valuesValid) {
            String description =
                    new GetIncidentMessage(measurement).execute();

            incidentId = new CreateIncident(
                    measurement.getEmployee().getId(),
                    measurement.getFacility().getId(),
                    IncidentType.FACILITIES,
                    description
            ).execute(conn);

            var employeeId = incidents.findById(incidentId, conn).get().assigneeId();
            return Factories.service.createEmployeeService().findById(employeeId).get();

        }
        return null;
    }
}
