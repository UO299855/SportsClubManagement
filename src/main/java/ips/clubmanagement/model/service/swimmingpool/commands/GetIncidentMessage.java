package ips.clubmanagement.model.service.swimmingpool.commands;

import ips.clubmanagement.model.entity.WaterMeasurement;

import java.math.BigDecimal;
import java.util.LinkedList;
import java.util.List;

public class GetIncidentMessage {
    private static final BigDecimal PH_LOWER_THRESHOLD = BigDecimal.valueOf(6.0);
    private static final BigDecimal PH_UPPER_THRESHOLD = BigDecimal.valueOf(9.0);
    private static final BigDecimal CHLORINE_LOWER_THRESHOLD = BigDecimal.valueOf(0.0);
    private static final BigDecimal CHLORINE_UPPER_THRESHOLD = BigDecimal.valueOf(5.0);
    private static final BigDecimal ALKALINITY_LOWER_THRESHOLD = BigDecimal.valueOf(40.0);
    private static final BigDecimal ALKALINITY_UPPER_THRESHOLD = BigDecimal.valueOf(200.0);
    private static final BigDecimal CYANURIC_ACID_UPPER_THRESHOLD = BigDecimal.valueOf(75.0);
    private static final BigDecimal CALCIUM_LOWER_THRESHOLD = BigDecimal.valueOf(50.0);
    private static final BigDecimal CALCIUM_UPPER_THRESHOLD = BigDecimal.valueOf(899.0);

    private static final String INCIDENT_MESSAGE = "Los valores de %s están fuera de los valores permitidos. Valores permitidos: %.1f - %.1f. Valor medido: %s";

    private final WaterMeasurement measurement;

    public GetIncidentMessage(WaterMeasurement measurement) {
        this.measurement = measurement;
    }

    public String execute() {
        List<String> messages = new LinkedList<>();
        if (measurement.getPh().compareTo(PH_LOWER_THRESHOLD) < 0 || measurement.getPh().compareTo(PH_UPPER_THRESHOLD) > 0) {
            messages.add(String.format(INCIDENT_MESSAGE, "pH", PH_LOWER_THRESHOLD.doubleValue(), PH_UPPER_THRESHOLD.doubleValue(), measurement.getPh()));
        }
        if (measurement.getFreeChlorine().compareTo(CHLORINE_LOWER_THRESHOLD) <= 0 || measurement.getFreeChlorine().compareTo(CHLORINE_UPPER_THRESHOLD) >= 0) {
            messages.add(String.format(INCIDENT_MESSAGE, "cloro libre", CHLORINE_LOWER_THRESHOLD.doubleValue(), CHLORINE_UPPER_THRESHOLD.doubleValue(), measurement.getFreeChlorine()));
        }
        if (measurement.getAlkalinity().compareTo(ALKALINITY_LOWER_THRESHOLD) < 0 || measurement.getAlkalinity().compareTo(ALKALINITY_UPPER_THRESHOLD) > 0) {
            messages.add(String.format(INCIDENT_MESSAGE, "alcalinidad", ALKALINITY_LOWER_THRESHOLD.doubleValue(), ALKALINITY_UPPER_THRESHOLD.doubleValue(), measurement.getAlkalinity()));
        }
        if (measurement.getCyanuricAcid().compareTo(CYANURIC_ACID_UPPER_THRESHOLD) >= 0) {
            messages.add(String.format(INCIDENT_MESSAGE, "ácido cianúrico", 0.0, CYANURIC_ACID_UPPER_THRESHOLD.doubleValue(), measurement.getCyanuricAcid()));
        }
        if (measurement.getCalciumHardness().compareTo(CALCIUM_LOWER_THRESHOLD) < 0 || measurement.getCalciumHardness().compareTo(CALCIUM_UPPER_THRESHOLD) > 0) {
            messages.add(String.format(INCIDENT_MESSAGE, "dureza del calcio", CALCIUM_LOWER_THRESHOLD.doubleValue(), CALCIUM_UPPER_THRESHOLD.doubleValue(), measurement.getCalciumHardness()));
        }
        StringBuilder sb = new StringBuilder();
        for (String message : messages) {
            sb.append(message).append("\n");
        }
        return sb.toString();
    }
}
