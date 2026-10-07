package ips.clubmanagement.model.service;

import ips.clubmanagement.model.entity.WaterMeasurement;

public interface PoolMonitorService {
    public boolean checkPoolValues(WaterMeasurement measurement);
    public void openPoolIncidence(WaterMeasurement measurement);
    public void saveWaterMeasurement(WaterMeasurement measurement);
}
