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
import java.util.Set;

public class ReservationCreator {

    private final static MemberGateway memberGateway = Factories.persistence.createMemberGateway();
    private final static FacilityGateway facilityGateway = Factories.persistence.createFacilityGateway();

    public static List<Reservation> fromDto(List<ReservationDto> dtos, Connection conn){
        Set<Integer> memberIds = CollectionsUtil.toSet(dtos, ReservationDto::memberId);
        Set<Integer> facilityIds = CollectionsUtil.toSet(dtos, ReservationDto::facilityId);

        List<FacilityDto> reservationFacilities = facilityGateway.findByIds(facilityIds, conn);
        List<MemberDto> reservationMembers = memberGateway.findByIds(facilityIds, conn);
    }

    private List<Member> list

    public static Reservation fromDto(ReservationDto dto, Member member, Facility facility) {
        Reservation reservation = new Reservation();
        reservation.setId(dto.id());
        reservation.setFacility(facility);
        reservation.setMember(member);
        reservation.setDurationHours(dto.durationHours());
        return reservation;
    }

}
