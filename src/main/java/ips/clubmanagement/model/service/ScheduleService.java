package ips.clubmanagement.model.service;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ScheduleService {

    record TimeInterval(LocalTime startTime, LocalTime endTime) {}

    Map<Employee, List<Schedule>> schedulesByEmployee();
    Optional<TimeInterval> shiftForDate(List<Schedule> schedules,LocalDate date);
    boolean scheduleContainsDate(Schedule schedule, LocalDate date);
}
