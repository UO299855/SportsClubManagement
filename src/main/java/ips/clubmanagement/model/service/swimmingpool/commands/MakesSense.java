package ips.clubmanagement.model.service.swimmingpool.commands;

import ips.clubmanagement.model.entity.WaterMeasurement;

import java.math.BigDecimal;

public class MakesSense {
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal MAX_PH_VALUE = new BigDecimal("14");
    private static final BigDecimal MAX_GENERAL_VALUE = new BigDecimal("10000");


    private final WaterMeasurement measurement;

    public MakesSense(WaterMeasurement measurement) {
        this.measurement = measurement;
    }

    public boolean execute() {
        // Implement the logic to check if the measurement makes sense
        // For example, check if the values are within expected ranges
        return measurement.getPh().compareTo(ZERO) > 0 && measurement.getPh().compareTo(MAX_PH_VALUE) <= 0 &&
               measurement.getFreeChlorine().compareTo(ZERO) >= 0 && measurement.getFreeChlorine().compareTo(MAX_GENERAL_VALUE) <= 0 &&
               measurement.getAlkalinity().compareTo(ZERO) >= 0 && measurement.getAlkalinity().compareTo(MAX_GENERAL_VALUE) <= 0 &&
               measurement.getCyanuricAcid().compareTo(ZERO) >= 0 && measurement.getCyanuricAcid().compareTo(MAX_GENERAL_VALUE) <= 0 &&
               measurement.getCalciumHardness().compareTo(ZERO) >= 0 && measurement.getCalciumHardness().compareTo(MAX_GENERAL_VALUE) <= 0;
    }
}
