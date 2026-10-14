package ips.clubmanagement.model.service.swimmingpool.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.WaterMeasurementGateway;
import ips.clubmanagement.db.tdg.impl.GatewayFactoryImpl;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.WaterMeasurement;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneId;

public class AddWaterMeasurement {
    private static final String ZONE_ID = "Europe/Madrid";
    private final WaterMeasurement measurement;

    public AddWaterMeasurement(WaterMeasurement measurement) {
        this.measurement = measurement;
    }

    public void execute() {
        measurement.setMeasuredAt(
                LocalDateTime.now(ZoneId.of(ZONE_ID))
        );
        try(Connection conn = new AppDatabase().getConnection()) {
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
            GatewayFactoryImpl
                    .getInstance()
                    .createWaterMeasurementGateway()
                    .insert(dto, conn);

        } catch(PersistenceException e) {
            throw new BusinessException(e);
        } catch(SQLException e) {
            throw new BusinessException(e);
        }
    }
}
