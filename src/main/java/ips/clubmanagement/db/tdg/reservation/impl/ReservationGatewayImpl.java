package ips.clubmanagement.db.tdg.reservation.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

import java.sql.Connection;
import java.util.List;
import java.util.Properties;

public class ReservationGatewayImpl implements ReservationGateway {
    private final static Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/reservation.properties");

    @Override
    public List<ReservationDto> findByMemberId(int memberId, Connection conn) {
        String query = QUERIES.getProperty("reservation.findByMemberId");
        return AppDatabase.executeQueryPojo(
                ReservationDto.class,
                query,
                conn,
                memberId
        );
    }

    @Override
    public List<ReservationDto> findByFacilityId(int facilityId, Connection conn) {
        String query = QUERIES.getProperty("reservation.findByFacilityId");
        return AppDatabase.executeQueryPojo(
                ReservationDto.class,
                query,
                conn,
                facilityId
        );
    }
}
