package ips.clubmanagement.db.tdg.reservation.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

import java.sql.Connection;
import java.time.LocalDate;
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

    @Override
    public List<ReservationDto> findInInterval(LocalDate start, LocalDate end, Connection conn) {
        var startTime = start.atStartOfDay();
        var endTime = end.atTime(23, 59,59);

        String query = QUERIES.getProperty("reservation.findInInterval");
        return AppDatabase.executeQueryPojo(
                ReservationDto.class,
                query,
                conn,
                startTime,
                endTime
        );
    }
}
