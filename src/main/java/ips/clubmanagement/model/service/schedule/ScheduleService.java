package ips.clubmanagement.model.service.schedule;

import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ScheduleService {

    record TimeInterval(LocalTime startTime, LocalTime endTime) implements Comparable<TimeInterval>{
        public boolean contains(LocalTime time) {
            if (time == null || startTime == null || endTime == null) {
                return false;
            }
            // Does not contain midnight
            if (!startTime.isAfter(endTime)) {
                return !time.isBefore(startTime) && !time.isAfter(endTime);
            }
            // Contains midnight
            return !time.isBefore(startTime) || !time.isAfter(endTime);
        }

        public boolean containsNotLast(LocalTime time) {
            return this.contains(time) && !time.equals(this.endTime);
        }

        @Override
        public int compareTo(TimeInterval o) {
            return this.startTime.compareTo(o.startTime);
        }
    }

    Map<Employee, List<Schedule>> schedulesByEmployee();
    Optional<TimeInterval> shiftForDate(List<Schedule> employeeSchedules,LocalDate date);
    Optional<TimeInterval> shiftForDate(Schedule schedule, LocalDate date);
    List<TimeInterval> allShiftsForDate(List<Schedule> teamSchedules, LocalDate date);
    boolean scheduleContainsDate(Schedule schedule, LocalDate date);
    void checkWorkCoverage(List<Schedule> teamMemberSchedules) throws BusinessException;

    //El modificarSchedule y addSchedule se hacen en el service de Employee,
    // ya que el schedule está siempre asignado a un empleado
}
