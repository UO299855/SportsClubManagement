package ips.clubmanagement.ui.admin.dashboard.single;

import ips.clubmanagement.ui.member.map.MapScreen;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.FacilityType;
import ips.clubmanagement.model.service.summary.InfoSummaryService;
import ips.clubmanagement.model.service.summary.InfoSummaryService.UsageSummary;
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
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class VoucherUsagePanel extends AbstractStatsPanel {

    private static final InfoSummaryService service = Factories.service.createInfoSummaryService();

    private static final List<String> FACILITY_PALETTE = List.of(
            "#1f77b4", "#ff7f0e", "#2ca02c", "#d62728",
            "#9467bd", "#8c564b", "#e377c2", "#7f7f7f");
    private static final String EVOLUTION_COLOR = "#17becf";

    // Etiqueta de la porción -> color, para pintar la leyenda
    private final Map<String, String> colorByLabel = new HashMap<>();

    private PieChart usesByFacilityChart;
    private LineChart<Number, Number> usageEvolutionChart;
    private List<String> currentLabels = List.of();
    private final DashboardScreen dashBoardScreen;

    public VoucherUsagePanel(DashboardScreen dashboardScreen) {
        this.dashBoardScreen = dashboardScreen;
        Platform.runLater(this::initScene);
    }

    @Override
    public String getTabTitle() {
        return "Uso de bonos";
    }

    @Override
    public void onChange(LocalDate start, LocalDate end, List<PeriodicityMember> periodicityMembers) {
        var optSummary = service.usageSummaryForTimeInterval(start, end);
        Platform.runLater(() -> {
            if (optSummary.isEmpty()) {
                showNoDataAvailable();
                return;
            }
            showData(optSummary.get(), periodicityMembers);
            repaint();
        });
    }

    private void showNoDataAvailable() {
        usesByFacilityChart.getData().clear();
        usageEvolutionChart.getData().clear();
        usesByFacilityChart.setTitle("Sin datos");
        usageEvolutionChart.setTitle("Sin datos");
    }

    private void showData(UsageSummary summary, List<PeriodicityMember> members) {
        usesByFacilityChart.setTitle("Usos de bonos por tipo de instalación");
        usageEvolutionChart.setTitle("Evolución de usos");

        updateUsesByFacilityChart(summary);
        updateUsageEvolutionChart(summary, members);
    }

    // ---------- Scene ----------

    private void initScene() {
        usesByFacilityChart = createUsesByFacilityChart();
        usageEvolutionChart = createUsageEvolutionChart();
        setScene(new Scene(createHalfSplitLayout()));
    }

    private GridPane createHalfSplitLayout() {
        var grid = new GridPane();
        grid.getColumnConstraints().addAll(createHalfColumn(), createHalfColumn());
        grid.getRowConstraints().add(createFullHeightRow());
        grid.add(usesByFacilityChart, 0, 0);
        grid.add(usageEvolutionChart, 1, 0);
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

    // ---------- Chart creation ----------

    private PieChart createUsesByFacilityChart() {
        var chart = new PieChart();
        chart.setTitle("Usos de bonos por tipo de instalación");
        chart.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                this.dashBoardScreen.getHostPanel().show(MapScreen.SCREEN_NAME);
            }
        });
        return chart;
    }

    private LineChart<Number, Number> createUsageEvolutionChart() {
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
        chart.setTitle("Evolución de usos");
        return chart;
    }

    // ---------- Pie chart: usos por tipo de instalación ----------

    private void updateUsesByFacilityChart(UsageSummary summary) {
        Map<FacilityType, Long> usesByType = summary.uses().stream()
                .filter(use -> use.getFacility() != null && use.getFacility().getType() != null)
                .collect(Collectors.groupingBy(
                        use -> use.getFacility().getType(),
                        () -> new EnumMap<>(FacilityType.class),
                        Collectors.counting()));

        long total = usesByType.values().stream().mapToLong(Long::longValue).sum();

        colorByLabel.clear();
        var slices = usesByType.entrySet().stream()
                .map(e -> {
                    var slice = new PieChart.Data(e.getKey().toString(), e.getValue().doubleValue());
                    String color = colorFor(e.getKey());
                    colorByLabel.put(slice.getName(), color);
                    applySliceStyle(slice, color, total);
                    return slice;
                })
                .toList();

        usesByFacilityChart.setData(FXCollections.observableArrayList(slices));
        applyUsesLegendColors();
    }

    /**
     * Color fijo por tipo de instalación (según su posición en el enum), de modo
     * que no dependa del orden en que aparezcan los datos.
     */
    private String colorFor(FacilityType type) {
        return FACILITY_PALETTE.get(type.ordinal() % FACILITY_PALETTE.size());
    }

    private void applySliceStyle(PieChart.Data slice, String color, long total) {
        long value = (long) slice.getPieValue();
        String tooltipText = String.format(Locale.forLanguageTag("es-ES"),
                "%s: %d uso(s) (%.1f%%)",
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

    private void applyUsesLegendColors() {
        usesByFacilityChart.applyCss();
        usesByFacilityChart.layout();

        usesByFacilityChart.lookupAll(".chart-legend-item").forEach(node -> {
            if (!(node instanceof Label label) || label.getGraphic() == null) return;
            String color = colorByLabel.get(label.getText());
            if (color != null) {
                label.getGraphic().setStyle("-fx-background-color: " + color + ";");
            }
        });
    }

    // ---------- Line chart: evolución de usos ----------

    private void updateUsageEvolutionChart(UsageSummary summary, List<PeriodicityMember> members) {
        usageEvolutionChart.getData().clear();

        currentLabels = members.stream().map(PeriodicityMember::getName).toList();
        var xAxis = (NumberAxis) usageEvolutionChart.getXAxis();
        xAxis.setLowerBound(0);
        xAxis.setUpperBound(Math.max(0, currentLabels.size() - 1));

        var series = new XYChart.Series<Number, Number>();
        series.setName("Usos de bonos");

        for (int i = 0; i < members.size(); i++) {
            var member = members.get(i);
            long used = summary.uses().stream()
                    .filter(use -> member.includesMoment(use.getUsedAt()))
                    .count();

            series.getData().add(new XYChart.Data<Number, Number>(i, used));
        }

        usageEvolutionChart.getData().add(series);
        applyEvolutionStyle(series);
        usageEvolutionChart.requestLayout();
        applyEvolutionLegendColor();
    }

    private void applyEvolutionStyle(XYChart.Series<Number, Number> series) {
        series.nodeProperty().addListener((obs, oldNode, node) -> {
            if (node != null) node.setStyle("-fx-stroke: " + EVOLUTION_COLOR + ";");
        });
        for (var point : series.getData()) {
            point.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node != null) node.setStyle("-fx-background-color: " + EVOLUTION_COLOR + ", white;");
            });
        }
    }

    private void applyEvolutionLegendColor() {
        usageEvolutionChart.applyCss();
        usageEvolutionChart.layout();

        usageEvolutionChart.lookupAll(".chart-legend-item").forEach(node -> {
            if (node instanceof Label label && label.getGraphic() != null) {
                label.getGraphic().setStyle("-fx-background-color: " + EVOLUTION_COLOR + ", white;");
            }
        });
    }
}
