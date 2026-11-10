package ips.clubmanagement.ui.admin.dashboard;

import ips.clubmanagement.model.entity.Receipt;
import ips.clubmanagement.model.entity.ReceiptBatch;
import ips.clubmanagement.model.entity.ReceiptCourse;
import ips.clubmanagement.ui.admin.dashboard.periodicity.PeriodicityMember;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Side;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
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

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class ReceiptStatsPanel extends AbstractStatsPanel {

    // Palette large enough to avoid repeating colors within a single chart in most cases
    private static final List<String> PALETTE = List.of(
            "#1f77b4", "#ff7f0e", "#2ca02c", "#d62728",
            "#9467bd", "#8c564b", "#e377c2", "#7f7f7f",
            "#bcbd22", "#17becf", "#393b79", "#5254a3", "#6b6ecf"
    );
    private static final String BAR_COLOR = "#17becf";
    private static final Locale LOCALE = Locale.forLanguageTag("es-ES");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // Number of equal-width ranges used to group receipt amounts
    private static final int AMOUNT_BINS = 5;

    // Slice label -> color, one map per pie chart. Used for both slices and legend,
    // and rebuilt on every update so it only ever contains the labels currently shown
    private final Map<String, String> courseColors = new HashMap<>();
    private final Map<String, String> amountColors = new HashMap<>();

    // UI Components
    private ListView<Receipt> receiptsListView;
    private PieChart coursesChart;
    private PieChart amountChart;
    private BarChart<String, Number> batchSizesChart;

    public ReceiptStatsPanel() {
        Platform.runLater(this::initScene);
    }

    @Override
    protected String getTabTitle() {
        return "Recibos";
    }

    @Override
    protected void onChange(LocalDate start, LocalDate end, List<PeriodicityMember> periodicityMembers) {
        // TODO: load the batches and receipts for the interval and call
        //  showInfo(batches, receipts), or showNoInfo() when there is nothing to show
    }

    // ---------- Public display methods ----------

    public void showNoInfo() {
        Platform.runLater(() -> {
            receiptsListView.getItems().clear();
            coursesChart.getData().clear();
            amountChart.getData().clear();
            batchSizesChart.getData().clear();
        });
    }

    /**
     * @param batches  used ONLY for the batch size chart (their inner receipts are never inspected,
     *                 since the same receipt could appear in several batches)
     * @param receipts used for the list and for every other chart
     */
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

            // 2. Aggregate data
            // Case-insensitive alphabetical order keeps slice order and colors deterministic
            Map<String, Long> coursesCount = safeReceipts.stream()
                    .filter(r -> r.getCourses() != null)
                    .flatMap(r -> r.getCourses().stream())
                    .map(ReceiptCourse::getCourseName)
                    .filter(Objects::nonNull)
                    .collect(Collectors.groupingBy(
                            name -> name,
                            () -> new TreeMap<>(String.CASE_INSENSITIVE_ORDER),
                            Collectors.counting()));

            Map<String, Long> amountRanges = groupAmountsInRanges(safeReceipts);

            // Batch size (receipts per batch) -> number of batches, in ascending size order
            Map<Integer, Long> batchSizes = safeBatches.stream()
                    .collect(Collectors.groupingBy(
                            ReceiptBatch::getReceiptCount,
                            TreeMap::new,
                            Collectors.counting()));

            // 3. Update charts
            updatePieChart(coursesChart, coursesCount, courseColors);
            updatePieChart(amountChart, amountRanges, amountColors);
            updateBarChart(batchSizes);

            // 4. Force a repaint once everything is updated (same as the other panels)
            repaint();
        });
    }

    // ---------- Scene & Layout Initialization ----------

    private void initScene() {
        receiptsListView = new ListView<>();

        // Show a readable description in each cell, but keep the whole Receipt as the cell item
        receiptsListView.setCellFactory(listView -> {
            ListCell<Receipt> cell = new ListCell<>() {
                @Override
                protected void updateItem(Receipt receipt, boolean empty) {
                    super.updateItem(receipt, empty);
                    setText(empty || receipt == null ? null : describeReceipt(receipt));
                }
            };

            // Add your cell event handlers here (cell.getItem() is the Receipt)

            return cell;
        });

        coursesChart = createPieChart("Distribución por Cursos");
        amountChart = createPieChart("Distribución por Importes");
        batchSizesChart = createBarChart("Tamaño de los Lotes");

        TabPane rightTabPane = new TabPane();
        rightTabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        rightTabPane.getTabs().addAll(
                new Tab("Cursos", coursesChart),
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

    private PieChart createPieChart(String title) {
        PieChart chart = new PieChart();
        chart.setTitle(title);
        chart.setLegendSide(Side.BOTTOM);
        return chart;
    }

    private BarChart<String, Number> createBarChart(String title) {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Recibos por lote");

        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Número de lotes");
        yAxis.setTickUnit(1);
        yAxis.setMinorTickVisible(false);

        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle(title);
        chart.setLegendVisible(false);
        return chart;
    }

    // ---------- Receipt formatting & grouping ----------

    private String describeReceipt(Receipt receipt) {
        String date = receipt.getValueDate() == null ? "—" : receipt.getValueDate().format(DATE_FORMAT);
        String amount = receipt.getAmount() == null ? "—" : formatAmount(receipt.getAmount());

        return String.format("Recibo %s · Socio %s · %s · %s",
                Objects.toString(receipt.getId(), "—"),
                Objects.toString(receipt.getMemberId(), "—"),
                date,
                amount);
    }

    private String formatAmount(double amount) {
        return String.format(LOCALE, "%.2f €", amount);
    }

    /**
     * Groups receipt amounts into equal-width ranges between the min and max amount.
     * The result keeps range order (lowest first) and skips empty ranges.
     */
    private Map<String, Long> groupAmountsInRanges(List<Receipt> receipts) {
        List<Double> amounts = receipts.stream()
                .map(Receipt::getAmount)
                .filter(Objects::nonNull)
                .toList();

        Map<String, Long> ranges = new LinkedHashMap<>();
        if (amounts.isEmpty()) return ranges;

        double min = Collections.min(amounts);
        double max = Collections.max(amounts);

        // All receipts share the same amount: a single "range" is enough
        if (min == max) {
            ranges.put(formatAmount(min), (long) amounts.size());
            return ranges;
        }

        double width = (max - min) / AMOUNT_BINS;
        long[] counts = new long[AMOUNT_BINS];

        for (double amount : amounts) {
            // The max amount falls exactly on the upper edge, so it goes into the last range
            int index = Math.min(AMOUNT_BINS - 1, (int) ((amount - min) / width));
            counts[index]++;
        }

        for (int i = 0; i < AMOUNT_BINS; i++) {
            if (counts[i] == 0) continue;
            String label = formatAmount(min + i * width) + " – " + formatAmount(min + (i + 1) * width);
            // merge() in case rounding makes two ranges share the same label
            ranges.merge(label, counts[i], Long::sum);
        }

        return ranges;
    }

    // ---------- Pie charts ----------

    /** Slices keep the iteration order of {@code data}, so callers decide the order. */
    private void updatePieChart(PieChart chart, Map<String, Long> data, Map<String, String> colorMap) {
        long total = data.values().stream().mapToLong(Long::longValue).sum();

        // Rebuild the label -> color map from scratch so slices and legend share a single source of truth
        colorMap.clear();
        assignColors(data.keySet(), colorMap);

        List<PieChart.Data> slices = data.entrySet().stream()
                .map(e -> {
                    PieChart.Data slice = new PieChart.Data(e.getKey(), e.getValue().doubleValue());
                    // IMPORTANT: the node listener must be attached BEFORE setData(...).
                    // PieChart creates the slice node synchronously inside setData, so a listener
                    // attached afterwards would never fire (no color, no tooltip).
                    applySliceStyle(slice, colorMap.get(e.getKey()), total);
                    return slice;
                })
                .toList();

        chart.setData(FXCollections.observableArrayList(slices));
        applyPieLegendColors(chart, colorMap);
    }

    /** Assigns one palette color per label, in the given order, cycling if there are more labels than colors. */
    private void assignColors(Collection<String> orderedLabels, Map<String, String> colorMap) {
        int i = 0;
        for (String label : orderedLabels) {
            colorMap.put(label, PALETTE.get(i % PALETTE.size()));
            i++;
        }
    }

    /** Applies the slice color and tooltip as soon as the slice node exists. */
    private void applySliceStyle(PieChart.Data slice, String color, long total) {
        String tooltipText = buildTooltipText(slice.getName(), (long) slice.getPieValue(), total);

        slice.nodeProperty().addListener((obs, oldNode, node) -> {
            if (node != null) {
                node.setStyle("-fx-pie-color: " + color + ";");
                Tooltip.install(node, new Tooltip(tooltipText));

                // Add your slice event handlers here (e.g. node.setOnMouseClicked(...))
            }
        });
    }

    /** Tooltip format: "Name: N (P%)", with P using one decimal. */
    private String buildTooltipText(String name, long value, long total) {
        double percentage = total == 0 ? 0.0 : 100.0 * value / total;
        return String.format(LOCALE, "%s: %d (%.1f%%)", name, value, percentage);
    }

    /** Paints each legend symbol with the same color used by its slice. */
    private void applyPieLegendColors(PieChart chart, Map<String, String> colorMap) {
        chart.applyCss();
        chart.layout();

        chart.lookupAll(".chart-legend-item").forEach(node -> {
            if (!(node instanceof Label label) || label.getGraphic() == null) return;
            String color = colorMap.get(label.getText());
            if (color != null) {
                label.getGraphic().setStyle("-fx-background-color: " + color + ";");
            }
        });
    }

    // ---------- Bar chart ----------

    /** @param batchSizes number of receipts in a batch -> how many batches have that size (ascending) */
    private void updateBarChart(Map<Integer, Long> batchSizes) {
        batchSizesChart.getData().clear();

        XYChart.Series<String, Number> series = new XYChart.Series<>();

        for (Map.Entry<Integer, Long> entry : batchSizes.entrySet()) {
            XYChart.Data<String, Number> dataPoint =
                    new XYChart.Data<>(String.valueOf(entry.getKey()), entry.getValue());

            String tooltipText = String.format(LOCALE, "%d recibo(s) por lote: %d lote(s)",
                    entry.getKey(), entry.getValue());

            // Apply constant style to every bar
            dataPoint.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node != null) {
                    node.setStyle("-fx-bar-fill: " + BAR_COLOR + ";");
                    Tooltip.install(node, new Tooltip(tooltipText));

                    // Add your bar event handlers here
                }
            });

            series.getData().add(dataPoint);
        }

        batchSizesChart.getData().add(series);
    }
}