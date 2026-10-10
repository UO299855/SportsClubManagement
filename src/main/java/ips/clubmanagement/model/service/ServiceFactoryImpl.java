package ips.clubmanagement.model.service;

import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.model.service.incident.impl.IncidentServiceImpl;

public class ServiceFactoryImpl implements ServiceFactory{
    @Override
    public IncidentService forIncident() {
        return new IncidentServiceImpl();
    }
}
