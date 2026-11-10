package ips.clubmanagement.model.entity.creation;

import ips.clubmanagement.db.tdg.facility.FacilityGateway;
import ips.clubmanagement.db.tdg.facility.FacilityGateway.FacilityDto;
import ips.clubmanagement.db.tdg.member.MemberGateway;
import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway.ReservationDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.entity.Reservation;
import ips.clubmanagement.util.CollectionsUtil;

import java.sql.Connection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ReservationCreator {

    private final static MemberGateway memberGateway =
            Factories.persistence.createMemberGateway();

    private final static FacilityGateway facilityGateway =
            Factories.persistence.createFacilityGateway();

    public static List<Reservation> fromDtos(
            List<ReservationDto> dtos,
            Connection conn) {

        Set<Integer> memberIds =
                CollectionsUtil.toSet(dtos, ReservationDto::memberId);

        Set<Integer> facilityIds =
                CollectionsUtil.toSet(dtos, ReservationDto::facilityId);

        Map<Integer, Facility> reservationFacilitiesById =
                facilitiesByIds(facilityIds, conn);

        Map<Integer, Member> reservationMembersById =
                membersByIds(memberIds, conn);

        return reservationsFromDtos(
                dtos,
                reservationMembersById,
                reservationFacilitiesById
        );
    }

    public static List<Reservation> fromDtos(
            List<ReservationDto> dtos,
            Member member,
            Connection conn) {

        Set<Integer> facilityIds =
                CollectionsUtil.toSet(dtos, ReservationDto::facilityId);

        Map<Integer, Facility> reservationFacilitiesById =
                facilitiesByIds(facilityIds, conn);

        Map<Integer, Member> reservationMembersById =
                Map.of(member.getId(), member);

        return reservationsFromDtos(
                dtos,
                reservationMembersById,
                reservationFacilitiesById
        );
    }

    public static List<Reservation> fromDtos(
            List<ReservationDto> dtos,
            Facility facility,
            Connection conn) {

        Set<Integer> memberIds =
                CollectionsUtil.toSet(dtos, ReservationDto::memberId);

        Map<Integer, Member> reservationMembersById =
                membersByIds(memberIds, conn);

        Map<Integer, Facility> reservationFacilitiesById =
                Map.of(facility.getId(), facility);

        return reservationsFromDtos(
                dtos,
                reservationMembersById,
                reservationFacilitiesById
        );
    }

    private static Map<Integer, Facility> facilitiesByIds(
            Set<Integer> facilityIds,
            Connection conn) {

        return CollectionsUtil.toMap(
                facilityGateway.findByIds(facilityIds, conn),
                FacilityDto::id,
                FacilityCreator::createFacility
        );
    }

    private static Map<Integer, Member> membersByIds(
            Set<Integer> memberIds,
            Connection conn) {

        return CollectionsUtil.toMap(
                memberGateway.findByIds(memberIds, conn),
                MemberDto::id,
                MemberCreator::fromDto
        );
    }

    private static List<Reservation> reservationsFromDtos(
            List<ReservationDto> dtos,
            Map<Integer, Member> reservationMembersById,
            Map<Integer, Facility> reservationFacilitiesById) {

        return dtos.stream()
                .map(dto -> fromDto(
                        dto,
                        reservationMembersById.get(dto.memberId()),
                        reservationFacilitiesById.get(dto.facilityId())
                ))
                .toList();
    }

    public static Reservation fromDto(
            ReservationDto dto,
            Member member,
            Facility facility) {

        Reservation reservation = new Reservation();

        reservation.setId(dto.id());
        reservation.setFacility(facility);
        reservation.setMember(member);

        // Fecha y hora de inicio de la reserva
        reservation.setStart(dto.start());

        reservation.setDurationHours(dto.durationHours());

        return reservation;
    }
}
