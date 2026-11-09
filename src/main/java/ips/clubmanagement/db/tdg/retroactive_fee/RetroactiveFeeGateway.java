package ips.clubmanagement.db.tdg.retroactive_fee;

import ips.clubmanagement.db.exception.PersistenceException;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public interface RetroactiveFeeGateway {

    record RetroactiveFeeDto(
            Integer id,
            Integer memberId,
            Integer courseId,
            LocalDate originMonth,
            LocalDate chargeMonth,
            Double amount,
            Integer receiptId
    ) {}

    List<RetroactiveFeeDto> findAll(Connection conn) throws PersistenceException;

    List<RetroactiveFeeDto> findByReceiptId(int receiptId, Connection conn) throws PersistenceException;

    List<RetroactiveFeeDto> findByMemberId(int memberId, Connection conn) throws PersistenceException;

    int insert(RetroactiveFeeDto fee, Connection conn) throws PersistenceException;

    boolean update(RetroactiveFeeDto fee, Connection conn) throws PersistenceException;

    boolean delete(int id, Connection conn) throws PersistenceException;
}
