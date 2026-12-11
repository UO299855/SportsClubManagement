package clubmanagement.team;

import clubmanagement.db.tdg.schedule.ScheduleGateway.ScheduleDto;
import clubmanagement.model.BusinessException;
import clubmanagement.model.entity.Schedule;
import clubmanagement.model.entity.ShiftType;
import clubmanagement.model.entity.creation.ScheduleCreator;
import clubmanagement.model.service.schedule.impl.ScheduleServiceImpl;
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

}