package ips.clubmanagement.model.service;

import ips.clubmanagement.model.service.incident.IncidentService;

public interface ServiceFactory {
    IncidentService forIncident();
}
