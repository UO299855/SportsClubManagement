package ips.clubmanagement.ui.admin.dashboard.comparison;

import ips.clubmanagement.ui.admin.receipt.ConsultReceiptBatchesPanel;
import ips.clubmanagement.ui.admin.receipt.ConsultReceiptsPanel;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Receipt;
import ips.clubmanagement.model.entity.ReceiptBatch;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService;
import ips.clubmanagement.model.service.receipt.ReceiptService;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

public class ComparativeReceiptStats extends AbstractComparativePanel {

    private static final ReceiptService receiptService = Factories.service.createReceiptService();
    private static final ReceiptBatchService batchService = Factories.service.createReceiptBatchService();

    private static final String PERIOD_1_COLOR = "#1f77b4";
    private static final String PERIOD_2_COLOR = "#ff7f0e";
    private static final Locale LOCALE = Locale.forLanguageTag("es-ES");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final int AMOUNT_BINS = 5;

    private final ComparativeDashboardScreen dashBoardScreen;

    // UI Components
    private Label period1ListHeader;
    private Label period2ListHeader;
    private ListView<Receipt> receiptsListView1;
    private ListView<Receipt> receiptsListView2;
    private BarChart<String, Number> amountChart;
    private BarChart<String, Number> batchSizesChart;

    public ComparativeReceiptStats(ComparativeDashboardScreen dashboardScreen) {
        this.dashBoardScreen = dashboardScreen;
        Platform.runLater(this::initScene);
    }

    @Override
    public String getTabTitle() {
        return "Recibos";
    }

    @Override
    public void onChange(ChangeInfo changeForPeriod1, ChangeInfo changeForPeriod2) {
        var receipts1 = receiptService.findInTimeInterval(
                changeForPeriod1.start(), changeForPeriod1.end());
        var batches1 = batchService.findInTimeInterval(
                changeForPeriod1.start(), changeForPeriod1.end());

        var receipts2 = receiptService.findInTimeInterval(
                changeForPeriod2.start(), changeForPeriod2.end());
        var batches2 = batchService.findInTimeInterval(
                changeForPeriod2.start(), changeForPeriod2.end());

        List<Receipt> safeReceipts1 = receipts1 == null ? List.of() : receipts1;
        List<ReceiptBatch> safeBatches1 = batches1 == null ? List.of() : batches1;
        List<Receipt> safeReceipts2 = receipts2 == null ? List.of() : receipts2;
        List<ReceiptBatch> safeBatches2 = batches2 == null ? List.of() : batches2;

        Platform.runLater(() -> {
            if (receiptsListView1 == null || amountChart == null || batchSizesChart == null) {
                initScene();
            }
            if (safeReceipts1.isEmpty() && safeBatches1.isEmpty()
                    && safeReceipts2.isEmpty() && safeBatches2.isEmpty()) {
                showNoInfo();
                return;
            }
            showInfo(
                    safeBatches1, safeReceipts1, changeForPeriod1,
                    safeBatches2, safeReceipts2, changeForPeriod2
            );
            repaint();
        });
    }

    private void showNoInfo() {
        period1ListHeader.setText("Periodo 1: sin recibos");
        period2ListHeader.setText("Periodo 2: sin recibos");
        receiptsListView1.getItems().clear();
        receiptsListView2.getItems().clear();
        amountChart.getData().clear();
        batchSizesChart.getData().clear();
    }

    private void showInfo(List<ReceiptBatch> batches1, List<Receipt> receipts1, ChangeInfo info1,
                          List<ReceiptBatch> batches2, List<Receipt> receipts2, ChangeInfo info2) {
        String labelPeriod1 = formatPeriodLabel("Periodo 1", info1.start(), info1.end());
        String labelPeriod2 = formatPeriodLabel("Periodo 2", info2.start(), info2.end());

        // 1. Update left lists
        period1ListHeader.setText(String.format("%s — %d recibo(s)", labelPeriod1, receipts1.size()));
        period2ListHeader.setText(String.format("%s — %d recibo(s)", labelPeriod2, receipts2.size()));
        receiptsListView1.setItems(FXCollections.observableArrayList(receipts1));
        receiptsListView2.setItems(FXCollections.observableArrayList(receipts2));

        // 2. Aggregate comparative data
        Map<String, long[]> alignedAmountRanges = groupAmountsInSharedRanges(receipts1, receipts2);

        Map<Integer, Long> batchSizes1 = groupBatchSizes(batches1);
        Map<Integer, Long> batchSizes2 = groupBatchSizes(batches2);

        // 3. Update charts
        updateAmountBarChart(alignedAmountRanges, labelPeriod1, labelPeriod2);
        updateBatchSizesBarChart(batchSizes1, labelPeriod1, batchSizes2, labelPeriod2);

        // 4. Force a repaint
        repaint();
    }

