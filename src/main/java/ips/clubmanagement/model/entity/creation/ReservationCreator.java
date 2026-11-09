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
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Objects;

public class ReservationCreator {

    private final static MemberGateway memberGateway = Factories.persistence.createMemberGateway();
    private final static FacilityGateway facilityGateway = Factories.persistence.createFacilityGateway();

    public static List<Reservation> fromDtos(List<ReservationDto> dtos, Connection conn) {
        if (dtos == null || dtos.isEmpty()) return Collections.emptyList();

        Set<Integer> memberIds = CollectionsUtil.toSet(dtos, ReservationDto::memberId);
        Set<Integer> facilityIds = CollectionsUtil.toSet(dtos, ReservationDto::facilityId);

        Map<Integer, Facility> reservationFacilitiesById = facilitiesByIds(facilityIds, conn);
        Map<Integer, Member> reservationMembersById = membersByIds(memberIds, conn);

        return reservationsFromDtos(dtos, reservationMembersById, reservationFacilitiesById);
    }

    public static List<Reservation> fromDtos(List<ReservationDto> dtos, Member member, Connection conn) {
        if (dtos == null || dtos.isEmpty()) return Collections.emptyList();

        Set<Integer> memberIds = CollectionsUtil.toSet(dtos, ReservationDto::memberId);
        Set<Integer> facilityIds = CollectionsUtil.toSet(dtos, ReservationDto::facilityId);

        Map<Integer, Facility> reservationFacilitiesById = facilitiesByIds(facilityIds, conn);

        // Cargar todos los miembros implicados o incluir al menos el pasado por argumento
        Map<Integer, Member> reservationMembersById = membersByIds(memberIds, conn);
        if (member != null) {
            reservationMembersById.put(member.getId(), member);
        }

        return reservationsFromDtos(dtos, reservationMembersById, reservationFacilitiesById);
    }

    public static List<Reservation> fromDtos(List<ReservationDto> dtos, Facility facility, Connection conn) {
        if (dtos == null || dtos.isEmpty()) return Collections.emptyList();

        Set<Integer> memberIds = CollectionsUtil.toSet(dtos, ReservationDto::memberId);
        Set<Integer> facilityIds = CollectionsUtil.toSet(dtos, ReservationDto::facilityId);

        Map<Integer, Member> reservationMembersById = membersByIds(memberIds, conn);
        Map<Integer, Facility> reservationFacilitiesById = facilitiesByIds(facilityIds, conn);
        if (facility != null) {
            reservationFacilitiesById.put(facility.getId(), facility);
        }

        return reservationsFromDtos(dtos, reservationMembersById, reservationFacilitiesById);
    }

    private static Map<Integer, Facility> facilitiesByIds(Set<Integer> facilityIds, Connection conn) {
        if (facilityIds == null || facilityIds.isEmpty()) return Map.of();
        return CollectionsUtil.toMap(
                facilityGateway.findByIds(facilityIds, conn),
                FacilityDto::id,
                FacilityCreator::createFacility
        );
    }

    private static Map<Integer, Member> membersByIds(Set<Integer> memberIds, Connection conn) {
        if (memberIds == null || memberIds.isEmpty()) return Map.of();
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
                .map(dto -> {
                    Facility facility = reservationFacilitiesById.get(dto.facilityId());
                    Member member = reservationMembersById.get(dto.memberId());
                    // Evitar crear reservas con referencias nulas a Facility
                    if (facility == null) {
                        return null;
                    }
                    return fromDto(dto, member, facility);
                })
                .filter(Objects::nonNull)
                .toList();
    }

    public static Reservation fromDto(ReservationDto dto, Member member, Facility facility) {
        Reservation reservation = new Reservation();
        reservation.setId(dto.id());
        reservation.setFacility(facility);
        reservation.setMember(member);
        reservation.setStart(dto.start()); // <-- Asignar la fecha/hora de inicio
        reservation.setDurationHours(dto.durationHours());
        return reservation;
    }
}