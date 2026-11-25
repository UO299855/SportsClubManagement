package ips.clubmanagement.model.service.reservation.impl.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.List;

public class ResolvePendingCancellations implements Command<Integer> {

    @Override
    public Integer execute(Connection conn) {
        var cancellations = Factories.persistence.createReservationCancellationGateway();
        var reservations = Factories.persistence.createReservationGateway();
        int resolved = 0;
        int lockedFacility = -1;
        for (var request : cancellations.findDueRequests(conn)) {
            if (lockedFacility != request.facilityId()) {
                lockedFacility = request.facilityId();
                reservations.lockForBooking(lockedFacility, List.of(), conn);
            }
            if (cancellations.expire(request.id(), conn) == 1) {
                if (reservations.removeMember(request.reservationId(), request.memberId(), conn) != 1) {
                    throw new BusinessException("No se ha podido dar de baja al solicitante de la reserva "
                            + request.reservationId());
                }
                resolved++;
            }
        }
        return resolved;
    }
}
