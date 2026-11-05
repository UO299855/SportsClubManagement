package ips.clubmanagement.db.tdg.receipt_batch;

import ips.clubmanagement.db.exception.PersistenceException;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReceiptBatchGateway {

    record ReceiptBatchDto(
            Integer id,
            LocalDateTime createdAt
    ) {}

    record ReceiptBatchItemDto(
            Integer batchId,
            Integer receiptId
    ) {}

    /**
     * Finds a receipt batch by its id.
     *
     * @param id The id of the batch to find.
     * @param conn The database connection to use.
     * @return An Optional containing the batch if found, or empty if not found.
     */
    Optional<ReceiptBatchDto> findById(int id, Connection conn) throws PersistenceException;

    /**
     * Finds all receipt batches in the database.
     *
     * @param conn The database connection to use.
     * @return A list of all receipt batches, newest first.
     */
    List<ReceiptBatchDto> findAll(Connection conn) throws PersistenceException;

    /**
     * Inserts a new receipt batch into the database.
     *
     * @param batch The batch to insert.
     * @param conn The database connection to use.
     * @return The id generated for the new batch.
     */
    int insert(ReceiptBatchDto batch, Connection conn) throws PersistenceException;

    /**
     * Finds all the items (receipt assignments) in the database.
     *
     * @param conn The database connection to use.
     * @return A list with every batch/receipt pair.
     */
    List<ReceiptBatchItemDto> findAllItems(Connection conn) throws PersistenceException;

    /**
     * Finds the receipts included in a batch.
     *
     * @param batchId The id of the batch.
     * @param conn The database connection to use.
     * @return A list with the items of the batch.
     */
    List<ReceiptBatchItemDto> findItemsByBatchId(int batchId, Connection conn) throws PersistenceException;

    /**
     * Finds the batch that contains a receipt, if any.
     *
     * @param receiptId The id of the receipt.
     * @param conn The database connection to use.
     * @return An Optional containing the item if the receipt is already in a batch.
     */
    Optional<ReceiptBatchItemDto> findItemByReceiptId(int receiptId, Connection conn) throws PersistenceException;

    /**
     * Adds a receipt to a batch.
     *
     * @param item The batch/receipt pair to insert.
     * @param conn The database connection to use.
     * @return true if the item was inserted, false otherwise.
     */
    boolean insertItem(ReceiptBatchItemDto item, Connection conn) throws PersistenceException;
}
