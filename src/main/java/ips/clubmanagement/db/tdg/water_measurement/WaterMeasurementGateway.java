package ips.clubmanagement.db.tdg.water_measurement;

import ips.clubmanagement.db.exception.PersistenceException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;

public interface WaterMeasurementGateway {
    record WaterMeasurementDto(
            Integer id,
            Integer facility_id,
            Integer employee_id,
            LocalDateTime measured_at,
            BigDecimal ph,
            BigDecimal free_chlorine,
            BigDecimal alkalinity,
            BigDecimal calcium_hardness,
            BigDecimal cyanuric_acid
    ) {

    }

    int insert(WaterMeasurementGateway.WaterMeasurementDto waterMeasurement, Connection conn) throws PersistenceException;
}
