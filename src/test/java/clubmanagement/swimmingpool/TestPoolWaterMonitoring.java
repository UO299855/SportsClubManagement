
package clubmanagement.swimmingpool;

import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.Facility;
import clubmanagement.model.entity.FacilityType;
import clubmanagement.model.entity.Role;
import clubmanagement.model.entity.Team;
import clubmanagement.model.entity.WaterMeasurement;
import clubmanagement.model.service.swimmingpool.commands.AddWaterMeasurement;
import clubmanagement.model.service.swimmingpool.commands.CheckPoolValues;
import clubmanagement.model.service.swimmingpool.commands.FindSwimmingpools;
import clubmanagement.model.service.swimmingpool.commands.GetIncidentMessage;
import clubmanagement.model.service.swimmingpool.commands.MakesSense;
import clubmanagement.model.service.swimmingpool.commands.RecordWaterMeasurement;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedConstruction;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TestPoolWaterMonitoring {

    // -------------------------------------------------------------------------
    // Validación de los cinco parámetros
    // -------------------------------------------------------------------------

    @Test
    void aceptaUnaMedicionConTodosLosValoresDentroDeLosLimites() {
        WaterMeasurement measurement = validMeasurement();

        assertTrue(new CheckPoolValues(measurement).execute());
        assertEquals("", new GetIncidentMessage(measurement).execute());
        assertTrue(new MakesSense(measurement).execute());
    }

    @Test
    void makesSenseHonoursTheAbsoluteLimitOfEveryParameter() {
        java.util.Map<String, java.util.function.BiConsumer<WaterMeasurement, BigDecimal>> setters =
                new java.util.LinkedHashMap<>();
        setters.put("ph", WaterMeasurement::setPh);
        setters.put("freeChlorine", WaterMeasurement::setFreeChlorine);
        setters.put("alkalinity", WaterMeasurement::setAlkalinity);
        setters.put("cyanuricAcid", WaterMeasurement::setCyanuricAcid);
        setters.put("calciumHardness", WaterMeasurement::setCalciumHardness);

        setters.forEach((name, setter) -> {
            boolean isPh = name.equals("ph");
            // pH must be in (0, 14]; the other parameters in [0, 10000].
            String lowestInvalid = isPh ? "0" : "-0.01";
            String lowestValid = isPh ? "0.01" : "0";
            String highestValid = isPh ? "14" : "10000";
            String highestInvalid = isPh ? "14.01" : "10000.01";
            for (String[] c : new String[][] {{lowestInvalid, "false"}, {lowestValid, "true"},
                    {highestValid, "true"}, {highestInvalid, "false"}}) {
                WaterMeasurement measurement = validMeasurement();
                setter.accept(measurement, new BigDecimal(c[0]));
                assertEquals(Boolean.parseBoolean(c[1]), new MakesSense(measurement).execute(), name + " = " + c[0]);
            }
        });
    }

    @ParameterizedTest(name = "acepta el límite {0}")
    @ValueSource(strings = {
            "phMínimo",
            "phMáximo",
            "alcalinidadMínima",
            "alcalinidadMáxima",
            "calcioMínimo",
            "calcioMáximo"
    })
    void aceptaLosValoresQueEstanJustoEnElLimite(String scenario) {
        WaterMeasurement measurement = validMeasurement();

        switch (scenario) {
            case "phMínimo" ->
                    measurement.setPh(new BigDecimal("6.0"));
            case "phMáximo" ->
                    measurement.setPh(new BigDecimal("9.0"));
            case "alcalinidadMínima" ->
                    measurement.setAlkalinity(new BigDecimal("40"));
            case "alcalinidadMáxima" ->
                    measurement.setAlkalinity(new BigDecimal("200"));
            case "calcioMínimo" ->
                    measurement.setCalciumHardness(new BigDecimal("50"));
            case "calcioMáximo" ->
                    measurement.setCalciumHardness(new BigDecimal("899"));
            default ->
                    fail("Escenario desconocido: " + scenario);
        }

        assertTrue(new CheckPoolValues(measurement).execute(), scenario);
        assertEquals("", new GetIncidentMessage(measurement).execute(), scenario);
    }

    @ParameterizedTest(name = "rechaza {0}")
    @ValueSource(strings = {
            "phPorDebajo",
            "phPorEncima",
            "cloroCero",
            "cloroEnElLímite",
            "alcalinidadPorDebajo",
            "alcalinidadPorEncima",
            "cianúricoEnElLímite",
            "calcioPorDebajo",
            "calcioPorEncima"
    })
    void rechazaLosValoresQueCruzanLosUmbrales(String scenario) {
        WaterMeasurement measurement = validMeasurement();

        switch (scenario) {
            case "phPorDebajo" ->
                    measurement.setPh(new BigDecimal("5.99"));
            case "phPorEncima" ->
                    measurement.setPh(new BigDecimal("9.01"));
            case "cloroCero" ->
                    measurement.setFreeChlorine(new BigDecimal("0"));
            case "cloroEnElLímite" ->
                    measurement.setFreeChlorine(new BigDecimal("5.0"));
            case "alcalinidadPorDebajo" ->
                    measurement.setAlkalinity(new BigDecimal("39.99"));
            case "alcalinidadPorEncima" ->
                    measurement.setAlkalinity(new BigDecimal("200.01"));
            case "cianúricoEnElLímite" ->
                    measurement.setCyanuricAcid(new BigDecimal("75"));
            case "calcioPorDebajo" ->
                    measurement.setCalciumHardness(new BigDecimal("49.99"));
            case "calcioPorEncima" ->
                    measurement.setCalciumHardness(new BigDecimal("899.01"));
            default ->
                    fail("Escenario desconocido: " + scenario);
        }

        assertFalse(new CheckPoolValues(measurement).execute(), scenario);
        assertFalse(new GetIncidentMessage(measurement).execute().isBlank(), scenario);
    }

    @Test
    void elMotivoDeLaIncidenciaIncluyeTodosLosParametrosFueraDeRango() {
        WaterMeasurement measurement =
                measurement("5.5", "0.0", "39.99", "75", "900");

        String message = new GetIncidentMessage(measurement).execute();

        assertTrue(message.contains("pH"), message);
        assertTrue(message.contains("5.5"), message);
        assertTrue(message.contains("cloro libre"), message);
        assertTrue(message.contains("alcalinidad"), message);
        assertTrue(message.contains("39.99"), message);
        assertTrue(message.contains("cido cian"), message);
        assertTrue(message.contains("dureza del calcio"), message);
        assertTrue(message.contains("900"), message);
        assertEquals(5, message.lines().count(), message);
    }

    @Test
    void losValoresFisicamenteImposiblesNoTienenSentido() {
        WaterMeasurement measurement = validMeasurement();
        measurement.setPh(new BigDecimal("14.5"));
        assertFalse(new MakesSense(measurement).execute());

        measurement = validMeasurement();
        measurement.setPh(BigDecimal.ZERO);
        assertFalse(new MakesSense(measurement).execute());

        measurement = validMeasurement();
        measurement.setFreeChlorine(new BigDecimal("-1"));
        assertFalse(new MakesSense(measurement).execute());

        measurement = validMeasurement();
        measurement.setAlkalinity(new BigDecimal("10000.01"));
        assertFalse(new MakesSense(measurement).execute());

        measurement = validMeasurement();
        measurement.setCyanuricAcid(new BigDecimal("10000.01"));
        assertFalse(new MakesSense(measurement).execute());

        measurement = validMeasurement();
        measurement.setCalciumHardness(new BigDecimal("10000.01"));
        assertFalse(new MakesSense(measurement).execute());
    }

    // -------------------------------------------------------------------------
    // Registro de mediciones con Mockito
    // -------------------------------------------------------------------------

    @Test
    void registraLaMedicionSinAbrirIncidenciaCuandoLosValoresSonCorrectos() {
        WaterMeasurement measurement = validMeasurement();

        try (MockedConstruction<AddWaterMeasurement> mocked =
                     mockConstruction(AddWaterMeasurement.class)) {

            assertNull(new RecordWaterMeasurement(measurement).execute(null));

            assertEquals(1, mocked.constructed().size());

            AddWaterMeasurement addCommand = mocked.constructed().get(0);

            verify(addCommand).execute(null);

        }
    }

    // -------------------------------------------------------------------------
    // Selección de piscinas
    // -------------------------------------------------------------------------

    @Test
    void exigeUnEquipoConIdentificadorParaBuscarPiscinas() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new FindSwimmingpools(null)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new FindSwimmingpools(new Team())
        );
    }

    // -------------------------------------------------------------------------
    // Utilidades
    // -------------------------------------------------------------------------

    private WaterMeasurement validMeasurement() {
        return measurement("7.2", "1.5", "80", "30", "300");
    }

    private WaterMeasurement measurement(
            String ph,
            String freeChlorine,
            String alkalinity,
            String cyanuricAcid,
            String calciumHardness) {

        Team team = new Team();
        team.setId(1);
        team.setName("Socorrismo");

        Facility facility = new Facility();
        facility.setId(1);
        facility.setName("Piscina grande");
        facility.setType(FacilityType.POOL);
        facility.setTeam(team);

        Employee employee = new Employee();
        employee.setId(1);
        employee.setName("Andrés");
        employee.setRole(Role.EMPLOYEE);
        employee.setActive(true);
        employee.setTeam(team);

        WaterMeasurement measurement = new WaterMeasurement();
        measurement.setFacility(facility);
        measurement.setEmployee(employee);
        measurement.setPh(new BigDecimal(ph));
        measurement.setFreeChlorine(new BigDecimal(freeChlorine));
        measurement.setAlkalinity(new BigDecimal(alkalinity));
        measurement.setCyanuricAcid(new BigDecimal(cyanuricAcid));
        measurement.setCalciumHardness(new BigDecimal(calciumHardness));

        return measurement;
    }
}
