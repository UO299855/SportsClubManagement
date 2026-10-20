package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.db.tdg.facility.FacilityGateway;
import ips.clubmanagement.db.tdg.facility.FacilityGateway.FacilityDto;
import ips.clubmanagement.model.entity.creation.FacilityCreator;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class FindAllFacilities implements Command<List<Facility>> {

    // Gateways
    private final FacilityGateway facilities = Factories.persistence.createFacilityGateway();

    @Override
    public List<Facility> execute(Connection conn) throws PersistenceException {

        List<FacilityDto> records =
                facilities.findAll(conn);

        List<Facility> facilities =
                new ArrayList<>();

        for (FacilityDto record : records) {
            facilities.add(FacilityCreator.createFacility(record, null));
        }

        facilities.sort(Comparator.comparing(Facility::getName));
        return facilities;
    }
}
