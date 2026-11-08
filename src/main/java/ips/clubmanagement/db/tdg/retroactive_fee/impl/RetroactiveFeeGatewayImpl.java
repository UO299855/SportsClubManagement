package ips.clubmanagement.db.tdg.retroactive_fee.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.retroactive_fee.RetroactiveFeeGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

import java.sql.Connection;
import java.util.List;
import java.util.Properties;

public class RetroactiveFeeGatewayImpl implements RetroactiveFeeGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/retroactive_fee.properties");

    @Override
    public List<RetroactiveFeeDto> findAll(Connection conn) {
        return AppDatabase.executeQueryPojo(RetroactiveFeeDto.class,
                QUERIES.getProperty("retroactiveFee.findAll"), conn);
    }

    @Override
    public List<RetroactiveFeeDto> findByReceiptId(int receiptId, Connection conn) {
        return AppDatabase.executeQueryPojo(RetroactiveFeeDto.class,
                QUERIES.getProperty("retroactiveFee.findByReceiptId"), conn, receiptId);
    }

    @Override
    public List<RetroactiveFeeDto> findByMemberId(int memberId, Connection conn) {
        return AppDatabase.executeQueryPojo(RetroactiveFeeDto.class,
                QUERIES.getProperty("retroactiveFee.findByMemberId"), conn, memberId);
    }

    @Override
    public int insert(RetroactiveFeeDto fee, Connection conn) {
        return AppDatabase.executeInsert(QUERIES.getProperty("retroactiveFee.insert"), conn,
                fee.memberId(),
                fee.courseId(),
                fee.originMonth(),
                fee.chargeMonth(),
                fee.amount(),
                fee.receiptId()
        );
    }

    @Override
    public boolean update(RetroactiveFeeDto fee, Connection conn) {
        int rowsAffected = AppDatabase.executeUpdate(
                QUERIES.getProperty("retroactiveFee.update"), conn,
                fee.memberId(),
                fee.courseId(),
                fee.originMonth(),
                fee.chargeMonth(),
                fee.amount(),
                fee.receiptId(),
                fee.id()
        );
        return rowsAffected > 0;
    }

    @Override
    public boolean delete(int id, Connection conn) {
        int rowsAffected = AppDatabase.executeUpdate(
                QUERIES.getProperty("retroactiveFee.delete"), conn, id);
        return rowsAffected > 0;
    }
}
