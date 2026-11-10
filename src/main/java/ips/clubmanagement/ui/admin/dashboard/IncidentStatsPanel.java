package ips.clubmanagement.ui.admin.dashboard;

import ips.clubmanagement.db.tdg.incident.IncidentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentGateway.IncidentRecord;
import ips.clubmanagement.db.tdg.incident.IncidentGateway.IncidentSnapshotDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.ui.admin.dashboard.periodicity.PeriodicityMember;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Side;
import javafx.scene.Scene;
import javafx.scene.chart.PieChart;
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

public class IncidentStatsPanel extends AbstractStatsPanel {

    // Palette large enough to avoid repeating colors within a single chart in most cases
    private static final List<String> PALETTE = List.of(
            "#1f77b4", "#ff7f0e", "#2ca02c", "#d62728",
            "#9467bd", "#8c564b", "#e377c2", "#7f7f7f",
            "#bcbd22", "#17becf", "#393b79", "#5254a3", "#6b6ecf"
    );
    private static final Locale LOCALE = Locale.forLanguageTag("es-ES");
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String UNKNOWN_LABEL = "Desconocido";
    private final DashboardScreen dashboardScreen;

    /** A list row: the snapshot plus the up-to-date status of the same incident (null if not found). */
    private record IncidentRow(IncidentSnapshotDto snapshot, String currentStatus) {}

    // Slice label -> color, one map per pie chart. Used for both slices and legend,
    // and rebuilt on every update so it only ever contains the labels currently shown
    private final Map<String, String> statusColors = new HashMap<>();
    private final Map<String, String> facilityColors = new HashMap<>();

    private final static IncidentService incidentService = Factories.service.forIncident();

    // UI Components
    private ListView<IncidentRow> incidentsListView;
    private PieChart statusChart;
    private PieChart facilityChart;

    public IncidentStatsPanel(DashboardScreen screen) {
        this.dashboardScreen = screen;
        Platform.runLater(this::initScene);
    }

    @Override
    protected String getTabTitle() {
        return "Incidencias";
    }

    @Override
    protected void onChange(LocalDate start, LocalDate end, List<PeriodicityMember> periodicityMembers) {
        var snapshots = incidentService.findSnapshot(start, end);
        var all = incidentService.findAll();
        if(snapshots.isEmpty()) {
            showNoInfo();
        } else {
            showInfo(snapshots, all);
        }
    }

    // ---------- Public display methods ----------

    public void showNoInfo() {
        Platform.runLater(() -> {
            incidentsListView.getItems().clear();
            statusChart.getData().clear();
            facilityChart.getData().clear();
        });
    }

    /**
     * @param snapshots incidents with the status reconstructed at the end date of the interval
     * @param records   all the incidents with their current data (used to look up the current status)
     */
    public void showInfo(List<IncidentSnapshotDto> snapshots, List<IncidentRecord> records) {
        if (snapshots == null || snapshots.isEmpty()) {
            showNoInfo();
            return;
        }
        List<IncidentRecord> safeRecords = records == null ? List.of() : records;

        Platform.runLater(() -> {
            // 1. Update left list: each snapshot paired with the current status of its incident
            Map<Integer, String> currentStatusById = safeRecords.stream()
                    .filter(r -> r.id() != null)
                    .collect(Collectors.toMap(
                            IncidentRecord::id,
                            r -> Objects.toString(r.status(), ""),
                            (first, second) -> second)); // keep the last one if an id is repeated

            List<IncidentRow> rows = snapshots.stream()
                    .map(s -> new IncidentRow(s, currentStatusById.get(s.id())))
                    .toList();
            incidentsListView.setItems(FXCollections.observableArrayList(rows));

            // 2. Aggregate data
            // Case-insensitive alphabetical order keeps slice order and colors deterministic
            Map<String, Long> statusCount = snapshots.stream()
                    .collect(Collectors.groupingBy(
                            s -> labelOrUnknown(s.status()),
                            () -> new TreeMap<>(String.CASE_INSENSITIVE_ORDER),
                            Collectors.counting()));

            Map<String, Long> facilityCount = snapshots.stream()
                    .collect(Collectors.groupingBy(
                            s -> labelOrUnknown(s.facilityName()),
                            () -> new TreeMap<>(String.CASE_INSENSITIVE_ORDER),
                            Collectors.counting()));

            // 3. Update charts
            updatePieChart(statusChart, statusCount, statusColors);
            updatePieChart(facilityChart, facilityCount, facilityColors);

            // 4. Force a repaint once everything is updated (same as the other panels)
            repaint();
        });
    }

    // ---------- Scene & Layout Initialization ----------

    private void initScene() {
        incidentsListView = new ListView<>();

        // Show a readable description in each cell, but keep the whole row as the cell item
        incidentsListView.setCellFactory(listView -> {
            ListCell<IncidentRow> cell = new ListCell<>() {
                @Override
                protected void updateItem(IncidentRow row, boolean empty) {
                    super.updateItem(row, empty);
                    setText(empty || row == null ? null : describeRow(row));
                }
            };

            // Add your cell event handlers here (cell.getItem().snapshot() is the snapshot)

            return cell;
        });

        statusChart = createPieChart("Distribución por Estado", "Consultar y reasignar incidencias");
        facilityChart = createPieChart("Distribución por Instalación", "Plano interactivo de las instalaciones");

        TabPane rightTabPane = new TabPane();
        rightTabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        rightTabPane.getTabs().addAll(
                new Tab("Estados", statusChart),
                new Tab("Instalaciones", facilityChart)
        );

        GridPane grid = new GridPane();
        grid.getColumnConstraints().addAll(createHalfColumn(), createHalfColumn());
        grid.getRowConstraints().add(createFullHeightRow());
        grid.add(incidentsListView, 0, 0);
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

    private PieChart createPieChart(String title, String navTo) {
        PieChart chart = new PieChart();
        chart.setTitle(title);
        chart.setLegendSide(Side.BOTTOM);

        // Manejador de doble clic para todo el gráfico
        chart.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                this.dashboardScreen.getHostPanel().show(navTo);
            }
        });

        return chart;
    }

    // ---------- Row formatting ----------

    private String describeRow(IncidentRow row) {
        IncidentSnapshotDto s = row.snapshot();

        String createdAt = s.createdAt() == null
                ? "—"
                : s.createdAt().toLocalDateTime().format(DATE_TIME_FORMAT);
        String currentStatus = row.currentStatus() == null || row.currentStatus().isBlank()
                ? "—"
                : row.currentStatus();

        return String.format(
                "Incidencia #%s\nInstalación: %s\nTipo: %s\nEstado a la fecha: %s (Actual: %s)\nCreada el: %s",
                Objects.toString(s.id(), "—"),
                Objects.toString(s.facilityName(), "—"),
                Objects.toString(s.type(), "—"),
                Objects.toString(s.status(), "—"),
                currentStatus,
                createdAt
        );
    }

    private String labelOrUnknown(String value) {
        return value == null || value.isBlank() ? UNKNOWN_LABEL : value;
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
}