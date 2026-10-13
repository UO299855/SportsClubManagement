package ips.clubmanagement.model.service.impl;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.FacilityType;
import ips.clubmanagement.model.entity.WaterMeasurement;
import ips.clubmanagement.model.service.PoolMonitorService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

public class PoolMonitorServiceImpl implements PoolMonitorService {

    private static final BigDecimal PH_LOWER_THRESHOLD = BigDecimal.valueOf(6.0);
    private static final BigDecimal PH_UPPER_THRESHOLD = BigDecimal.valueOf(9.0);
    private static final BigDecimal CHLORINE_LOWER_THRESHOLD = BigDecimal.valueOf(0.0);
    private static final BigDecimal CHLORINE_UPPER_THRESHOLD = BigDecimal.valueOf(5.0);
    private static final BigDecimal ALKALINITY_LOWER_THRESHOLD = BigDecimal.valueOf(40.0);
    private static final BigDecimal ALKALINITY_UPPER_THRESHOLD = BigDecimal.valueOf(200.0);
    private static final BigDecimal CYANURIC_ACID_UPPER_THRESHOLD = BigDecimal.valueOf(75.0);
    private static final BigDecimal CALCIUM_LOWER_THRESHOLD = BigDecimal.valueOf(50.0);
    private static final BigDecimal CALCIUM_UPPER_THRESHOLD = BigDecimal.valueOf(899.0);

    private static final String ZONE_ID = "Europe/Madrid";

    private static final String INCIDENT_MESSAGE = "Los valores de %s están fuera de los valores permitidos.\nValores permitidos: %.1f - %.1f.\nValor medido: %s";
    private static final String NO_INCIDENCE_MESSAGE = "No hay ninguna incidencia con los valores de la medición.";

    private String incidentMessage;

    @Override
    public boolean checkPoolValues(WaterMeasurement measurement) {
        if (measurement.getPh().compareTo(PH_LOWER_THRESHOLD) < 0 || measurement.getPh().compareTo(PH_UPPER_THRESHOLD) > 0){
            incidentMessage = String.format(INCIDENT_MESSAGE, "pH", PH_LOWER_THRESHOLD.doubleValue(), PH_UPPER_THRESHOLD.doubleValue(), measurement.getPh());
            return false;
        }
        if (measurement.getFreeChlorine().compareTo(CHLORINE_LOWER_THRESHOLD) <= 0 || measurement.getFreeChlorine().compareTo(CHLORINE_UPPER_THRESHOLD) >= 0){
            incidentMessage = String.format(INCIDENT_MESSAGE, "cloro libre", CHLORINE_LOWER_THRESHOLD.doubleValue(), CHLORINE_UPPER_THRESHOLD.doubleValue(), measurement.getFreeChlorine());
            return false;
        }
        if (measurement.getAlkalinity().compareTo(ALKALINITY_LOWER_THRESHOLD) < 0 || measurement.getAlkalinity().compareTo(ALKALINITY_UPPER_THRESHOLD) > 0){
            incidentMessage = String.format(INCIDENT_MESSAGE, "alcalinidad", ALKALINITY_LOWER_THRESHOLD.doubleValue(), ALKALINITY_UPPER_THRESHOLD.doubleValue(), measurement.getAlkalinity());
            return false;
        }
        if (measurement.getCyanuricAcid().compareTo(CYANURIC_ACID_UPPER_THRESHOLD) >= 0){
            incidentMessage = String.format(INCIDENT_MESSAGE, "ácido cianúrico", 0.0, CYANURIC_ACID_UPPER_THRESHOLD.doubleValue(), measurement.getCyanuricAcid());
            return false;
        }
        if (measurement.getCalciumHardness().compareTo(CALCIUM_LOWER_THRESHOLD) < 0 || measurement.getCalciumHardness().compareTo(CALCIUM_UPPER_THRESHOLD) > 0){
            incidentMessage = String.format(INCIDENT_MESSAGE, "dureza del calcio", CALCIUM_LOWER_THRESHOLD.doubleValue(), CALCIUM_UPPER_THRESHOLD.doubleValue(), measurement.getCalciumHardness());
            return false;
        }
        return true;
    }

    @Override
    public void openPoolIncidence(WaterMeasurement measurement) {

    }

    @Override
    public void saveWaterMeasurement(WaterMeasurement measurement) {
        measurement.setMeasuredAt(
                LocalDateTime.now(ZoneId.of(ZONE_ID))
        );
        Factories.service.createWaterMeasurementService().addWaterMeasurement(measurement);
    }

    @Override
    public List<Facility> findAllSwimmingPools() {
        List<Facility> facilities = Factories.service.createFacilityService().getAllFacilities();
        return facilities.stream()
                .filter(facility -> facility.getType() == FacilityType.POOL)
                .toList();
    }

    public String getIncidentMessage() {
        return incidentMessage != null ? incidentMessage : NO_INCIDENCE_MESSAGE;
    }
}
