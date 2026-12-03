package ips.clubmanagement.ui.admin.dashboard.single;

import ips.clubmanagement.ui.member.map.MapScreen;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.summary.InfoSummaryService;
import ips.clubmanagement.model.service.summary.InfoSummaryService.PurchasesSummary;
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

public class VoucherSalesPanel extends AbstractStatsPanel {

    private final static InfoSummaryService service = Factories.service.createInfoSummaryService();

    private static final List<String> FACILITY_PALETTE = List.of(
            "#1f77b4", "#ff7f0e", "#2ca02c", "#d62728",
            "#9467bd", "#8c564b", "#e377c2", "#7f7f7f");
    private static final String EVOLUTION_COLOR = "#17becf";
    private final Map<String, String> colorByFacility = new HashMap<>();


    private PieChart soldByFacilityChart;
    private LineChart<Number, Number> salesEvolutionChart;
    private List<String> currentLabels = List.of();
    private final DashboardScreen dashBoardScreen;

    public VoucherSalesPanel(DashboardScreen dashboardScreen) {
        this.dashBoardScreen = dashboardScreen;
        Platform.runLater(this::initScene);
    }

    @Override
    public String getTabTitle() {
        return "Venta de bonos";
    }

    @Override
    public void onChange(LocalDate start, LocalDate end, List<PeriodicityMember> periodicityMembers) {
        var optSummary = service.purchaseSummaryForTimeInterval(start, end);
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
        soldByFacilityChart.getData().clear();
        salesEvolutionChart.getData().clear();
        soldByFacilityChart.setTitle("Sin datos");
        salesEvolutionChart.setTitle("Sin datos");
    }


    private void applySliceStyle(PieChart.Data slice, int total) {
        int value = (int) slice.getPieValue();
        String tooltipText = String.format(Locale.forLanguageTag("es-ES"),
                "%s: %d bono(s) (%.1f%%)",
                slice.getName(),
                value,
                total == 0 ? 0.0 : 100.0 * value / total);
        String color = colorFor(slice.getName());

        slice.nodeProperty().addListener((obs, oldNode, node) -> {
            if (node != null) {
                node.setStyle("-fx-pie-color: " + color + ";");
                Tooltip.install(node, new Tooltip(tooltipText));
            }
        });
    }

    private String colorFor(String facility) {
        return colorByFacility.computeIfAbsent(facility,
                key -> FACILITY_PALETTE.get(colorByFacility.size() % FACILITY_PALETTE.size()));
    }

    private void showData(PurchasesSummary summary, List<PeriodicityMember> members) {
        soldByFacilityChart.setTitle("Bonos vendidos por tipo");
        salesEvolutionChart.setTitle("Evolución de ventas");

        updateSoldByFacilityChart(summary);
        updateSalesEvolutionChart(summary, members);


    }

    // ---------- Scene ----------

    private void initScene() {
        soldByFacilityChart = createSoldByFacilityChart();
        salesEvolutionChart = createSalesEvolutionChart();
        setScene(new Scene(createHalfSplitLayout()));
    }

    private GridPane createHalfSplitLayout() {
        var grid = new GridPane();
        grid.getColumnConstraints().addAll(createHalfColumn(), createHalfColumn());
        grid.getRowConstraints().add(createFullHeightRow());
        grid.add(soldByFacilityChart, 0, 0);
        grid.add(salesEvolutionChart, 1, 0);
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

    private PieChart createSoldByFacilityChart() {
        var chart = new PieChart();
        chart.setTitle("Bonos vendidos por tipo");

        chart.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                this.dashBoardScreen.getHostPanel().show(MapScreen.SCREEN_NAME);
            }
        });

        return chart;
    }

    private LineChart<Number, Number> createSalesEvolutionChart() {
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
        chart.setTitle("Evolución de ventas");
        return chart;
    }

    // ---------- Chart updates ----------

    private void updateSoldByFacilityChart(PurchasesSummary summary) {
        var entries = summary.soldByFacility().entrySet().stream().toList();
        int total = entries.stream().mapToInt(e -> e.getValue()).sum();

        var slices = entries.stream()
                .map(e -> new PieChart.Data(e.getKey().toString(), e.getValue()))
                .toList();

        for (var slice : slices) {
            int value = (int) slice.getPieValue();
            String tooltipText = String.format(Locale.forLanguageTag("es-ES"),
                    "%s: %d bono(s) (%.1f%%)",
                    slice.getName(),
                    value,
                    total == 0 ? 0.0 : 100.0 * value / total);

            slice.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node != null) {
                    Tooltip.install(node, new Tooltip(tooltipText));
                }
            });
            applySliceStyle(slice, total);
        }
        soldByFacilityChart.setData(FXCollections.observableArrayList(slices));
        applyLegendColors();
    }

    private void applyEvolutionLegendColor() {
        salesEvolutionChart.applyCss();
        salesEvolutionChart.layout();

        salesEvolutionChart.lookupAll(".chart-legend-item").forEach(node -> {
            if (node instanceof Label label && label.getGraphic() != null) {
                label.getGraphic().setStyle("-fx-background-color: " + EVOLUTION_COLOR + ", white;");
            }
        });
    }


    private void updateSalesEvolutionChart(PurchasesSummary summary, List<PeriodicityMember> members) {
        salesEvolutionChart.getData().clear();

        currentLabels = members.stream().map(PeriodicityMember::getName).toList();
        var xAxis = (NumberAxis) salesEvolutionChart.getXAxis();
        xAxis.setLowerBound(0);
        xAxis.setUpperBound(Math.max(0, currentLabels.size() - 1));

        var voucherByPurchaseId = summary.vouchers().stream()
                .collect(Collectors.groupingBy(v -> v.getPurchase().getId()));

        var series = new XYChart.Series<Number, Number>();
        series.setName("Bonos vendidos");

        for (int i = 0; i < members.size(); i++) {
            var member = members.get(i);
            int sold = summary.purchases().stream()
                    .filter(purchase -> member.includesMoment(purchase.getPurchasedAt()))
                    .mapToInt(purchase -> voucherByPurchaseId
                            .getOrDefault(purchase.getId(), List.of())
                            .size())
                    .sum();

            series.getData().add(new XYChart.Data<Number, Number>(i, sold));
        }

        salesEvolutionChart.getData().add(series);
        applyEvolutionStyle(series, members);
        salesEvolutionChart.requestLayout();
        applyEvolutionLegendColor();

        // Habilitar clics interactivos en las etiquetas del eje X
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
        salesEvolutionChart.applyCss();
        salesEvolutionChart.layout();

        salesEvolutionChart.getXAxis().lookupAll("Text").forEach(node -> {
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

    private void applyLegendColors() {
        soldByFacilityChart.applyCss();
        soldByFacilityChart.layout();

        soldByFacilityChart.lookupAll(".chart-legend-item").forEach(node -> {
            if (!(node instanceof Label label) || label.getGraphic() == null) return;
            String color = colorByFacility.get(label.getText());
            if (color != null) {
                label.getGraphic().setStyle("-fx-background-color: " + color + ";");
            }
        });
    }

}
