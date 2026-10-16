package ips.clubmanagement.model.service.employee.validators;

import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Schedule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class TeamCoverageValidator {

    public static void validate(LocalDate start, LocalDate end, List<Schedule> schedules) {
        //Si las jornadas son las mismas, solo se necesita comprobar una semana. Las demás semanas serán iguales.
        //Solo si las jornadas cambian (alguna empieza o termina), se debe volver a comprobar.
        List<LocalDate> dates = new ArrayList<>(); // Lista de fechas donde las jornadas cambian (inicio o fin de schedule)
        dates.add(start);
        for (Schedule schedule : schedules) { //Guardamos inicio y fin de todas los schedules (en el rango de fechas)
            if (schedule.getStartDate().isAfter(start) && !schedule.getStartDate().isAfter(end)) {
                if (!dates.contains(schedule.getStartDate())) {
                    dates.add(schedule.getStartDate());
                }
            }
            if (!schedule.getEndDate().isBefore(start) && schedule.getEndDate().isBefore(end)) {
                LocalDate nextDay = schedule.getEndDate().plusDays(1);
                if (!dates.contains(nextDay)) {
                    dates.add(nextDay); //Añadimos el día siguiente al fin del schedule, que es cuando cambia la jornada
                }
            }
        }
        dates.sort(Comparator.naturalOrder()); //Las ordenamos
        for (int i = 0; i < dates.size(); i++) {
            LocalDate segmentEnd = end; //ultima posicion
            if (i + 1 < dates.size()) //no estamos en la ultima pos
                //El final del "segmento" es el día anterior al siguiente cambio de jornada
                segmentEnd = dates.get(i + 1).minusDays(1);

            LocalDate date = dates.get(i);
            //Revisamos como maximo 7 dias del "segmento", ya que luego se repetirá lo mismo
            for (int day = 0; day < 7 && !date.isAfter(segmentEnd); day++) {
                if (date.getDayOfWeek() != DayOfWeek.SUNDAY) {
                    validateDay(date, schedules);
                }
                if (date.equals(segmentEnd)) break; //Terminamos si llegamos al final del segmento
                date = date.plusDays(1); //Pasamos a revisar el siguiente día
            }
        }
    }

    private static void validateDay(LocalDate date, List<Schedule> schedules) {
        List<Schedule> workingSchedules = new ArrayList<>();
        for (Schedule schedule : schedules) {
            if (!date.isBefore(schedule.getStartDate()) && !date.isAfter(schedule.getEndDate())
                    && schedule.getStartTime(date.getDayOfWeek()) != null) {
                workingSchedules.add(schedule);
            }
        }
        //Ordenar por hora de inicio
        workingSchedules.sort((first, second) -> {
            LocalTime firstStart = first.getStartTime(date.getDayOfWeek());
            LocalTime secondStart = second.getStartTime(date.getDayOfWeek());
            return firstStart.compareTo(secondStart);
        });

        LocalTime coveredUntil = Schedule.OPENING_TIME; //Variable para ver hasta cuando esta cubierto
        for (Schedule schedule : workingSchedules) {
            LocalTime shiftStart = schedule.getStartTime(date.getDayOfWeek());
            if (shiftStart.isAfter(coveredUntil)) break; //El turno empieza despues de q ya no este cubierto: HUECO
            LocalTime shiftEnd = shiftStart.plusHours(schedule.getShiftType().durationHours);
            //Si el turno termina despues de lo que ya estaba cubierto, actualizamos coveredUntil:
            if (shiftEnd.isAfter(coveredUntil)) coveredUntil = shiftEnd;
            //Si ya cubrimos hasta el cierre, no hace falta seguir revisando
            if (! coveredUntil.isBefore(Schedule.CLOSING_TIME)) return;
        }

        throw new BusinessException("El equipo se quedaría sin personal el "
                + date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                + " a las " + coveredUntil + ". Debe cubrir todo el horario del club.");
    }
}
