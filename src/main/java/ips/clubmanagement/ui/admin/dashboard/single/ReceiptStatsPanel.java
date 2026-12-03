package ips.clubmanagement.ui.admin.dashboard.single;

import ips.clubmanagement.ui.admin.receipt.ConsultReceiptBatchesPanel;
import ips.clubmanagement.ui.admin.receipt.ConsultReceiptsPanel;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Receipt;
import ips.clubmanagement.model.entity.ReceiptBatch;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService;
import ips.clubmanagement.model.service.receipt.ReceiptService;
import ips.clubmanagement.model.periodicity.PeriodicityMember;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class ReceiptStatsPanel extends AbstractStatsPanel {

    private final static ReceiptService receiptService = Factories.service.createReceiptService();
    private final static ReceiptBatchService batchService = Factories.service.createReceiptBatchService();

    private static final String BAR_COLOR = "#17becf";
    private static final Locale LOCALE = Locale.forLanguageTag("es-ES");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final int AMOUNT_BINS = 5;

    // UI Components
    private ListView<Receipt> receiptsListView;
    private BarChart<String, Number> amountChart; // Cambiado a BarChart
    private BarChart<String, Number> batchSizesChart;
    private final DashboardScreen dashBoardScreen;

    public ReceiptStatsPanel(DashboardScreen dashboardScreen) {
        this.dashBoardScreen = dashboardScreen;
        Platform.runLater(this::initScene);
    }

    @Override
    public String getTabTitle() {
        return "Recibos";
    }

    @Override
    public void onChange(LocalDate start, LocalDate end, List<PeriodicityMember> periodicityMembers) {
        var receipts = receiptService.findInTimeInterval(start, end);
        var batches = batchService.findInTimeInterval(start, end);
        if(receipts.isEmpty()) {
            showNoInfo();
        }else {
            showInfo(batches, receipts);
        }
    }

    public void showNoInfo() {
        Platform.runLater(() -> {
            receiptsListView.getItems().clear();
            amountChart.getData().clear();
            batchSizesChart.getData().clear();
        });
    }

    public void showInfo(List<ReceiptBatch> batches, List<Receipt> receipts) {
        List<ReceiptBatch> safeBatches = batches == null ? List.of() : batches;
        List<Receipt> safeReceipts = receipts == null ? List.of() : receipts;

        if (safeBatches.isEmpty() && safeReceipts.isEmpty()) {
            showNoInfo();
            return;
        }

        Platform.runLater(() -> {
            // 1. Update left list
            receiptsListView.setItems(FXCollections.observableArrayList(safeReceipts));

            // 2. Aggregate data (Eliminada la agrupación de cursos)
            Map<String, Long> amountRanges = groupAmountsInRanges(safeReceipts);

            Map<Integer, Long> batchSizes = safeBatches.stream()
                    .collect(Collectors.groupingBy(
                            ReceiptBatch::getReceiptCount,
                            TreeMap::new,
                            Collectors.counting()));

            // 3. Update charts
            updateAmountBarChart(amountRanges);
            updateBatchSizesBarChart(batchSizes);

            // 4. Force a repaint
            repaint();
        });
    }

    private void initScene() {
        receiptsListView = new ListView<>();
        receiptsListView.setCellFactory(listView -> new ListCell<>() {
            @Override
            protected void updateItem(Receipt receipt, boolean empty) {
                super.updateItem(receipt, empty);
                setText(empty || receipt == null ? null : describeReceipt(receipt));
            }
        });

        amountChart = createBarChart("Distribución por Importes", "Rango de importes", "Número de recibos");
        amountChart.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                this.dashBoardScreen.getHostPanel().show(ConsultReceiptsPanel.SCREEN_NAME);
            }
        });

        batchSizesChart = createBarChart("Tamaño de los Lotes", "Recibos por lote", "Número de lotes");
        batchSizesChart.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                this.dashBoardScreen.getHostPanel().show(ConsultReceiptBatchesPanel.SCREEN_NAME);
            }
        });

        TabPane rightTabPane = new TabPane();
        rightTabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        rightTabPane.getTabs().addAll(
                new Tab("Importes", amountChart),
                new Tab("Lotes", batchSizesChart)
        );

        GridPane grid = new GridPane();
        grid.getColumnConstraints().addAll(createHalfColumn(), createHalfColumn());
        grid.getRowConstraints().add(createFullHeightRow());
        grid.add(receiptsListView, 0, 0);
        grid.add(rightTabPane, 1, 0);

        setScene(new Scene(grid));
    }

    private ColumnConstraints createHalfColumn() {
        ColumnConstraints column = new ColumnConstraints();
        column.setPercentWidth(50);
        return column;
    }

    private RowConstraints createFullHeightRow() {
        RowConstraints row = new RowConstraints();
        row.setVgrow(Priority.ALWAYS);
        return row;
    }

    // Método refactorizado para soportar creación genérica de BarCharts
    private BarChart<String, Number> createBarChart(String title, String xLabel, String yLabel) {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel(xLabel);

        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel(yLabel);
        yAxis.setTickUnit(1);
        yAxis.setMinorTickVisible(false);

        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle(title);
        chart.setLegendVisible(false);
        return chart;
    }

    private String describeReceipt(Receipt receipt) {
        String date = receipt.getValueDate() == null ? "—" : receipt.getValueDate().format(DATE_FORMAT);
        String amount = receipt.getAmount() == null ? "—" : formatAmount(receipt.getAmount());

        String type = receipt.isIncorriente() ? "Reemisión" : "Normal";
        return String.format("Recibo %s · Socio %s · %s · %s · %s · Reclamación %s",
                Objects.toString(receipt.getId(), "—"),
                Objects.toString(receipt.getMemberId(), "—"),
                date,
                amount,
                type,
                Objects.toString(receipt.getClaimCount(), "0"));
    }

    private String formatAmount(double amount) {
        return String.format(LOCALE, "%.2f €", amount);
    }

    private Map<String, Long> groupAmountsInRanges(List<Receipt> receipts) {
        List<Double> amounts = receipts.stream()
                .map(Receipt::getAmount)
                .filter(Objects::nonNull)
                .toList();

        Map<String, Long> ranges = new LinkedHashMap<>();
        if (amounts.isEmpty()) return ranges;

        double min = Collections.min(amounts);
        double max = Collections.max(amounts);

        if (min == max) {
            ranges.put(formatAmount(min), (long) amounts.size());
            return ranges;
        }

        double width = (max - min) / AMOUNT_BINS;
        long[] counts = new long[AMOUNT_BINS];

        for (double amount : amounts) {
            int index = Math.min(AMOUNT_BINS - 1, (int) ((amount - min) / width));
            counts[index]++;
        }

        for (int i = 0; i < AMOUNT_BINS; i++) {
            if (counts[i] == 0) continue;
            String label = formatAmount(min + i * width) + " – " + formatAmount(min + (i + 1) * width);
            ranges.merge(label, counts[i], Long::sum);
        }

        return ranges;
    }

    private void updateAmountBarChart(Map<String, Long> amountRanges) {
        amountChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();

        for (Map.Entry<String, Long> entry : amountRanges.entrySet()) {
            XYChart.Data<String, Number> dataPoint = new XYChart.Data<>(entry.getKey(), entry.getValue());
            String tooltipText = String.format(LOCALE, "Rango %s: %d recibo(s)", entry.getKey(), entry.getValue());

            dataPoint.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node != null) {
                    node.setStyle("-fx-bar-fill: " + BAR_COLOR + ";");
                    Tooltip.install(node, new Tooltip(tooltipText));
                }
            });
            series.getData().add(dataPoint);
        }
        amountChart.getData().add(series);
    }

    private void updateBatchSizesBarChart(Map<Integer, Long> batchSizes) {
        batchSizesChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();

        for (Map.Entry<Integer, Long> entry : batchSizes.entrySet()) {
            XYChart.Data<String, Number> dataPoint = new XYChart.Data<>(String.valueOf(entry.getKey()), entry.getValue());
            String tooltipText = String.format(LOCALE, "%d recibo(s) por lote: %d lote(s)", entry.getKey(), entry.getValue());

            dataPoint.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node != null) {
                    node.setStyle("-fx-bar-fill: " + BAR_COLOR + ";");
                    Tooltip.install(node, new Tooltip(tooltipText));
                }
            });
            series.getData().add(dataPoint);
        }
        batchSizesChart.getData().add(series);
    }
}
