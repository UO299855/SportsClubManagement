package clubmanagement.model.service.schedule;

import clubmanagement.model.BusinessException;
import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.Schedule;
import clubmanagement.model.type.TimeInterval;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ScheduleService {

    Map<Employee, List<Schedule>> schedulesByEmployee();
    Optional<TimeInterval> shiftForDate(List<Schedule> employeeSchedules, LocalDate date);
    Optional<TimeInterval> shiftForDate(Schedule schedule, LocalDate date);
    List<TimeInterval> allShiftsForDate(List<Schedule> teamSchedules, LocalDate date);
    boolean scheduleContainsDate(Schedule schedule, LocalDate date);
    void checkWorkCoverage(List<Schedule> teamMemberSchedules) throws BusinessException;

    //El modificarSchedule y addSchedule se hacen en el service de Employee,
    // ya que el schedule está siempre asignado a un empleado
}
