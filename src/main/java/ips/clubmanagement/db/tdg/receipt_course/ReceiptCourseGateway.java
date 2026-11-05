package ips.clubmanagement.db.tdg.receipt_course;

import ips.clubmanagement.db.exception.PersistenceException;

import java.sql.Connection;
import java.util.List;

public interface ReceiptCourseGateway {

    record ReceiptCourseDto(
            Integer id,
            Integer receiptId,
            Integer courseId,
            Double amount
    ) {}

    /**
     * Finds all the courses included in receipts.
     *
     * @param conn The database connection to use.
     * @return A list with every receipt/course line.
     */
    List<ReceiptCourseDto> findAll(Connection conn) throws PersistenceException;

    /**
     * Finds the courses included in a receipt.
     *
     * @param receiptId The id of the receipt.
     * @param conn The database connection to use.
     * @return A list with the lines of the receipt.
     */
    List<ReceiptCourseDto> findByReceiptId(int receiptId, Connection conn) throws PersistenceException;

    /**
     * Inserts a new receipt/course line.
     *
     * @param line The line to insert.
     * @param conn The database connection to use.
     * @return The id generated for the new line.
     */
    int insert(ReceiptCourseDto line, Connection conn) throws PersistenceException;
}
