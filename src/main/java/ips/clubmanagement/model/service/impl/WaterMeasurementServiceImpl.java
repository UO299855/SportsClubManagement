package ips.clubmanagement.model.service.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.WaterMeasurementGateway;
import ips.clubmanagement.db.tdg.impl.GatewayFactoryImpl;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.WaterMeasurement;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;
import ips.clubmanagement.model.service.WaterMeasurementService;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class WaterMeasurementServiceImpl implements WaterMeasurementService {
    @Override
    public void addWaterMeasurement(WaterMeasurement measurement) {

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
