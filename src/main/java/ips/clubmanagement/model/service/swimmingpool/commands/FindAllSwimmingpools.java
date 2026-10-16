package ips.clubmanagement.model.service.swimmingpool.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.FacilityType;

import java.util.List;

public class FindAllSwimmingpools {
    public List<Facility> execute() {
        List<Facility> facilities = Factories.service.createFacilityService().getAllFacilities();
        return facilities.stream()
                .filter(facility -> facility.getType() == FacilityType.POOL)
                .toList();
    }
}
