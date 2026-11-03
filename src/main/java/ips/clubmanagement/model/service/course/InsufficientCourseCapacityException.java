package ips.clubmanagement.model.service.course;

import ips.clubmanagement.model.BusinessException;

public class InsufficientCourseCapacityException extends BusinessException {

    private final int availablePlaces;

    public InsufficientCourseCapacityException(int requestedPlaces, int availablePlaces) {
        super("No se pueden asignar " + requestedPlaces + " plazas. "
                + "Plazas disponibles en la instalación para este horario: " + availablePlaces + ".");
        this.availablePlaces = availablePlaces;
    }

    public int getAvailablePlaces() {
        return availablePlaces;
    }
}
