package ips.clubmanagement.db.tdg.inscription;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface InscriptionGateway {

    record InscriptionDto(
            Integer id,
            Integer memberId,
            Integer courseId,
            LocalDate inscriptionDate,
            LocalDate inscriptionMonth
    ) {}

    record WaitingMemberDto(Integer id, Integer memberId, String memberName,
                            LocalDateTime requestedAt) {}

    List<InscriptionDto> findByCourseAndMonth(int courseId, LocalDate month, Connection conn);
    List<WaitingMemberDto> findWaitingList(int courseId, LocalDate month, Connection conn);
    int insertWaitingMember(int courseId, int memberId, LocalDate month, Connection conn);
    boolean deleteWaitingMember(int id, Connection conn);

    /**
     * Finds an inscription by its id.
     *
     * @param id The id of the inscription to find.
     * @param conn The database connection to use.
     * @return An Optional containing the inscription if found, or empty if not found.
     */
    Optional<InscriptionDto> findById(int id, Connection conn);

    /**
     * Finds all inscriptions in the database.
     *
     * @param conn The database connection to use.
     * @return A list of all inscriptions.
     */
    List<InscriptionDto> findAll(Connection conn);

    /**
     * Inserts a new inscription into the database.
     *
     * @param inscription The inscription to insert.
     * @param conn The database connection to use.
     * @return The id generated for the new inscription.
     */
    int insert(InscriptionDto inscription, Connection conn);

    /**
     * Updates an existing inscription in the database.
     *
     * @param inscription The inscription to update.
     * @param conn The database connection to use.
     * @return true if the update was successful, false otherwise.
     */
    boolean update(InscriptionDto inscription, Connection conn);

    /**
     * Deletes an inscription from the database by its id.
     *
     * @param id The id of the inscription to delete.
     * @param conn The database connection to use.
     * @return true if the deletion was successful, false otherwise.
     */
    boolean delete(int id, Connection conn);
}
