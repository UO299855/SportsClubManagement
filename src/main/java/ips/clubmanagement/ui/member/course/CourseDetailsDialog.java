package ips.clubmanagement.ui.member.course;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.entity.MemberCourseStatus;
import ips.clubmanagement.model.service.course.CourseService;
import ips.clubmanagement.model.service.course.CourseService.MemberCourse;

import javax.swing.*;
import java.awt.Component;
import java.awt.GridLayout;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Diálogo utilitario para mostrar la información detallada de un cursillo.
 */
public final class CourseDetailsDialog {

    private CourseDetailsDialog() {
        // Clase de utilidades estática; no instanciable
    }

    /**
     * Muestra la información del curso (modo lectura/general).
     *
     * @param parentComponent Componente sobre el que se centra el modal (puede ser null).
     * @param course          El cursillo a consultar.
     */
    public static void show(Component parentComponent, Course course) {
        show(parentComponent, course, null, null);
    }

    /**
     * Muestra la información del curso con los datos del estado del miembro.
     * Si 'member' o 'courseService' son null, muestra solo la información base del curso.
     *
     * @param parentComponent Componente sobre el que se centra el modal (puede ser null).
     * @param course          El cursillo a consultar.
     * @param member          El miembro actual (opcional, puede ser null).
     * @param courseService   El servicio de cursos para consultar el estado del miembro (opcional, puede ser null).
     */
    public static void show(Component parentComponent, Course course, Member member, CourseService courseService) {
        if (course == null) {
            return;
        }

        JPanel detailsPanel = new JPanel(new GridLayout(0, 2, 10, 6));

        // Formato de días y horario
        String daysText = getFormattedDays(course);
        String scheduleText = getFormattedSchedule(course, daysText);

        // 1. Información estática / genérica del curso
        addDetailRow(detailsPanel, "Cursillo:", course.getName());
        addDetailRow(detailsPanel, "Horario:", scheduleText);
        addDetailRow(detailsPanel, "Deporte:", course.getSport());
        addDetailRow(detailsPanel, "Instalación:", course.getFacility() != null ? course.getFacility().getName() : null);
        addDetailRow(detailsPanel, "Entrenador:", course.getTrainer() != null ? course.getTrainer().getName() : null);
        addDetailRow(detailsPanel, "Inicio:", course.getStartDate() != null ? course.getStartDate().toString() : null);
        addDetailRow(detailsPanel, "Fin:", course.getEndDate() != null ? course.getEndDate().toString() : null);
        addDetailRow(detailsPanel, "Días:", daysText);
        addDetailRow(detailsPanel, "Descripción:", course.getDescription());

        // 2. Información dinámica basada en la relación con el miembro (si aplica)
        if (member != null && courseService != null) {
            appendMemberSpecificDetails(detailsPanel, course, member, courseService);
        }

        JOptionPane.showMessageDialog(
                parentComponent,
                detailsPanel,
                "Información del cursillo",
                JOptionPane.PLAIN_MESSAGE
        );
    }

    private static void appendMemberSpecificDetails(JPanel panel, Course course, Member member, CourseService courseService) {
        try {
            List<MemberCourse> memberCourses = courseService.findCoursesForMember(member.getId());
            if (memberCourses == null) return;

            MemberCourse entry = memberCourses.stream()
                    .filter(mc -> mc != null && mc.course() != null && course.getId().equals(mc.course().getId()))
                    .findFirst()
                    .orElse(null);

            if (entry != null) {
                addDetailRow(panel, "Plazas libres:", String.valueOf(entry.availablePlaces()));

                if (entry.status() != null && entry.status() != MemberCourseStatus.NOT_ENROLLED) {
                    String statusStr = entry.status() == MemberCourseStatus.ENROLLED ? "Inscrito" : "En lista de espera";
                    addDetailRow(panel, "Estado de inscripción:", statusStr);

                    if (entry.status() == MemberCourseStatus.WAITING) {
                        addDetailRow(panel, "Posición en lista de espera:", String.valueOf(entry.waitingPosition()));
                    }
                }
            }
        } catch (Exception ignored) {
            // Manejo silencioso para no romper la visualización de la ficha básica si falla la red o DB
        }
    }

    private static void addDetailRow(JPanel panel, String label, String value) {
        panel.add(new JLabel(label));
        panel.add(new JLabel((value == null || value.trim().isEmpty()) ? "—" : value));
    }

    private static String getFormattedDays(Course course) {
        if (course.getDaysOfWeek() == null || course.getDaysOfWeek().isEmpty()) {
            return "—";
        }
        return course.getDaysOfWeek().stream()
                .sorted()
                .map(day -> day.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es-ES")))
                .collect(Collectors.joining(", "));
    }

    private static String getFormattedSchedule(Course course, String daysText) {
        String start = course.getStartTime() != null ? course.getStartTime().toString() : "";
        String end = course.getEndTime() != null ? course.getEndTime().toString() : "";
        return daysText + " " + start + " - " + end;
    }
}