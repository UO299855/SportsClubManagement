package ips.clubmanagement.model.service.swimmingpool.commands;

import ips.clubmanagement.db.tdg.water_measurement.WaterMeasurementGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.WaterMeasurement;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.time.ZoneId;

public class AddWaterMeasurement implements Command<Void> {
    private static final String ZONE_ID = "Europe/Madrid";
    private final WaterMeasurement measurement;

    public AddWaterMeasurement(WaterMeasurement measurement) {
        this.measurement = measurement;
    }

    @Override
    public Void execute(Connection conn) {
        measurement.setMeasuredAt(
                LocalDateTime.now(ZoneId.of(ZONE_ID))
        );
        WaterMeasurementGateway.WaterMeasurementDto dto = new WaterMeasurementGateway.WaterMeasurementDto(
                null,
                measurement.getFacility().getId(),
                measurement.getEmployee().getId(),
                measurement.getMeasuredAt(),
                measurement.getPh(),
                measurement.getFreeChlorine(),
                measurement.getAlkalinity(),
                measurement.getCalciumHardness(),
                measurement.getCyanuricAcid()
        );
        Factories.persistence.createWaterMeasurementGateway().insert(dto, conn);
        return null;
    }
}
