package ips.clubmanagement.ui.admin.dashboard.single;

import ips.clubmanagement.ui.member.map.MapScreen;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Reservation;
import ips.clubmanagement.model.service.reservation.ReservationService;
import ips.clubmanagement.model.periodicity.PeriodicityMember;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class ReservationPanel extends AbstractStatsPanel {

    private static final ReservationService service = Factories.service.createReservationService();

    private static final List<String> FACILITY_PALETTE = List.of(
            "#1f77b4", "#ff7f0e", "#2ca02c", "#d62728",
            "#9467bd", "#8c564b", "#e377c2", "#7f7f7f");
    private static final String EVOLUTION_COLOR = "#17becf";

    private final Map<String, String> colorByFacility = new HashMap<>();
    private final DashboardScreen dashBoardScreen;

    private PieChart reservationsByFacilityChart;
    private LineChart<Number, Number> reservationEvolutionChart;
    private List<String> currentLabels = List.of();

    public ReservationPanel(DashboardScreen dashboardScreen) {
            this.dashBoardScreen = dashboardScreen;
        Platform.runLater(this::initScene);
    }

    @Override
    public String getTabTitle() {
        return "Reservas";
    }

    @Override
    public void onChange(LocalDate start, LocalDate end, List<PeriodicityMember> periodicityMembers) {
        var reservations = service.reservationsForInterval(start, end);
        Platform.runLater(() -> {
            if (reservations == null || reservations.isEmpty()) {
                showNoDataAvailable();
                return;
            }
            showData(reservations, periodicityMembers);
            repaint();
        });
    }

    private void showNoDataAvailable() {
        reservationsByFacilityChart.getData().clear();
        reservationEvolutionChart.getData().clear();
        reservationsByFacilityChart.setTitle("Sin datos");
        reservationEvolutionChart.setTitle("Sin datos");
    }

    private void showData(List<Reservation> reservations, List<PeriodicityMember> members) {
        reservationsByFacilityChart.setTitle("Reservas por instalación");
        reservationEvolutionChart.setTitle("Evolución de reservas");

        updateReservationsByFacilityChart(reservations);
        updateReservationEvolutionChart(reservations, members);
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

    private PieChart createReservationsByFacilityChart() {
        var chart = new PieChart();
        chart.setTitle("Reservas por instalación");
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
        xAxis.setTickLabelFormatter(new StringConverter<Number>() {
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

        var chart = new LineChart<Number, Number>(xAxis, new NumberAxis());
        chart.setTitle("Evolución de reservas");
        return chart;
    }

    // ---------- Pie Chart Updates ----------

    private void updateReservationsByFacilityChart(List<Reservation> reservations) {
        Map<String, Long> reservationsByFacility = reservations.stream()
                .filter(r -> r.getFacility() != null)
                .collect(Collectors.groupingBy(
                        r -> r.getFacility().getName(),
                        Collectors.counting()));

        long total = reservationsByFacility.values().stream().mapToLong(Long::longValue).sum();

        colorByFacility.clear();
        var slices = reservationsByFacility.entrySet().stream()
                .map(e -> {
                    var slice = new PieChart.Data(e.getKey(), e.getValue().doubleValue());
                    String color = colorFor(e.getKey());
                    colorByFacility.put(slice.getName(), color);
                    applySliceStyle(slice, color, total);
                    return slice;
                })
                .toList();

        reservationsByFacilityChart.setData(FXCollections.observableArrayList(slices));
        applyFacilityLegendColors();
    }

    private String colorFor(String facilityName) {
        return colorByFacility.computeIfAbsent(facilityName,
                key -> FACILITY_PALETTE.get(colorByFacility.size() % FACILITY_PALETTE.size()));
    }

    private void applySliceStyle(PieChart.Data slice, String color, long total) {
        long value = (long) slice.getPieValue();
        String tooltipText = String.format(Locale.forLanguageTag("es-ES"),
                "%s: %d reserva(s) (%.1f%%)",
                slice.getName(),
                value,
                total == 0 ? 0.0 : 100.0 * value / total);

        slice.nodeProperty().addListener((obs, oldNode, node) -> {
            if (node != null) {
                node.setStyle("-fx-pie-color: " + color + ";");
                Tooltip.install(node, new Tooltip(tooltipText));
            }
        });
    }

    private void applyFacilityLegendColors() {
        reservationsByFacilityChart.applyCss();
        reservationsByFacilityChart.layout();

        reservationsByFacilityChart.lookupAll(".chart-legend-item").forEach(node -> {
            if (!(node instanceof Label label) || label.getGraphic() == null) return;
            String color = colorByFacility.get(label.getText());
            if (color != null) {
                label.getGraphic().setStyle("-fx-background-color: " + color + ";");
            }
        });
    }

    // ---------- Line Chart Updates & Zoom Interaction ----------

    private void updateReservationEvolutionChart(List<Reservation> reservations, List<PeriodicityMember> members) {
        reservationEvolutionChart.getData().clear();

        currentLabels = members.stream().map(PeriodicityMember::getName).toList();
        var xAxis = (NumberAxis) reservationEvolutionChart.getXAxis();
        xAxis.setLowerBound(0);
        xAxis.setUpperBound(Math.max(0, currentLabels.size() - 1));

        var series = new XYChart.Series<Number, Number>();
        series.setName("Nº de reservas");

        for (int i = 0; i < members.size(); i++) {
            var member = members.get(i);
            long count = reservations.stream()
                    .filter(r -> r.getStart() != null && member.includesMoment(r.getStart()))
                    .count();

            series.getData().add(new XYChart.Data<Number, Number>(i, count));
        }

        reservationEvolutionChart.getData().add(series);
        applyEvolutionStyle(series, members);
        reservationEvolutionChart.requestLayout();
        applyEvolutionLegendColor();

        // Aplicar interactividad Zoom-In en los textos del eje X
        applyAxisLabelClickListeners(members);
    }

    private void applyEvolutionStyle(XYChart.Series<Number, Number> series, List<PeriodicityMember> members) {
        series.nodeProperty().addListener((obs, oldNode, node) -> {
            if (node != null) node.setStyle("-fx-stroke: " + EVOLUTION_COLOR + ";");
        });

        for (int i = 0; i < series.getData().size(); i++) {
            var point = series.getData().get(i);
            var member = members.get(i);
            boolean canZoom = member.createPeriodicity().isPresent();

            point.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node != null) {
                    String style = "-fx-background-color: " + EVOLUTION_COLOR + ", white;";
                    if (canZoom) {
                        style += " -fx-cursor: hand;";
                        node.setOnMouseClicked(e -> notifyMemberClick(member));
                    }
                    node.setStyle(style);
                }
            });
        }
    }

    private void applyAxisLabelClickListeners(List<PeriodicityMember> members) {
        reservationEvolutionChart.applyCss();
        reservationEvolutionChart.layout();

        reservationEvolutionChart.getXAxis().lookupAll("Text").forEach(node -> {
            if (node instanceof Text text) {
                String labelText = text.getText();
                members.stream()
                        .filter(m -> m.getName().equals(labelText) && m.createPeriodicity().isPresent())
                        .findFirst()
                        .ifPresent(member -> {
                            text.setStyle("-fx-cursor: hand;");
                            text.setOnMouseClicked(event -> notifyMemberClick(member));
                        });
            }
        });
    }

    private void applyEvolutionLegendColor() {
        reservationEvolutionChart.applyCss();
        reservationEvolutionChart.layout();

        reservationEvolutionChart.lookupAll(".chart-legend-item").forEach(node -> {
            if (node instanceof Label label && label.getGraphic() != null) {
                label.getGraphic().setStyle("-fx-background-color: " + EVOLUTION_COLOR + ", white;");
            }
        });
    }
}
