package ips.clubmanagement.ui.admin.dashboard;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.VoucherPurchase;
import ips.clubmanagement.model.service.voucher.purchase.VoucherPurchaseService;
import ips.clubmanagement.model.service.voucher.purchase.VoucherPurchaseService.*;

import ips.clubmanagement.model.service.voucher.purchase.impl.commands.SummaryForTimeInterval;
import ips.clubmanagement.ui.admin.dashboard.periodicity.PeriodicityMember;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.scene.Scene;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

public class VoucherSalesPanel extends AbstractStatsPanel {

    private final static VoucherPurchaseService service = Factories.service.createVoucherPurchaseService();

    private PieChart soldByFacilityChart;
    private LineChart<String, Number> salesEvolutionChart;

    public VoucherSalesPanel() {
        Platform.runLater(this::initScene);
    }

    @Override
    protected String getTabTitle() {
        return "Venta de bonos";
    }

    @Override
    protected void onChange(LocalDate start, LocalDate end, List<PeriodicityMember> periodicityMembers) {
        var optSummary = service.summaryForTimeInterval(start, end);
        if(optSummary.isEmpty()) {
            Platform.runLater(this::showNoDataAvailable);
            return;
        }
        Platform.runLater(() -> {
            showData(optSummary.get(), periodicityMembers);
            repaint();
        });
    }

    private void showNoDataAvailable() {
        // TODO
    }

    private void showData(PurchasesSummary summary, List<PeriodicityMember> members) {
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
        return chart;
    }

    private LineChart<String, Number> createSalesEvolutionChart() {
        var chart = new LineChart<String, Number>(new CategoryAxis(), new NumberAxis());
        chart.setTitle("Evolución de ventas");
        return chart;
    }

    // ---------- Chart updates ----------

    private void updateSoldByFacilityChart(PurchasesSummary summary) {
        var slices = summary.soldByFacility().entrySet().stream()
                .map(entry -> new PieChart.Data(entry.getKey().toString(), entry.getValue()))
                .toList();
        soldByFacilityChart.setData(FXCollections.observableArrayList(slices));
    }

    private void updateSalesEvolutionChart(PurchasesSummary summary, List<PeriodicityMember> members) {
        var voucherByPurchaseId = summary.vouchers().stream()
                .collect(Collectors.groupingBy(v -> v.getPurchase().getId()));

        var series = new XYChart.Series<String, Number>();
        series.setName("Bonos vendidos");

        for (var member : members) {
            int sold = summary.purchases().stream()
                    .filter(purchase -> member.includesMoment(purchase.getPurchasedAt()))
                    .mapToInt(purchase -> voucherByPurchaseId
                            .getOrDefault(purchase.getId(), List.of())
                            .size())
                    .sum();

            series.getData().add(new XYChart.Data<String, Number>(member.getName(), sold));
        }

        salesEvolutionChart.getData().setAll(series);
    }

}