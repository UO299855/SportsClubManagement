package ips.clubmanagement.db.tdg.receipt;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ReceiptGateway {
    record ReceiptDto(
            Integer id,
            Integer memberId,
            LocalDate emissionDate,
            LocalDate valueDate,
            Double amount,
            String status
    ) {
        /**
         * Constructor de compatibilidad con el modelo anterior (un recibo por cursillo).
         * El curso se guarda ahora en receipt_course, no en el recibo.
         */
        public ReceiptDto(
                Integer id,
                Integer courseId,
                Integer memberId,
                LocalDate emissionDate,
                LocalDate valueDate,
                Double amount,
                String status) {
            this(id, memberId, emissionDate, valueDate, amount, status);
        }
    }

    /**
     * Finds a receipt by its id.
     *
     * @param id The id of the receipt to find.
     * @param conn The database connection to use.
     * @return An Optional containing the receipt if found, or empty if not found.
     */
    Optional<ReceiptDto> findById(int id, Connection conn);

    /**
     * Finds the receipt of a member for a given value date (month).
     *
     * @param memberId The id of the member.
     * @param valueDate The value date of the receipt.
     * @param conn The database connection to use.
     * @return An Optional containing the receipt if found, or empty if not found.
     */
    Optional<ReceiptDto> findByMemberAndValueDate(int memberId, LocalDate valueDate, Connection conn);

    /**
     * Finds all receipts in the database.
     *
     * @param conn The database connection to use.
     * @return A list of all receipts.
     */
    List<ReceiptDto> findAll(Connection conn);

    List<ReceiptDto> findInTimeInterval(LocalDate start, LocalDate end, Connection conn);

    /**
     * Inserts a new receipt into the database.
     *
     * @param receipt The receipt to insert.
     * @param conn The database connection to use.
     * @return The id generated for the new receipt.
     */
    int insert(ReceiptDto receipt, Connection conn);

    /**
     * Updates an existing receipt in the database.
     *
     * @param receipt The receipt to update.
     * @param conn The database connection to use.
     * @return true if the update was successful, false otherwise.
     */
    boolean update(ReceiptDto receipt, Connection conn);

    /**
     * Deletes a receipt from the database by its id.
     *
     * @param id The id of the receipt to delete.
     * @param conn The database connection to use.
     * @return true if the deletion was successful, false otherwise.
     */
    boolean delete(int id, Connection conn);

}