    private String formatPeriodLabel(String prefix, LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            return prefix;
        }
        return String.format("%s (%s - %s)",
                prefix, start.format(DATE_FORMAT), end.format(DATE_FORMAT));
    }

    // ---------- Scene ----------

    private void initScene() {
        period1ListHeader = createPeriodHeader("Periodo 1");
        period2ListHeader = createPeriodHeader("Periodo 2");
        receiptsListView1 = createReceiptListView();
        receiptsListView2 = createReceiptListView();

        GridPane leftListsPane = createLeftListsPane();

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
        grid.add(leftListsPane, 0, 0);
        grid.add(rightTabPane, 1, 0);

        setScene(new Scene(grid));
    }

    private GridPane createLeftListsPane() {
        VBox box1 = new VBox(4, period1ListHeader, receiptsListView1);
        VBox.setVgrow(receiptsListView1, Priority.ALWAYS);

        VBox box2 = new VBox(4, period2ListHeader, receiptsListView2);
        VBox.setVgrow(receiptsListView2, Priority.ALWAYS);

        GridPane listsGrid = new GridPane();
        listsGrid.getColumnConstraints().add(createFullWidthColumn());
        listsGrid.getRowConstraints().addAll(createHalfHeightRow(), createHalfHeightRow());
        listsGrid.add(box1, 0, 0);
        listsGrid.add(box2, 0, 1);
        return listsGrid;
    }

    private Label createPeriodHeader(String text) {
        Label label = new Label(text);
        label.setPadding(new Insets(6, 8, 2, 8));
        label.setStyle("-fx-font-weight: bold;");
        return label;
    }

    private ListView<Receipt> createReceiptListView() {
        ListView<Receipt> listView = new ListView<>();
        listView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Receipt receipt, boolean empty) {
                super.updateItem(receipt, empty);
                setText(empty || receipt == null ? null : describeReceipt(receipt));
            }
        });
        return listView;
    }

    private ColumnConstraints createHalfColumn() {
        ColumnConstraints column = new ColumnConstraints();
        column.setPercentWidth(50);
        return column;
    }

    private ColumnConstraints createFullWidthColumn() {
        ColumnConstraints column = new ColumnConstraints();
        column.setPercentWidth(100);
        return column;
    }

    private RowConstraints createFullHeightRow() {
        RowConstraints row = new RowConstraints();
        row.setVgrow(Priority.ALWAYS);
        return row;
    }

    private RowConstraints createHalfHeightRow() {
        RowConstraints row = new RowConstraints();
        row.setPercentHeight(50);
        row.setVgrow(Priority.ALWAYS);
        return row;
    }

    private BarChart<String, Number> createBarChart(String title, String xLabel, String yLabel) {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel(xLabel);

        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel(yLabel);
        yAxis.setTickUnit(1);
        yAxis.setMinorTickVisible(false);
        yAxis.setForceZeroInRange(true);

        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle(title);
        chart.setAnimated(false);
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

    // ---------- Data Aggregation ----------

    private Map<String, long[]> groupAmountsInSharedRanges(List<Receipt> receipts1, List<Receipt> receipts2) {
        List<Double> amounts1 = receipts1.stream()
                .map(Receipt::getAmount)
                .filter(Objects::nonNull)
                .toList();
        List<Double> amounts2 = receipts2.stream()
                .map(Receipt::getAmount)
                .filter(Objects::nonNull)
                .toList();

        Map<String, long[]> ranges = new LinkedHashMap<>();
        if (amounts1.isEmpty() && amounts2.isEmpty()) {
            return ranges;
        }

        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        if (!amounts1.isEmpty()) {
            min = Math.min(min, Collections.min(amounts1));
            max = Math.max(max, Collections.max(amounts1));
        }
        if (!amounts2.isEmpty()) {
            min = Math.min(min, Collections.min(amounts2));
            max = Math.max(max, Collections.max(amounts2));
        }

        if (min == max) {
            ranges.put(formatAmount(min), new long[]{amounts1.size(), amounts2.size()});
            return ranges;
        }

        double width = (max - min) / AMOUNT_BINS;
        long[] counts1 = new long[AMOUNT_BINS];
        long[] counts2 = new long[AMOUNT_BINS];

        for (double amount : amounts1) {
            int index = Math.min(AMOUNT_BINS - 1, (int) ((amount - min) / width));
            counts1[index]++;
        }
        for (double amount : amounts2) {
            int index = Math.min(AMOUNT_BINS - 1, (int) ((amount - min) / width));
            counts2[index]++;
        }

        for (int i = 0; i < AMOUNT_BINS; i++) {
            if (counts1[i] == 0 && counts2[i] == 0) continue;
            String label = formatAmount(min + i * width) + " – " + formatAmount(min + (i + 1) * width);
            long[] pair = ranges.computeIfAbsent(label, k -> new long[2]);
            pair[0] += counts1[i];
            pair[1] += counts2[i];
        }

        return ranges;
    }

    private Map<Integer, Long> groupBatchSizes(List<ReceiptBatch> batches) {
        return batches.stream()
                .collect(Collectors.groupingBy(
                        ReceiptBatch::getReceiptCount,
                        TreeMap::new,
                        Collectors.counting()));
    }

    // ---------- Chart Updates ----------

    private void updateAmountBarChart(Map<String, long[]> amountRanges,
                                      String labelPeriod1, String labelPeriod2) {
        amountChart.getData().clear();

        var xAxis = (CategoryAxis) amountChart.getXAxis();
        xAxis.setCategories(FXCollections.observableArrayList(amountRanges.keySet()));

        XYChart.Series<String, Number> series1 = new XYChart.Series<>();
        series1.setName(labelPeriod1);

        XYChart.Series<String, Number> series2 = new XYChart.Series<>();
        series2.setName(labelPeriod2);

        for (Map.Entry<String, long[]> entry : amountRanges.entrySet()) {
            String range = entry.getKey();
            long count1 = entry.getValue()[0];
            long count2 = entry.getValue()[1];

            series1.getData().add(createBarData(
                    range, count1, PERIOD_1_COLOR,
                    String.format(LOCALE, "%s — Rango %s: %d recibo(s)", labelPeriod1, range, count1)
            ));
            series2.getData().add(createBarData(
                    range, count2, PERIOD_2_COLOR,
                    String.format(LOCALE, "%s — Rango %s: %d recibo(s)", labelPeriod2, range, count2)
            ));
        }

        amountChart.getData().addAll(series1, series2);
        applyLegendColors(amountChart, List.of(PERIOD_1_COLOR, PERIOD_2_COLOR));
    }

    private void updateBatchSizesBarChart(Map<Integer, Long> batchSizes1, String labelPeriod1,
                                          Map<Integer, Long> batchSizes2, String labelPeriod2) {
        batchSizesChart.getData().clear();

        Set<Integer> allSizes = new TreeSet<>();
        allSizes.addAll(batchSizes1.keySet());
        allSizes.addAll(batchSizes2.keySet());

        List<String> categories = allSizes.stream().map(String::valueOf).toList();
        var xAxis = (CategoryAxis) batchSizesChart.getXAxis();
        xAxis.setCategories(FXCollections.observableArrayList(categories));

        XYChart.Series<String, Number> series1 = new XYChart.Series<>();
        series1.setName(labelPeriod1);

        XYChart.Series<String, Number> series2 = new XYChart.Series<>();
        series2.setName(labelPeriod2);

        for (Integer size : allSizes) {
            String category = String.valueOf(size);
            long count1 = batchSizes1.getOrDefault(size, 0L);
            long count2 = batchSizes2.getOrDefault(size, 0L);

            series1.getData().add(createBarData(
                    category, count1, PERIOD_1_COLOR,
                    String.format(LOCALE, "%s — %d recibo(s) por lote: %d lote(s)", labelPeriod1, size, count1)
            ));
            series2.getData().add(createBarData(
                    category, count2, PERIOD_2_COLOR,
                    String.format(LOCALE, "%s — %d recibo(s) por lote: %d lote(s)", labelPeriod2, size, count2)
            ));
        }

        batchSizesChart.getData().addAll(series1, series2);
        applyLegendColors(batchSizesChart, List.of(PERIOD_1_COLOR, PERIOD_2_COLOR));
    }

    private XYChart.Data<String, Number> createBarData(String category, long value,
                                                       String color, String tooltipText) {
        XYChart.Data<String, Number> dataPoint = new XYChart.Data<>(category, value);
        dataPoint.nodeProperty().addListener((obs, oldNode, node) -> {
            if (node != null) {
                node.setStyle("-fx-bar-fill: " + color + ";");
                Tooltip.install(node, new Tooltip(tooltipText));
            }
        });
        return dataPoint;
    }

    private void applyLegendColors(XYChart<?, ?> chart, List<String> colors) {
        chart.applyCss();
        chart.layout();

        List<Node> legendItems = new ArrayList<>(chart.lookupAll(".chart-legend-item"));
        for (int i = 0; i < legendItems.size() && i < colors.size(); i++) {
            if (legendItems.get(i) instanceof Label label && label.getGraphic() != null) {
                label.getGraphic().setStyle("-fx-background-color: " + colors.get(i) + ";");
            }
        }
    }
}
