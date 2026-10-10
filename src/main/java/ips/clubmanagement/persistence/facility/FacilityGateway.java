package ips.clubmanagement.persistence.facility;

import java.util.List;

public interface FacilityGateway {
    boolean exists(int facilityId);

    List<FacilityRecord> findAll();

}
