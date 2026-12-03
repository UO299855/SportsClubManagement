package ips.clubmanagement.ui.admin.dashboard.comparison;

import ips.clubmanagement.ui.member.map.MapScreen;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.summary.InfoSummaryService;
import ips.clubmanagement.model.service.summary.InfoSummaryService.PurchasesSummary;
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

public class ComparativeVoucherSales extends AbstractComparativePanel {

    private static final InfoSummaryService service = Factories.service.createInfoSummaryService();

    private static final String PERIOD_1_COLOR = "#1f77b4";
    private static final String PERIOD_2_COLOR = "#ff7f0e";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private BarChart<String, Number> soldByFacilityChart;
    private LineChart<Number, Number> salesEvolutionChart;
    private List<String> currentLabels = List.of();
    private final ComparativeDashboardScreen dashBoardScreen;

    public ComparativeVoucherSales(ComparativeDashboardScreen dashboardScreen) {
        this.dashBoardScreen = dashboardScreen;
        Platform.runLater(this::initScene);
    }

    @Override
    public String getTabTitle() {
        return "Venta de bonos";
    }

    @Override
    public void onChange(ChangeInfo changeForPeriod1, ChangeInfo changeForPeriod2) {
        var optSummary1 = service.purchaseSummaryForTimeInterval(
                changeForPeriod1.start(), changeForPeriod1.end());
        var optSummary2 = service.purchaseSummaryForTimeInterval(
                changeForPeriod2.start(), changeForPeriod2.end());

        Platform.runLater(() -> {
            if (soldByFacilityChart == null || salesEvolutionChart == null) {
                initScene();
            }
            if (optSummary1.isEmpty() && optSummary2.isEmpty()) {
                showNoDataAvailable();
                return;
            }
            showData(
                    optSummary1.orElse(null), changeForPeriod1,
                    optSummary2.orElse(null), changeForPeriod2
            );
            repaint();
        });
    }

    private void showNoDataAvailable() {
        soldByFacilityChart.getData().clear();
        salesEvolutionChart.getData().clear();
        soldByFacilityChart.setTitle("Sin datos");
        salesEvolutionChart.setTitle("Sin datos");
    }

    private void showData(PurchasesSummary summary1, ChangeInfo info1,
                          PurchasesSummary summary2, ChangeInfo info2) {
        soldByFacilityChart.setTitle("Bonos vendidos por tipo");
        salesEvolutionChart.setTitle("Evolución de ventas");

        String labelPeriod1 = formatPeriodLabel("Periodo 1", info1.start(), info1.end());
        String labelPeriod2 = formatPeriodLabel("Periodo 2", info2.start(), info2.end());

        updateSoldByFacilityChart(summary1, labelPeriod1, summary2, labelPeriod2);
        updateSalesEvolutionChart(summary1, info1.periodicityMembers(), labelPeriod1,
                summary2, info2.periodicityMembers(), labelPeriod2);
    }

    private String formatPeriodLabel(String prefix, LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            return prefix;
        }
        return String.format("%s (%s - %s)",
                prefix, start.format(DATE_FORMATTER), end.format(DATE_FORMATTER));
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

    private BarChart<String, Number> createSoldByFacilityChart() {
        var xAxis = new CategoryAxis();
        var yAxis = new NumberAxis();
        yAxis.setForceZeroInRange(true);

        var chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle("Bonos vendidos por tipo");
        chart.setAnimated(false);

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
        chart.setTitle("Evolución de ventas");
        chart.setAnimated(false);
        return chart;
    }

    // ---------- Chart updates ----------

