package ips.clubmanagement.model.service.reservation.impl.commands;

import java.sql.Connection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.facility.FacilityGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;

public class CheckReservationParticipants implements Command<Boolean> {

    private static final Set<String> SUPPORTED_TYPES =
            Set.of("POOL", "GYM", "PADEL", "FOOTBALL");

    private final int facilityId;
    private final List<Integer> memberIds;

    private final FacilityGateway facilities =
            Factories.persistence.createFacilityGateway();

    public CheckReservationParticipants(
            int facilityId,
            List<Integer> memberIds) {

        if (facilityId <= 0) {
            throw new IllegalArgumentException("Invalid facility id");
        }

        if (memberIds == null || memberIds.isEmpty()
                || memberIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("Invalid participants");
        }

        if (new HashSet<>(memberIds).size() != memberIds.size()) {
            throw new IllegalArgumentException("Duplicated participants");
        }

        this.facilityId = facilityId;
        this.memberIds = List.copyOf(memberIds);
    }

    @Override
    public Boolean execute(Connection conn) throws PersistenceException {

        var facility = facilities.findById(facilityId, conn)
                .orElseThrow(() -> new BusinessException(
                        "Facility does not exist"));

        if (!SUPPORTED_TYPES.contains(facility.type())) {
            throw new BusinessException(
                    "Participant rules are not defined for " + facility.type());
        }

        return hasValidParticipantCount(
                facility.type(), facility.capacity(), memberIds.size());
    }

    static int minimumParticipants(String facilityType) {
        return switch (facilityType) {
            case "POOL", "GYM" -> 1;
            case "PADEL" -> 2;
            case "FOOTBALL" -> 14;
            default -> throw new BusinessException("Tipo de instalación desconocido: " + facilityType);
        };
    }

    static boolean hasValidParticipantCount(
            String facilityType,
            Integer capacity,
            int participantCount) {

        if (capacity == null || capacity <= 0
                || participantCount <= 0 || participantCount > capacity) {
            return false;
        }

        return participantCount >= minimumParticipants(facilityType) && switch (facilityType) {
            case "POOL", "GYM" -> participantCount == 1;
            case "PADEL" -> participantCount <= 4;
            case "FOOTBALL" -> participantCount <= 32;
            default -> false;
        };
    }
}