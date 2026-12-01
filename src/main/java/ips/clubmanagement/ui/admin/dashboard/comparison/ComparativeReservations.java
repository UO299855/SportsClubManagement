package ips.clubmanagement.ui.admin.dashboard.comparison;

import ips.clubmanagement.ui.member.map.MapScreen;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Reservation;
import ips.clubmanagement.model.service.reservation.ReservationService;
import ips.clubmanagement.model.periodicity.PeriodicityMember;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.text.Text;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

public class ComparativeReservations extends AbstractComparativePanel {

    private static final ReservationService service = Factories.service.createReservationService();

    private static final String PERIOD_1_COLOR = "#1f77b4";
    private static final String PERIOD_2_COLOR = "#ff7f0e";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ComparativeDashboardScreen dashBoardScreen;

    private BarChart<String, Number> reservationsByFacilityChart;
    private LineChart<Number, Number> reservationEvolutionChart;
    private List<String> currentLabels = List.of();

    public ComparativeReservations(ComparativeDashboardScreen dashboardScreen) {
        this.dashBoardScreen = dashboardScreen;
        Platform.runLater(this::initScene);
    }

    @Override
    public String getTabTitle() {
        return "Reservas";
    }

    @Override
    public void onChange(ChangeInfo changeForPeriod1, ChangeInfo changeForPeriod2) {
        var reservations1 = service.reservationsForInterval(
                changeForPeriod1.start(), changeForPeriod1.end());
        var reservations2 = service.reservationsForInterval(
                changeForPeriod2.start(), changeForPeriod2.end());

        List<Reservation> safeReservations1 = reservations1 != null ? reservations1 : List.of();
        List<Reservation> safeReservations2 = reservations2 != null ? reservations2 : List.of();

        Platform.runLater(() -> {
            if (reservationsByFacilityChart == null || reservationEvolutionChart == null) {
                initScene();
            }
            if (safeReservations1.isEmpty() && safeReservations2.isEmpty()) {
                showNoDataAvailable();
                return;
            }
            showData(
                    safeReservations1, changeForPeriod1,
                    safeReservations2, changeForPeriod2
            );
            repaint();
        });
    }

    private void showNoDataAvailable() {
        reservationsByFacilityChart.getData().clear();
        reservationEvolutionChart.getData().clear();
        reservationsByFacilityChart.setTitle("Sin datos");
        reservationEvolutionChart.setTitle("Sin datos");
    }

    private void showData(List<Reservation> reservations1, ChangeInfo info1,
                          List<Reservation> reservations2, ChangeInfo info2) {
        reservationsByFacilityChart.setTitle("Reservas por instalación");
        reservationEvolutionChart.setTitle("Evolución de reservas");

        String labelPeriod1 = formatPeriodLabel("Periodo 1", info1.start(), info1.end());
        String labelPeriod2 = formatPeriodLabel("Periodo 2", info2.start(), info2.end());

        updateReservationsByFacilityChart(reservations1, labelPeriod1, reservations2, labelPeriod2);
        updateReservationEvolutionChart(reservations1, info1.periodicityMembers(), labelPeriod1,
                reservations2, info2.periodicityMembers(), labelPeriod2);
    }

