package ips.clubmanagement.model.service;

public interface ServiceFactory {

    public EmployeeService createEmployeeService();

    public PoolMonitorService createPoolMonitor();
}
