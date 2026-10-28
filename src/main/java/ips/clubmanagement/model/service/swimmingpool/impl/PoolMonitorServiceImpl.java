package ips.clubmanagement.model.service.swimmingpool.impl;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.entity.WaterMeasurement;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.swimmingpool.PoolMonitorService;
import ips.clubmanagement.model.service.swimmingpool.commands.*;

import java.util.List;

public class PoolMonitorServiceImpl implements PoolMonitorService {

    public boolean checkPoolValues(WaterMeasurement measurement) {
        return new CheckPoolValues(measurement).execute();
    }

    public void openPoolIncidence(WaterMeasurement measurement) {
        CommandExecutor.execute(new OpenPoolIncidence(measurement));
    }
    @Override
    public List<Facility> findSwimmingPools(Team team) {
        return new FindSwimmingpools(team).execute();
    }

    public void addWaterMeasurement(WaterMeasurement measurement) {
        CommandExecutor.execute(new AddWaterMeasurement(measurement));
    }

    @Override
    public String getIncidentMessage(WaterMeasurement measurement) {
        return new GetIncidentMessage(measurement).execute();
    }

    @Override
    public boolean makesSense(WaterMeasurement measurement) {
        return new MakesSense(measurement).execute();
    }

    @Override
    public Employee recordMeasurement(WaterMeasurement measurement) {
        return CommandExecutor.execute(new RecordWaterMeasurement(measurement));
    }
}
