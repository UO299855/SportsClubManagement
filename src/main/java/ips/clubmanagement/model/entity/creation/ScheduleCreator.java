package ips.clubmanagement.model.entity.creation;

import ips.clubmanagement.db.tdg.schedule.ScheduleGateway.ScheduleDto;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.ShiftType;

import java.time.DayOfWeek;

public class ScheduleCreator {

    public static Schedule createSchedule(ScheduleDto dto, Employee employee) {
        Schedule schedule = new Schedule();
        schedule.setEmployee(employee);
        schedule.setId(dto.id());
        schedule.setStartDate(dto.startDate());
        schedule.setEndDate(dto.endDate());
        schedule.setShiftType(ShiftType.valueOf(dto.shiftType()));

        schedule.setStartTime(DayOfWeek.MONDAY, dto.mondayStart());
        schedule.setStartTime(DayOfWeek.TUESDAY, dto.tuesdayStart());
        schedule.setStartTime(DayOfWeek.WEDNESDAY, dto.wednesdayStart());
        schedule.setStartTime(DayOfWeek.THURSDAY, dto.thursdayStart());
        schedule.setStartTime(DayOfWeek.FRIDAY, dto.fridayStart());
        schedule.setStartTime(DayOfWeek.SATURDAY, dto.saturdayStart());
        schedule.setStartTime(DayOfWeek.SUNDAY, dto.sundayStart());
        return schedule;
    }
}
