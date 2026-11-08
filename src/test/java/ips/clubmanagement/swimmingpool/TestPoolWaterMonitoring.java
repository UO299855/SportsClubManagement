
package ips.clubmanagement.swimmingpool;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.FacilityType;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.entity.WaterMeasurement;
import ips.clubmanagement.model.service.swimmingpool.commands.AddWaterMeasurement;
import ips.clubmanagement.model.service.swimmingpool.commands.CheckPoolValues;
import ips.clubmanagement.model.service.swimmingpool.commands.FindSwimmingpools;
import ips.clubmanagement.model.service.swimmingpool.commands.GetIncidentMessage;
import ips.clubmanagement.model.service.swimmingpool.commands.MakesSense;
import ips.clubmanagement.model.service.swimmingpool.commands.RecordWaterMeasurement;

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

    @ParameterizedTest(name = "acepta el límite {0}")
    @ValueSource(strings = {
            "phMínimo", "phMáximo",
            "cloroMínimo", "cloroMáximo",
            "alcalinidadMínima", "alcalinidadMáxima",
            "cianúricoMínimo", "cianúricoCasiMáximo",
            "calcioMínimo", "calcioMáximo"
    })
    void aceptaLosValoresQueEstanJustoEnElLimite(String scenario) {
        WaterMeasurement measurement = validMeasurement();

        switch (scenario) {
            case "phMínimo" ->
                    measurement.setPh(new BigDecimal("6.0"));
            case "phMáximo" ->
                    measurement.setPh(new BigDecimal("9.0"));
            case "cloroMínimo" ->
                    measurement.setFreeChlorine(new BigDecimal("0.01"));
            case "cloroMáximo" ->
                    measurement.setFreeChlorine(new BigDecimal("4.99"));
            case "alcalinidadMínima" ->
                    measurement.setAlkalinity(new BigDecimal("40"));
            case "alcalinidadMáxima" ->
                    measurement.setAlkalinity(new BigDecimal("200"));
            case "cianúricoMínimo" ->
                    measurement.setCyanuricAcid(new BigDecimal("0"));
            case "cianúricoCasiMáximo" ->
                    measurement.setCyanuricAcid(new BigDecimal("74.99"));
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
            "phPorDebajo", "phPorEncima",
            "cloroCero", "cloroEnElLímite", "cloroNegativo",
            "alcalinidadPorDebajo", "alcalinidadPorEncima",
            "cianúricoEnElLímite", "cianúricoPorEncima",
            "calcioPorDebajo", "calcioPorEncima"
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
            case "cloroNegativo" ->
                    measurement.setFreeChlorine(new BigDecimal("-0.1"));
            case "alcalinidadPorDebajo" ->
                    measurement.setAlkalinity(new BigDecimal("39.99"));
            case "alcalinidadPorEncima" ->
                    measurement.setAlkalinity(new BigDecimal("200.01"));
            case "cianúricoEnElLímite" ->
                    measurement.setCyanuricAcid(new BigDecimal("75"));
            case "cianúricoPorEncima" ->
                    measurement.setCyanuricAcid(new BigDecimal("90"));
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
    void elMotivoDeLaIncidenciaIndicaElParametroElRangoYElValorMedido() {
        WaterMeasurement measurement = validMeasurement();
        measurement.setFreeChlorine(new BigDecimal("5.0"));

        String message = new GetIncidentMessage(measurement).execute();

        assertTrue(message.contains("cloro libre"), message);
        assertTrue(
                message.contains("0.0 - 5.0")
                        || message.contains("0,0 - 5,0"),
                message
        );
        assertTrue(message.contains("Valor medido: 5.0"), message);
        assertEquals(1, message.lines().count(), message);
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
