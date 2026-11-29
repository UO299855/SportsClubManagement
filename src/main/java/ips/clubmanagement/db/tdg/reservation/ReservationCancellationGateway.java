package ips.clubmanagement.db.tdg.reservation;

import ips.clubmanagement.db.exception.PersistenceException;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReservationCancellationGateway {

    record CancellationDto(
            Integer id,
            Integer reservationId,
            Integer memberId,
            String reason,
            String status,
            LocalDateTime requestedAt,
            LocalDateTime resolvedAt
    ) { }

    int addVoluntaryRequest(int reservationId, int memberId, LocalDateTime requestedAt,
                            Connection conn) throws PersistenceException;

    int addCompletedForced(int reservationId, int memberId, String reason,
                           Connection conn) throws PersistenceException;

    int addCompletedForRepair(int reservationId, int memberId, int repairOrderId,
                              Connection conn) throws PersistenceException;

    int addCompletedForThirdPartyRental(int reservationId, int memberId, int facilityRentalId,
                                        Connection conn) throws PersistenceException;

    List<CancellationDto> findByReservation(int reservationId,
                                            Connection conn) throws PersistenceException;

    Optional<CancellationDto> findPending(int reservationId, int memberId,
                                          Connection conn) throws PersistenceException;

    List<CancellationDto> findByMember(int memberId,
                                       Connection conn) throws PersistenceException;

    int complete(int cancellationId, Connection conn) throws PersistenceException;

    record PendingRequestDto(Integer reservationId, Integer memberId) {}

    record DueRequestDto(Integer id, Integer facilityId, Integer reservationId, Integer memberId) {}

    List<DueRequestDto> findDueRequests(Connection conn);

    List<PendingRequestDto> findActiveRequestsForParticipant(int memberId, Connection conn);

    int expire(int cancellationId, Connection conn) throws PersistenceException;
}
