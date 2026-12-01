package ips.clubmanagement.schedule.business;

import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.ShiftType;
import ips.clubmanagement.model.service.schedule.impl.ScheduleServiceImpl;
import ips.clubmanagement.model.type.TimeInterval;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests de negocio de horarios y disponibilidad.
 *
 * No usan gateways ni servicios de persistencia: los horarios se proporcionan
 * como mocks para probar únicamente las reglas del dominio.
 */
class ScheduleAvailabilityBusinessTest {

    private final ScheduleServiceImpl scheduleService = new ScheduleServiceImpl();

    @Test
    void scheduleContainsDateIncludesBothBoundsAndRejectsNulls() {
        LocalDate start = LocalDate.of(2026, 3, 10);
        LocalDate end = LocalDate.of(2026, 3, 20);
        Schedule schedule = scheduleBetween(start, end);

        assertTrue(scheduleService.scheduleContainsDate(schedule, start));
        assertTrue(scheduleService.scheduleContainsDate(schedule, end));
        assertFalse(scheduleService.scheduleContainsDate(schedule, start.minusDays(1)));
        assertFalse(scheduleService.scheduleContainsDate(schedule, end.plusDays(1)));
        assertFalse(scheduleService.scheduleContainsDate(schedule, null));
    }

    @Test
    void shiftForDateReturnsConfiguredShiftForThatDay() {
        LocalDate date = LocalDate.of(2026, 3, 11);
        Schedule schedule = scheduleBetween(date.minusDays(1), date.plusDays(1));
        when(schedule.getShiftType()).thenReturn(ShiftType.HALF_TIME);
        when(schedule.getStartTime(DayOfWeek.WEDNESDAY)).thenReturn(LocalTime.of(12, 0));

        assertEquals(
                new TimeInterval(LocalTime.of(12, 0), LocalTime.of(16, 0)),
                scheduleService.shiftForDate(schedule, date).orElseThrow()
        );
    }

    @Test
    void shiftForDateIsEmptyOutsideScheduleOrOnDayOff() {
        LocalDate date = LocalDate.of(2026, 3, 11);
        Schedule schedule = scheduleBetween(date.minusDays(1), date.plusDays(1));
        when(schedule.getShiftType()).thenReturn(ShiftType.FULL_TIME);
        when(schedule.getStartTime(DayOfWeek.WEDNESDAY)).thenReturn(null);

        assertTrue(scheduleService.shiftForDate(schedule, date).isEmpty());
        assertTrue(scheduleService.shiftForDate(schedule, date.plusDays(10)).isEmpty());
    }

    @Test
    void allShiftsForDateIgnoresSchedulesWithoutShiftThatDay() {
        LocalDate date = LocalDate.of(2026, 3, 11);
        Schedule morning = mockSchedule(date.minusDays(1), date.plusDays(1),
                ShiftType.HALF_TIME, LocalTime.of(8, 0));
        Schedule dayOff = scheduleBetween(date.minusDays(1), date.plusDays(1));
        when(dayOff.getShiftType()).thenReturn(ShiftType.FULL_TIME);
        when(dayOff.getStartTime(DayOfWeek.WEDNESDAY)).thenReturn(null);

        assertEquals(
                List.of(new TimeInterval(LocalTime.of(8, 0), LocalTime.of(12, 0))),
                scheduleService.allShiftsForDate(List.of(morning, dayOff), date)
        );
    }

    @Test
    void coverageAcceptsOverlappingShiftsFromOpeningToClosing() {
        LocalDate from = LocalDate.now().minusDays(1);
        LocalDate to = LocalDate.now().plusDays(Schedule.CHECK_TIME_HORIZON);
        Schedule morning = mockSchedule(from, to, ShiftType.FULL_TIME, Schedule.OPENING_TIME);
        Schedule afternoon = mockSchedule(from, to, ShiftType.FULL_TIME, LocalTime.NOON);

        scheduleService.checkWorkCoverage(List.of(morning, afternoon));
    }

    @Test
    void coverageRejectsGapBeforeClosingTime() {
        LocalDate from = LocalDate.now().minusDays(1);
        LocalDate to = LocalDate.now().plusDays(Schedule.CHECK_TIME_HORIZON);
        Schedule morning = mockSchedule(from, to, ShiftType.FULL_TIME, Schedule.OPENING_TIME);
        Schedule shortAfternoon = mockSchedule(from, to, ShiftType.HALF_TIME, LocalTime.NOON);

        assertThrows(BusinessException.class,
                () -> scheduleService.checkWorkCoverage(List.of(morning, shortAfternoon)));
    }

    @Test
    void availabilityReturnsFreeIntervalsAfterMergingOverlappingReservations() {
        TimeInterval opening = new TimeInterval(LocalTime.of(8, 0), LocalTime.of(20, 0));
        List<TimeInterval> occupied = List.of(
                new TimeInterval(LocalTime.of(9, 0), LocalTime.of(12, 0)),
                new TimeInterval(LocalTime.of(11, 0), LocalTime.of(15, 0)),
                new TimeInterval(LocalTime.of(17, 0), LocalTime.of(18, 0))
        );

        assertEquals(
                List.of(
                        new TimeInterval(LocalTime.of(8, 0), LocalTime.of(9, 0)),
                        new TimeInterval(LocalTime.of(15, 0), LocalTime.of(17, 0)),
                        new TimeInterval(LocalTime.of(18, 0), LocalTime.of(20, 0))
                ),
                opening.getFreeIntervals(occupied)
        );
    }

    @Test
    void availabilityIsEmptyWhenTheWholeOpeningIsOccupied() {
        TimeInterval opening = new TimeInterval(LocalTime.of(8, 0), LocalTime.of(20, 0));

        assertTrue(opening.getFreeIntervals(
                List.of(new TimeInterval(LocalTime.of(8, 0), LocalTime.of(20, 0)))
        ).isEmpty());
    }

    private Schedule scheduleBetween(LocalDate start, LocalDate end) {
        Schedule schedule = mock(Schedule.class);
        when(schedule.getStartDate()).thenReturn(start);
        when(schedule.getEndDate()).thenReturn(end);
        return schedule;
    }

    private Schedule mockSchedule(LocalDate start, LocalDate end,
                                   ShiftType shiftType, LocalTime startTime) {
        Schedule schedule = scheduleBetween(start, end);
        when(schedule.getShiftType()).thenReturn(shiftType);
        when(schedule.getStartTime(any(DayOfWeek.class))).thenReturn(startTime);
        return schedule;
    }
}
