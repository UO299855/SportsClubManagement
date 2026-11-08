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
            LocalDate inscriptionMonth,
            boolean active
    ) {}

    record WaitingMemberDto(Integer id, Integer memberId, String memberName,
                            LocalDateTime requestedAt) {}

    List<InscriptionDto> findByCourse(int courseId, Connection conn);
    List<WaitingMemberDto> findWaitingList(int courseId, Connection conn);
    int insertWaitingMember(int courseId, int memberId, Connection conn);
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
     * Finds all active inscriptions in the database.
     *
     * @param conn The database connection to use.
     * @return A list of active inscriptions.
     */
    List<InscriptionDto> findAll(Connection conn);

    /**
     * Finds every inscription, including the ones cancelled by the member.
     * This is used only to detect retroactive course fees.
     *
     * @param conn The database connection to use.
     * @return A list of all inscriptions.
     */
    List<InscriptionDto> findAllIncludingInactive(Connection conn);

    /**
     * Finds the inscription of a member in a course for a month, if it exists.
     * The inscription may be active or inactive.
     *
     * @param memberId The id of the member.
     * @param courseId The id of the course.
     * @param inscriptionMonth The first day of the inscription month.
     * @param conn The database connection to use.
     * @return The inscription if it exists.
     */
    Optional<InscriptionDto> findByMemberCourseAndMonth(
            int memberId, int courseId, LocalDate inscriptionMonth, Connection conn);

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
     * Marks an inscription as inactive. The row is kept so that a late
     * enrolment can still be detected and charged retroactively.
     *
     * @param id The id of the inscription to deactivate.
     * @param conn The database connection to use.
     * @return true if the update was successful, false otherwise.
     */
    boolean deactivate(int id, Connection conn);

    /**
     * Deletes an inscription from the database by its id.
     *
     * @param id The id of the inscription to delete.
     * @param conn The database connection to use.
     * @return true if the deletion was successful, false otherwise.
     */
    boolean delete(int id, Connection conn);
}
