package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.db.tdg.FacilityGateway.FacilityDto;
import ips.clubmanagement.model.entity.creation.FacilityCreator;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class FindAllFacilities {

    public List<Facility> execute() {

        try (Connection conn =
                     new AppDatabase().getConnection()) {

            List<FacilityDto> records =
                    Factories.persistence
                            .createFacilityGateway()
                            .findAll(conn);

            List<Facility> facilities =
                    new ArrayList<>();

            for (FacilityDto record : records) {
                facilities.add(FacilityCreator.createFacility(record, null));
            }

            facilities.sort(Comparator.comparing(Facility::getName));
            return facilities;

        } catch (Exception e) {

            if (e instanceof RuntimeException runtime) {
                throw runtime;
            }

            throw new RuntimeException(e);
        }
    }
}
