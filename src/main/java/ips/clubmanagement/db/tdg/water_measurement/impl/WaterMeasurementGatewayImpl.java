package ips.clubmanagement.db.tdg.water_measurement.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.util.PropertiesUtil;
import ips.clubmanagement.db.tdg.water_measurement.WaterMeasurementGateway;

import java.sql.Connection;
import java.util.Properties;

public class WaterMeasurementGatewayImpl implements WaterMeasurementGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/waterMeasurement.properties");

    @Override
    public int insert(WaterMeasurementDto measurement, Connection conn)
            throws PersistenceException {
        String query = QUERIES.getProperty("waterMeasurement.insert");

        return AppDatabase.executeInsert(query, conn,
                measurement.facility_id(),
                measurement.employee_id(),
                measurement.measured_at(),
                measurement.ph(),
                measurement.free_chlorine(),
                measurement.alkalinity(),
                measurement.cyanuric_acid(),
                measurement.calcium_hardness()
        );
    }
}
