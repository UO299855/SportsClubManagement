package ips.clubmanagement.ui.admin.dashboard.comparison;

import ips.clubmanagement.ui.admin.incident.ManageIncidentsPanel;
import ips.clubmanagement.ui.member.map.MapScreen;
import ips.clubmanagement.db.tdg.incident.IncidentGateway.IncidentRecord;
import ips.clubmanagement.db.tdg.incident.IncidentGateway.IncidentSnapshotDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.incident.IncidentService;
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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

public class ComparativeIncidentStats extends AbstractComparativePanel {

    private static final IncidentService incidentService = Factories.service.forIncident();

    private static final String PERIOD_1_COLOR = "#1f77b4";
    private static final String PERIOD_2_COLOR = "#ff7f0e";
    private static final Locale LOCALE = Locale.forLanguageTag("es-ES");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String UNKNOWN_LABEL = "Desconocido";

    private final ComparativeDashboardScreen dashboardScreen;

    /** Fila del listado: snapshot a la fecha del periodo junto con el estado actual de la incidencia. */
    private record IncidentRow(IncidentSnapshotDto snapshot, String currentStatus) {}

    // UI Components
    private Label period1ListHeader;
    private Label period2ListHeader;
    private ListView<IncidentRow> incidentsListView1;
    private ListView<IncidentRow> incidentsListView2;
    private BarChart<String, Number> statusChart;
    private BarChart<String, Number> facilityChart;

    public ComparativeIncidentStats(ComparativeDashboardScreen dashboardScreen) {
        this.dashboardScreen = dashboardScreen;
        Platform.runLater(this::initScene);
    }

    @Override
    public String getTabTitle() {
        return "Incidencias";
    }

    @Override
    public void onChange(ChangeInfo changeForPeriod1, ChangeInfo changeForPeriod2) {
        var snapshots1 = incidentService.findSnapshot(
                changeForPeriod1.start(), changeForPeriod1.end());
        var snapshots2 = incidentService.findSnapshot(
                changeForPeriod2.start(), changeForPeriod2.end());
        var all = incidentService.findAll();

        List<IncidentSnapshotDto> safeSnapshots1 = snapshots1 == null ? List.of() : snapshots1;
        List<IncidentSnapshotDto> safeSnapshots2 = snapshots2 == null ? List.of() : snapshots2;
        List<IncidentRecord> safeRecords = all == null ? List.of() : all;

        Platform.runLater(() -> {
            if (incidentsListView1 == null || statusChart == null || facilityChart == null) {
                initScene();
            }
            if (safeSnapshots1.isEmpty() && safeSnapshots2.isEmpty()) {
                showNoInfo();
                return;
            }
            showInfo(
                    safeSnapshots1, changeForPeriod1,
                    safeSnapshots2, changeForPeriod2,
                    safeRecords
            );
            repaint();
        });
    }

    private void showNoInfo() {
        period1ListHeader.setText("Periodo 1: sin incidencias");
        period2ListHeader.setText("Periodo 2: sin incidencias");
        incidentsListView1.getItems().clear();
        incidentsListView2.getItems().clear();
        statusChart.getData().clear();
        facilityChart.getData().clear();
    }

    private void showInfo(List<IncidentSnapshotDto> snapshots1, ChangeInfo info1,
                          List<IncidentSnapshotDto> snapshots2, ChangeInfo info2,
                          List<IncidentRecord> records) {
        String labelPeriod1 = formatPeriodLabel("Periodo 1", info1.start(), info1.end());
        String labelPeriod2 = formatPeriodLabel("Periodo 2", info2.start(), info2.end());

        // 1. Update left lists
        Map<Integer, String> currentStatusById = records.stream()
                .filter(r -> r.id() != null)
                .collect(Collectors.toMap(
                        IncidentRecord::id,
                        r -> Objects.toString(r.status(), ""),
                        (first, second) -> second));

        period1ListHeader.setText(String.format("%s — %d incidencia(s)", labelPeriod1, snapshots1.size()));
        period2ListHeader.setText(String.format("%s — %d incidencia(s)", labelPeriod2, snapshots2.size()));

        incidentsListView1.setItems(FXCollections.observableArrayList(toIncidentRows(snapshots1, currentStatusById)));
        incidentsListView2.setItems(FXCollections.observableArrayList(toIncidentRows(snapshots2, currentStatusById)));

        // 2. Aggregate comparative data
        Map<String, Long> statusCount1 = groupByStatus(snapshots1);
        Map<String, Long> statusCount2 = groupByStatus(snapshots2);

        Map<String, Long> facilityCount1 = groupByFacility(snapshots1);
        Map<String, Long> facilityCount2 = groupByFacility(snapshots2);

        // 3. Update charts
        updateComparativeBarChart(statusChart, statusCount1, labelPeriod1, statusCount2, labelPeriod2);
        updateComparativeBarChart(facilityChart, facilityCount1, labelPeriod1, facilityCount2, labelPeriod2);

        // 4. Force a repaint
        repaint();
    }

