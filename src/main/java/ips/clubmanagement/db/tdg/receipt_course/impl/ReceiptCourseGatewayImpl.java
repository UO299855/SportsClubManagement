package ips.clubmanagement.db.tdg.receipt_course.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.receipt_course.ReceiptCourseGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

import java.sql.Connection;
import java.util.List;
import java.util.Properties;

public class ReceiptCourseGatewayImpl implements ReceiptCourseGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/receiptCourse.properties");

    @Override
    public List<ReceiptCourseDto> findAll(Connection conn) {
        String query = QUERIES.getProperty("receiptCourse.findAll");
        return AppDatabase.executeQueryPojo(ReceiptCourseDto.class, query, conn);
    }

    @Override
    public List<ReceiptCourseDto> findByReceiptId(int receiptId, Connection conn) {
        String query = QUERIES.getProperty("receiptCourse.findByReceiptId");
        return AppDatabase.executeQueryPojo(ReceiptCourseDto.class, query, conn, receiptId);
    }

    @Override
    public int insert(ReceiptCourseDto line, Connection conn) {
        String query = QUERIES.getProperty("receiptCourse.insert");
        return AppDatabase.executeInsert(query, conn,
                line.receiptId(),
                line.courseId(),
                line.amount()
        );
    }
}
