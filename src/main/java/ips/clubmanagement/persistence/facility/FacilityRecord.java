package ips.clubmanagement.persistence.facility;

import ips.clubmanagement.model.entity.FacilityType;

public record FacilityRecord(int id,
                             String name,
                             FacilityType type) {
}
