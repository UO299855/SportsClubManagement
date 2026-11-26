package ips.clubmanagement.db.tdg.income.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.income.IncomeGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

import java.sql.Connection;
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
}
