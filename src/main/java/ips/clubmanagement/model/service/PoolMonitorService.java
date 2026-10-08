package ips.clubmanagement.model.service;

import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.WaterMeasurement;

import java.util.List;

public interface PoolMonitorService {
    public boolean checkPoolValues(WaterMeasurement measurement);
    public void openPoolIncidence(WaterMeasurement measurement);
    public void saveWaterMeasurement(WaterMeasurement measurement);
    public List<Facility> findAllSwimmingPools();
}
