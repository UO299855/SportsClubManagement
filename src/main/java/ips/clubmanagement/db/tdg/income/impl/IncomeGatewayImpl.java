package ips.clubmanagement.db.tdg.income.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.income.IncomeGateway;
import ips.clubmanagement.db.util.PropertiesUtil;
import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.ScalarHandler;
import ips.clubmanagement.db.exception.PersistenceException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Properties;

public class IncomeGatewayImpl implements IncomeGateway {

    private static final String QUERIES_FILE = "src/main/resources/queries/income.properties";
    private static final Properties QUERIES = PropertiesUtil.loadFromFile(QUERIES_FILE);

    @Override
    public List<ForeseenIncomeDto> findInTimeInterval(LocalDate start, LocalDate end, Connection conn) {
        var startTime = start.atStartOfDay();
        var endTime = end.atTime(23,59,59);

        String query = QUERIES.getProperty("income.findInTimeInterval");

        return AppDatabase.executeQueryPojo(
                ForeseenIncomeDto.class,
                query,
                conn,
                startTime,
                endTime);
    }

    @Override
    public List<IncomeMadeDto> findMade(int foreseenId, Connection conn) {
        String query = QUERIES.getProperty("income.findMade");
        return AppDatabase.executeQueryPojo(
                IncomeMadeDto.class,
                query,
                conn,
                foreseenId);
    }

    @Override
    public boolean hasRepairRentalIncome(int rentalId, Connection conn) {
        try {
            Number count = new QueryRunner().query(conn, QUERIES.getProperty("income.hasRepairRental"),
                    new ScalarHandler<Number>(), rentalId);
            return count.intValue() > 0;
        } catch (SQLException exception) {
            throw new PersistenceException(exception);
        }
    }

    @Override
    public int addRepairRentalIncome(int rentalId, Connection conn) {
        return AppDatabase.executeInsert(QUERIES.getProperty("income.addRepairRental"), conn, rentalId);
    }

    @Override
    public void addMovement(int foreseenId, String description, BigDecimal amount, Connection conn) {
        AppDatabase.executeUpdate(QUERIES.getProperty("income.addMovement"), conn, foreseenId, description, amount);
    }

    @Override
    public boolean hasRentalRefundIncome(String type, int rentalId, Connection conn) {
        try {
            Number count = new QueryRunner().query(conn, QUERIES.getProperty("income.hasRentalRefund"),
                    new ScalarHandler<Number>(), type, rentalId);
            return count.intValue() > 0;
        } catch (SQLException exception) {
            throw new PersistenceException(exception);
        }
    }

    @Override
    public int addRentalRefundIncome(String type, int rentalId, Connection conn) {
        return AppDatabase.executeInsert(QUERIES.getProperty("income.addRentalRefund"), conn, type, rentalId);
    }
}
