package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.persistence.facility.FacilityRecord;

import java.util.ArrayList;
import java.util.List;

public class FindAllFacilities {
    public List<Facility> execute() {
        List<Facility> facilities = new ArrayList<>();
        for (FacilityRecord record : Factories.persistence.forFacility().findAll()) {
            Facility facility = new Facility();
            facility.setId(record.id());
            facility.setName(record.name());
            facility.setType(record.type());
            facilities.add(facility);
        }
        return facilities;
    }
}
