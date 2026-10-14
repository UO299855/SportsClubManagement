package ips.clubmanagement.model.service.swimmingpool.commands;

import ips.clubmanagement.model.entity.WaterMeasurement;

import java.math.BigDecimal;

public class CheckPoolValues {
    private static final BigDecimal PH_LOWER_THRESHOLD = BigDecimal.valueOf(6.0);
    private static final BigDecimal PH_UPPER_THRESHOLD = BigDecimal.valueOf(9.0);
    private static final BigDecimal CHLORINE_LOWER_THRESHOLD = BigDecimal.valueOf(0.0);
    private static final BigDecimal CHLORINE_UPPER_THRESHOLD = BigDecimal.valueOf(5.0);
    private static final BigDecimal ALKALINITY_LOWER_THRESHOLD = BigDecimal.valueOf(40.0);
    private static final BigDecimal ALKALINITY_UPPER_THRESHOLD = BigDecimal.valueOf(200.0);
    private static final BigDecimal CYANURIC_ACID_UPPER_THRESHOLD = BigDecimal.valueOf(75.0);
    private static final BigDecimal CALCIUM_LOWER_THRESHOLD = BigDecimal.valueOf(50.0);
    private static final BigDecimal CALCIUM_UPPER_THRESHOLD = BigDecimal.valueOf(899.0);

    private final WaterMeasurement measurement;

    public CheckPoolValues(WaterMeasurement measurement) {
        this.measurement = measurement;
    }

    public boolean execute(){
        if (measurement.getPh().compareTo(PH_LOWER_THRESHOLD) < 0 || measurement.getPh().compareTo(PH_UPPER_THRESHOLD) > 0){
            return false;
        }
        if (measurement.getFreeChlorine().compareTo(CHLORINE_LOWER_THRESHOLD) <= 0 || measurement.getFreeChlorine().compareTo(CHLORINE_UPPER_THRESHOLD) >= 0){
            return false;
        }
        if (measurement.getAlkalinity().compareTo(ALKALINITY_LOWER_THRESHOLD) < 0 || measurement.getAlkalinity().compareTo(ALKALINITY_UPPER_THRESHOLD) > 0){
            return false;
        }
        if (measurement.getCyanuricAcid().compareTo(CYANURIC_ACID_UPPER_THRESHOLD) >= 0){
            return false;
        }
        if (measurement.getCalciumHardness().compareTo(CALCIUM_LOWER_THRESHOLD) < 0 || measurement.getCalciumHardness().compareTo(CALCIUM_UPPER_THRESHOLD) > 0){
            return false;
        }
        return true;
    }
}
