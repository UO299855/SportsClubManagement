package ips.clubmanagement.team;

import ips.clubmanagement.db.tdg.schedule.ScheduleGateway.ScheduleDto;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.ShiftType;
import ips.clubmanagement.model.entity.creation.ScheduleCreator;
import ips.clubmanagement.model.service.schedule.impl.ScheduleServiceImpl;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleCoverageTest {

    private static final LocalTime EIGHT = LocalTime.of(8, 0);
    private static final LocalTime TWELVE = LocalTime.of(12, 0);

    private final ScheduleServiceImpl service = new ScheduleServiceImpl();
    private final LocalDate today = LocalDate.now();
    private final LocalDate farFuture = today.plusYears(1);

    private Schedule schedule(ShiftType shift, LocalTime weekdayStart, LocalDate from, LocalDate to) {
        ScheduleDto dto = new ScheduleDto(null, null, from, to, shift.name(),
                weekdayStart, weekdayStart, weekdayStart, weekdayStart, weekdayStart, weekdayStart,
                null);
        return ScheduleCreator.createSchedule(dto, null);
    }

    @Test
    void horizonIsNinetyDays() {
        assertEquals(90, Schedule.CHECK_TIME_HORIZON);
    }

    @Test
    void openingAndClosingTimesAreEightAndTwenty() {
        assertEquals(LocalTime.of(8, 0), Schedule.OPENING_TIME);
        assertEquals(LocalTime.of(20, 0), Schedule.CLOSING_TIME);
    }

    @Test
    void twoEmployeesCoveringFullDayPass() {
        List<Schedule> team = List.of(
                schedule(ShiftType.FULL_TIME, EIGHT, today.minusDays(1), farFuture),
                schedule(ShiftType.FULL_TIME, TWELVE, today.minusDays(1), farFuture));

        assertDoesNotThrow(() -> service.checkWorkCoverage(team));
    }

    @Test
    void emptyTeamIsRejected() {
        assertThrows(BusinessException.class, () -> service.checkWorkCoverage(List.of()));
    }

    @Test
    void gapBetweenSixteenAndTwentyIsRejected() {
        List<Schedule> team = List.of(
                schedule(ShiftType.FULL_TIME, EIGHT, today.minusDays(1), farFuture),
                schedule(ShiftType.HALF_TIME, TWELVE, today.minusDays(1), farFuture));

        assertThrows(BusinessException.class, () -> service.checkWorkCoverage(team));
    }


    @Test
    void coverageMustStartAtToday() {

        LocalDate firstRequiredDay = today;

        // Los domingos no requieren cobertura
        if (firstRequiredDay.getDayOfWeek() == DayOfWeek.SUNDAY) {
            firstRequiredDay = firstRequiredDay.plusDays(1);
        }

        // Dejamos sin cubrir el primer día obligatorio
        LocalDate start = firstRequiredDay.plusDays(1);

        List<Schedule> team = List.of(
                schedule(ShiftType.FULL_TIME, EIGHT, start, farFuture),
                schedule(ShiftType.FULL_TIME, TWELVE, start, farFuture)
        );

        assertThrows(BusinessException.class,
                () -> service.checkWorkCoverage(team));
    }


    @Test
    void uncoveredDayAtEndOfHorizonIsRejected() {
        LocalDate lastDay = today.plusDays(Schedule.CHECK_TIME_HORIZON - 1);
        while (lastDay.getDayOfWeek() == DayOfWeek.SUNDAY) {
            lastDay = lastDay.minusDays(1);
        }
        LocalDate gapDay = lastDay;

        List<Schedule> team = List.of(
                schedule(ShiftType.FULL_TIME, EIGHT, today.minusDays(1), gapDay.minusDays(1)),
                schedule(ShiftType.FULL_TIME, TWELVE, today.minusDays(1), gapDay.minusDays(1)),
                schedule(ShiftType.FULL_TIME, EIGHT, gapDay.plusDays(1), farFuture),
                schedule(ShiftType.FULL_TIME, TWELVE, gapDay.plusDays(1), farFuture));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.checkWorkCoverage(team));
        assertTrue(ex.getMessage().contains(
                gapDay.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))));
    }

    @Test
    void gapAfterHorizonIsIgnored() {
        LocalDate lastDayInHorizon = today.plusDays(Schedule.CHECK_TIME_HORIZON - 1);
        List<Schedule> team = List.of(
                schedule(ShiftType.FULL_TIME, EIGHT, today.minusDays(1), lastDayInHorizon),
                schedule(ShiftType.FULL_TIME, TWELVE, today.minusDays(1), lastDayInHorizon));

        assertDoesNotThrow(() -> service.checkWorkCoverage(team));
    }
}