    private String formatPeriodLabel(String prefix, LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            return prefix;
        }
        return String.format("%s (%s - %s)",
                prefix, start.format(DATE_FORMATTER), end.format(DATE_FORMATTER));
    }

    // ---------- Scene Layout ----------

    private void initScene() {
        reservationsByFacilityChart = createReservationsByFacilityChart();
        reservationEvolutionChart = createReservationEvolutionChart();
        setScene(new Scene(createHalfSplitLayout()));
    }

    private GridPane createHalfSplitLayout() {
        var grid = new GridPane();
        grid.getColumnConstraints().addAll(createHalfColumn(), createHalfColumn());
        grid.getRowConstraints().add(createFullHeightRow());
        grid.add(reservationsByFacilityChart, 0, 0);
        grid.add(reservationEvolutionChart, 1, 0);
        return grid;
    }

    private ColumnConstraints createHalfColumn() {
        var column = new ColumnConstraints();
        column.setPercentWidth(50);
        return column;
    }

    private RowConstraints createFullHeightRow() {
        var row = new RowConstraints();
        row.setVgrow(Priority.ALWAYS);
        return row;
    }

    // ---------- Chart Creation ----------

    private BarChart<String, Number> createReservationsByFacilityChart() {
        var xAxis = new CategoryAxis();
        var yAxis = new NumberAxis();
        yAxis.setForceZeroInRange(true);

        var chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle("Reservas por instalación");
        chart.setAnimated(false);

        chart.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                this.dashBoardScreen.getHostPanel().show(MapScreen.SCREEN_NAME);
            }
        });

        return chart;
    }

    private LineChart<Number, Number> createReservationEvolutionChart() {
        var xAxis = new NumberAxis();
        xAxis.setAutoRanging(false);
        xAxis.setTickUnit(1);
        xAxis.setMinorTickVisible(false);
        xAxis.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number value) {
                int index = value.intValue();
                boolean isIndex = value.doubleValue() == index;
                return isIndex && index >= 0 && index < currentLabels.size()
                        ? currentLabels.get(index)
                        : "";
            }

            @Override
            public Number fromString(String text) {
                return 0;
            }
        });

        var yAxis = new NumberAxis();
        yAxis.setForceZeroInRange(true);

        var chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle("Evolución de reservas");
        chart.setAnimated(false);
        return chart;
    }

    // ---------- Bar Chart Updates ----------

    private void updateReservationsByFacilityChart(List<Reservation> reservations1, String labelPeriod1,
                                                   List<Reservation> reservations2, String labelPeriod2) {
        reservationsByFacilityChart.getData().clear();

        Map<String, Long> map1 = toReservationsByFacilityMap(reservations1);
        Map<String, Long> map2 = toReservationsByFacilityMap(reservations2);

        Set<String> allFacilities = new TreeSet<>();
        allFacilities.addAll(map1.keySet());
        allFacilities.addAll(map2.keySet());

        var xAxis = (CategoryAxis) reservationsByFacilityChart.getXAxis();
        xAxis.setCategories(FXCollections.observableArrayList(allFacilities));

        long total1 = map1.values().stream().mapToLong(Long::longValue).sum();
        long total2 = map2.values().stream().mapToLong(Long::longValue).sum();

        var series1 = buildFacilitySeries(labelPeriod1, allFacilities, map1, total1, PERIOD_1_COLOR);
        var series2 = buildFacilitySeries(labelPeriod2, allFacilities, map2, total2, PERIOD_2_COLOR);

        reservationsByFacilityChart.getData().addAll(series1, series2);
        applyLegendColors(reservationsByFacilityChart, List.of(PERIOD_1_COLOR, PERIOD_2_COLOR), false);
    }

    private Map<String, Long> toReservationsByFacilityMap(List<Reservation> reservations) {
        return reservations.stream()
                .filter(r -> r.getFacility() != null && r.getFacility().getName() != null)
                .collect(Collectors.groupingBy(
                        r -> r.getFacility().getName(),
                        Collectors.counting()
                ));
    }

    private XYChart.Series<String, Number> buildFacilitySeries(
            String seriesName, Set<String> facilities, Map<String, Long> counts,
            long total, String color) {
        var series = new XYChart.Series<String, Number>();
        series.setName(seriesName);

        for (String facility : facilities) {
            long value = counts.getOrDefault(facility, 0L);
            var data = new XYChart.Data<String, Number>(facility, value);

            String tooltipText = String.format(Locale.forLanguageTag("es-ES"),
                    "%s — %s: %d reserva(s) (%.1f%%)",
                    facility,
                    seriesName,
                    value,
                    total == 0 ? 0.0 : 100.0 * value / total);

            data.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node != null) {
                    node.setStyle("-fx-bar-fill: " + color + ";");
                    Tooltip.install(node, new Tooltip(tooltipText));
                }
            });
            series.getData().add(data);
        }
        return series;
    }

    // ---------- Line Chart Updates & Zoom Interaction ----------

    private void updateReservationEvolutionChart(List<Reservation> reservations1, List<PeriodicityMember> members1, String labelPeriod1,
                                                 List<Reservation> reservations2, List<PeriodicityMember> members2, String labelPeriod2) {
        reservationEvolutionChart.getData().clear();

        List<PeriodicityMember> safeMembers1 = members1 != null ? members1 : List.of();
        List<PeriodicityMember> safeMembers2 = members2 != null ? members2 : List.of();

        currentLabels = buildAlignedLabels(safeMembers1, safeMembers2);
        var xAxis = (NumberAxis) reservationEvolutionChart.getXAxis();
        xAxis.setLowerBound(0);
        xAxis.setUpperBound(Math.max(0, currentLabels.size() - 1));

        var series1 = buildEvolutionSeries(labelPeriod1, reservations1, safeMembers1, PERIOD_1_COLOR);
        var series2 = buildEvolutionSeries(labelPeriod2, reservations2, safeMembers2, PERIOD_2_COLOR);

        reservationEvolutionChart.getData().addAll(series1, series2);
        reservationEvolutionChart.requestLayout();
        applyLegendColors(reservationEvolutionChart, List.of(PERIOD_1_COLOR, PERIOD_2_COLOR), true);
        applyAxisLabelClickListeners(safeMembers1, safeMembers2);
    }

    private List<String> buildAlignedLabels(List<PeriodicityMember> members1, List<PeriodicityMember> members2) {
        int maxLen = Math.max(members1.size(), members2.size());
        List<String> labels = new ArrayList<>(maxLen);

        for (int i = 0; i < maxLen; i++) {
            String name1 = i < members1.size() ? members1.get(i).getName() : null;
            String name2 = i < members2.size() ? members2.get(i).getName() : null;

            if (name1 != null && name2 != null) {
                labels.add(name1.equals(name2) ? name1 : name1 + " / " + name2);
            } else if (name1 != null) {
                labels.add(name1);
            } else {
                labels.add(name2);
            }
        }
        return labels;
    }

    private XYChart.Series<Number, Number> buildEvolutionSeries(
            String seriesName, List<Reservation> reservations,
            List<PeriodicityMember> members, String color) {
        var series = new XYChart.Series<Number, Number>();
        series.setName(seriesName);

        for (int i = 0; i < members.size(); i++) {
            var member = members.get(i);
            long count = reservations.stream()
                    .filter(r -> r.getStart() != null && member.includesMoment(r.getStart()))
                    .count();

            var point = new XYChart.Data<Number, Number>(i, count);
            boolean canZoom = member.createPeriodicity().isPresent();
            String tooltipText = String.format(Locale.forLanguageTag("es-ES"),
                    "%s (%s): %d reserva(s)",
                    seriesName, member.getName(), count);

            point.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node != null) {
                    String style = "-fx-background-color: " + color + ", white;";
                    if (canZoom) {
                        style += " -fx-cursor: hand;";
                        node.setOnMouseClicked(e -> notifyMemberClick(member));
                    }
                    node.setStyle(style);
                    Tooltip.install(node, new Tooltip(tooltipText));
                }
            });

            series.getData().add(point);
        }

        series.nodeProperty().addListener((obs, oldNode, node) -> {
            if (node != null) {
                node.setStyle("-fx-stroke: " + color + ";");
            }
        });

        return series;
    }

    private void applyAxisLabelClickListeners(List<PeriodicityMember> members1, List<PeriodicityMember> members2) {
        reservationEvolutionChart.applyCss();
        reservationEvolutionChart.layout();

        reservationEvolutionChart.getXAxis().lookupAll("Text").forEach(node -> {
            if (node instanceof Text text) {
                String labelText = text.getText();
                int index = currentLabels.indexOf(labelText);
                if (index < 0) return;

                PeriodicityMember zoomTarget = null;
                if (index < members1.size() && members1.get(index).createPeriodicity().isPresent()) {
                    zoomTarget = members1.get(index);
                } else if (index < members2.size() && members2.get(index).createPeriodicity().isPresent()) {
                    zoomTarget = members2.get(index);
                }

                if (zoomTarget != null) {
                    final PeriodicityMember target = zoomTarget;
                    text.setStyle("-fx-cursor: hand;");
                    text.setOnMouseClicked(event -> notifyMemberClick(target));
                }
            }
        });
    }

    private void applyLegendColors(XYChart<?, ?> chart, List<String> colors, boolean isLineChart) {
        chart.applyCss();
        chart.layout();

        List<Node> legendItems = new ArrayList<>(chart.lookupAll(".chart-legend-item"));
        for (int i = 0; i < legendItems.size() && i < colors.size(); i++) {
            if (legendItems.get(i) instanceof Label label && label.getGraphic() != null) {
                String bgStyle = isLineChart
                        ? "-fx-background-color: " + colors.get(i) + ", white;"
                        : "-fx-background-color: " + colors.get(i) + ";";
                label.getGraphic().setStyle(bgStyle);
            }
        }
    }
}