    private List<IncidentRow> toIncidentRows(List<IncidentSnapshotDto> snapshots,
                                             Map<Integer, String> currentStatusById) {
        return snapshots.stream()
                .map(s -> new IncidentRow(s, currentStatusById.get(s.id())))
                .toList();
    }

    private Map<String, Long> groupByStatus(List<IncidentSnapshotDto> snapshots) {
        return snapshots.stream()
                .collect(Collectors.groupingBy(
                        s -> labelOrUnknown(s.status()),
                        () -> new TreeMap<>(String.CASE_INSENSITIVE_ORDER),
                        Collectors.counting()));
    }

    private Map<String, Long> groupByFacility(List<IncidentSnapshotDto> snapshots) {
        return snapshots.stream()
                .collect(Collectors.groupingBy(
                        s -> labelOrUnknown(s.facilityName()),
                        () -> new TreeMap<>(String.CASE_INSENSITIVE_ORDER),
                        Collectors.counting()));
    }

    private String formatPeriodLabel(String prefix, LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            return prefix;
        }
        return String.format("%s (%s - %s)",
                prefix, start.format(DATE_FORMAT), end.format(DATE_FORMAT));
    }

    // ---------- Scene & Layout Initialization ----------

    private void initScene() {
        period1ListHeader = createPeriodHeader("Periodo 1");
        period2ListHeader = createPeriodHeader("Periodo 2");
        incidentsListView1 = createIncidentListView();
        incidentsListView2 = createIncidentListView();

        GridPane leftListsPane = createLeftListsPane();

        statusChart = createBarChart(
                "Distribución por Estado",
                "Estado",
                "Número de incidencias",
                ManageIncidentsPanel.SCREEN_NAME
        );
        facilityChart = createBarChart(
                "Distribución por Instalación",
                "Instalación",
                "Número de incidencias",
                MapScreen.SCREEN_NAME
        );

        TabPane rightTabPane = new TabPane();
        rightTabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        rightTabPane.getTabs().addAll(
                new Tab("Estados", statusChart),
                new Tab("Instalaciones", facilityChart)
        );

        GridPane grid = new GridPane();
        grid.getColumnConstraints().addAll(createHalfColumn(), createHalfColumn());
        grid.getRowConstraints().add(createFullHeightRow());
        grid.add(leftListsPane, 0, 0);
        grid.add(rightTabPane, 1, 0);

        setScene(new Scene(grid));
    }

    private GridPane createLeftListsPane() {
        VBox box1 = new VBox(4, period1ListHeader, incidentsListView1);
        VBox.setVgrow(incidentsListView1, Priority.ALWAYS);

        VBox box2 = new VBox(4, period2ListHeader, incidentsListView2);
        VBox.setVgrow(incidentsListView2, Priority.ALWAYS);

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

    private ListView<IncidentRow> createIncidentListView() {
        ListView<IncidentRow> listView = new ListView<>();
        listView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(IncidentRow row, boolean empty) {
                super.updateItem(row, empty);
                setText(empty || row == null ? null : describeRow(row));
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

    private BarChart<String, Number> createBarChart(String title, String xLabel, String yLabel, String navTo) {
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

    // ---------- Bar charts ----------

    private void updateComparativeBarChart(BarChart<String, Number> chart,
                                           Map<String, Long> counts1, String labelPeriod1,
                                           Map<String, Long> counts2, String labelPeriod2) {
        chart.getData().clear();

        Set<String> allCategories = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        allCategories.addAll(counts1.keySet());
        allCategories.addAll(counts2.keySet());

        var xAxis = (CategoryAxis) chart.getXAxis();
        xAxis.setCategories(FXCollections.observableArrayList(allCategories));

        long total1 = counts1.values().stream().mapToLong(Long::longValue).sum();
        long total2 = counts2.values().stream().mapToLong(Long::longValue).sum();

        XYChart.Series<String, Number> series1 = buildSeries(
                labelPeriod1, allCategories, counts1, total1, PERIOD_1_COLOR);
        XYChart.Series<String, Number> series2 = buildSeries(
                labelPeriod2, allCategories, counts2, total2, PERIOD_2_COLOR);

        chart.getData().addAll(series1, series2);
        applyLegendColors(chart, List.of(PERIOD_1_COLOR, PERIOD_2_COLOR));
    }

    private XYChart.Series<String, Number> buildSeries(String seriesName,
                                                       Set<String> categories,
                                                       Map<String, Long> counts,
                                                       long total,
                                                       String color) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(seriesName);

        for (String category : categories) {
            long value = counts.getOrDefault(category, 0L);
            XYChart.Data<String, Number> dataPoint = new XYChart.Data<>(category, value);

            double percentage = total == 0 ? 0.0 : 100.0 * value / total;
            String tooltipText = String.format(LOCALE,
                    "%s — %s: %d (%.1f%%)",
                    category, seriesName, value, percentage);

            dataPoint.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node != null) {
                    node.setStyle("-fx-bar-fill: " + color + ";");
                    Tooltip.install(node, new Tooltip(tooltipText));
                }
            });
            series.getData().add(dataPoint);
        }
        return series;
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
