package ips.clubmanagement.persistence.facility.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.model.entity.FacilityType;
import ips.clubmanagement.persistence.facility.FacilityGateway;
import ips.clubmanagement.persistence.facility.FacilityRecord;

import java.util.ArrayList;
import java.util.List;

public class FacilityGatewayImpl implements FacilityGateway {
    private static final String EXISTS =
            "select count(*) from facility where id = ?";

    private static final String FIND_ALL =
            "select id, name, type "
                    + "from facility "
                    + "order by name";

    private final AppDatabase db = new AppDatabase();

    @Override
    public boolean exists(int facilityId) {

        List<Object[]> result =
                db.executeQueryArray(
                        EXISTS,
                        facilityId
                );

        Number count =
                (Number) result.get(0)[0];

        return count.intValue() > 0;
    }

    @Override
    public List<FacilityRecord> findAll() {

        List<Object[]> rows =
                db.executeQueryArray(FIND_ALL);

        List<FacilityRecord> result =
                new ArrayList<>();

        for (Object[] row : rows) {

            result.add(
                    new FacilityRecord(
                            ((Number) row[0]).intValue(),
                            (String) row[1],
                            FacilityType.valueOf(
                                    (String) row[2]
                            )
                    )
            );
        }

        return result;
    }
}
