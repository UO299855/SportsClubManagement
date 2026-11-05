package ips.clubmanagement.db.tdg.bank_file;

import ips.clubmanagement.db.exception.PersistenceException;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BankFileGateway {

    record BankFileDto(
            Integer id,
            Integer batchId,
            Integer receiptId,
            String fileName,
            LocalDateTime createdAt
    ) {}

    /**
     * Finds every generated bank file row.
     *
     * @param conn The database connection to use.
     * @return A list with every receipt/file pair.
     */
    List<BankFileDto> findAll(Connection conn) throws PersistenceException;

    /**
     * Finds the bank files generated for a batch.
     *
     * @param batchId The id of the batch.
     * @param conn The database connection to use.
     * @return A list with the rows of the batch.
     */
    List<BankFileDto> findByBatchId(int batchId, Connection conn) throws PersistenceException;

    /**
     * Finds the bank file that contains a receipt.
     *
     * @param receiptId The id of the receipt.
     * @param conn The database connection to use.
     * @return An Optional containing the row if found.
     */
    Optional<BankFileDto> findByReceiptId(int receiptId, Connection conn) throws PersistenceException;

    /**
     * Inserts a receipt/file relation.
     *
     * @param bankFile The row to insert.
     * @param conn The database connection to use.
     * @return The id generated for the new row.
     */
    int insert(BankFileDto bankFile, Connection conn) throws PersistenceException;
}