    private void updateSoldByFacilityChart(PurchasesSummary summary1, String labelPeriod1,
                                           PurchasesSummary summary2, String labelPeriod2) {
        soldByFacilityChart.getData().clear();

        Map<String, Integer> map1 = toFacilityCountMap(summary1);
        Map<String, Integer> map2 = toFacilityCountMap(summary2);

        Set<String> allFacilities = new TreeSet<>();
        allFacilities.addAll(map1.keySet());
        allFacilities.addAll(map2.keySet());

        var xAxis = (CategoryAxis) soldByFacilityChart.getXAxis();
        xAxis.setCategories(FXCollections.observableArrayList(allFacilities));

        int total1 = map1.values().stream().mapToInt(Integer::intValue).sum();
        int total2 = map2.values().stream().mapToInt(Integer::intValue).sum();

        var series1 = buildFacilitySeries(labelPeriod1, allFacilities, map1, total1, PERIOD_1_COLOR);
        var series2 = buildFacilitySeries(labelPeriod2, allFacilities, map2, total2, PERIOD_2_COLOR);

        soldByFacilityChart.getData().addAll(series1, series2);
        applyLegendColors(soldByFacilityChart, List.of(PERIOD_1_COLOR, PERIOD_2_COLOR), false);
    }

    private Map<String, Integer> toFacilityCountMap(PurchasesSummary summary) {
        if (summary == null) {
            return Map.of();
        }
        return summary.soldByFacility().entrySet().stream()
                .collect(Collectors.toMap(
                        e -> e.getKey().toString(),
                        Map.Entry::getValue,
                        Integer::sum
                ));
    }

    private XYChart.Series<String, Number> buildFacilitySeries(
            String seriesName, Set<String> facilities, Map<String, Integer> counts,
            int total, String color) {
        var series = new XYChart.Series<String, Number>();
        series.setName(seriesName);

        for (String facility : facilities) {
            int value = counts.getOrDefault(facility, 0);
            var data = new XYChart.Data<String, Number>(facility, value);

            String tooltipText = String.format(Locale.forLanguageTag("es-ES"),
                    "%s — %s: %d bono(s) (%.1f%%)",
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

    private void updateSalesEvolutionChart(PurchasesSummary summary1, List<PeriodicityMember> members1, String labelPeriod1,
                                           PurchasesSummary summary2, List<PeriodicityMember> members2, String labelPeriod2) {
        salesEvolutionChart.getData().clear();

        List<PeriodicityMember> safeMembers1 = members1 != null ? members1 : List.of();
        List<PeriodicityMember> safeMembers2 = members2 != null ? members2 : List.of();

        currentLabels = buildAlignedLabels(safeMembers1, safeMembers2);
        var xAxis = (NumberAxis) salesEvolutionChart.getXAxis();
        xAxis.setLowerBound(0);
        xAxis.setUpperBound(Math.max(0, currentLabels.size() - 1));

        var series1 = buildEvolutionSeries(labelPeriod1, summary1, safeMembers1, PERIOD_1_COLOR);
        var series2 = buildEvolutionSeries(labelPeriod2, summary2, safeMembers2, PERIOD_2_COLOR);

        salesEvolutionChart.getData().addAll(series1, series2);
        salesEvolutionChart.requestLayout();
        applyLegendColors(salesEvolutionChart, List.of(PERIOD_1_COLOR, PERIOD_2_COLOR), true);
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
            String seriesName, PurchasesSummary summary,
            List<PeriodicityMember> members, String color) {
        var voucherByPurchaseId = summary == null
                ? Map.<Object, List<?>>of()
                : summary.vouchers().stream()
                .collect(Collectors.groupingBy(v -> v.getPurchase().getId()));

        var series = new XYChart.Series<Number, Number>();
        series.setName(seriesName);

        for (int i = 0; i < members.size(); i++) {
            var member = members.get(i);
            int sold = summary == null ? 0 : summary.purchases().stream()
                    .filter(purchase -> member.includesMoment(purchase.getPurchasedAt()))
                    .mapToInt(purchase -> {
                        var vouchers = voucherByPurchaseId.get(purchase.getId());
                        return vouchers == null ? 0 : vouchers.size();
                    })
                    .sum();

            var point = new XYChart.Data<Number, Number>(i, sold);
            boolean canZoom = member.createPeriodicity().isPresent();
            String tooltipText = String.format(Locale.forLanguageTag("es-ES"),
                    "%s (%s): %d bono(s)",
                    seriesName, member.getName(), sold);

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
        salesEvolutionChart.applyCss();
        salesEvolutionChart.layout();

        salesEvolutionChart.getXAxis().lookupAll("Text").forEach(node -> {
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
