package ips.clubmanagement.ui.admin.dashboard;

import ips.clubmanagement.db.tdg.course.CourseGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.service.course.CourseService;
import ips.clubmanagement.ui.admin.dashboard.periodicity.PeriodicityMember;
import ips.clubmanagement.ui.member.course.CourseDetailsDialog;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Side;
import javafx.scene.Cursor;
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
import javafx.scene.input.MouseButton;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class CourseStatsPanel extends AbstractStatsPanel {

    private final static CourseService courseService = Factories.service.createCourseService();

    // Palette large enough to avoid repeating colors within a single chart in most cases
    private static final List<String> PALETTE = List.of(
            "#1f77b4", "#ff7f0e", "#2ca02c", "#d62728",
            "#9467bd", "#8c564b", "#e377c2", "#7f7f7f",
            "#bcbd22", "#17becf", "#393b79", "#5254a3", "#6b6ecf"
    );
    private static final String BAR_COLOR = "#17becf";
    private static final String HIGHLIGHT_STYLE = "-fx-background-color: #fff3b0;";

    // Slice label -> color, one map per pie chart. Used for both slices and legend,
    // and rebuilt on every update so it only ever contains the labels currently shown
    private final Map<String, String> sportColors = new HashMap<>();
    private final Map<String, String> trainerColors = new HashMap<>();
    private final Map<String, String> facilityColors = new HashMap<>();
    private final DashboardScreen dashboardScreen;

    // UI Components
    private ListView<Course> coursesListView;
    private PieChart sportChart;
    private PieChart trainerChart;
    private PieChart facilityChart;
    private BarChart<String, Number> daysChart;

    // Current highlight in the course list: null means nothing is highlighted
    private Predicate<Course> highlightFilter;
    private String highlightKey;

    public CourseStatsPanel(DashboardScreen dashboardScreen) {
        this.dashboardScreen = dashboardScreen;
        Platform.runLater(this::initScene);
    }


    private LocalDate lastStart;
    private LocalDate lastEnd;
    @Override
    protected String getTabTitle() {
        return "Cursos";
    }

    @Override
    protected void onChange(LocalDate start, LocalDate end, List<PeriodicityMember> periodicityMembers) {
        if(start.equals(lastStart) && end.equals(lastEnd)) return;
        this.lastStart = start;
        this.lastEnd = end;

        var courses = courseService.findInTimeInterval(start, end);
        if(courses.isEmpty()) {
            showNoData();
        } else {
            showData(courses);
        }
    }

    private void showNoData() {
        Platform.runLater(() -> {
            resetHighlight();
            coursesListView.getItems().clear();
            sportChart.getData().clear();
            trainerChart.getData().clear();
            facilityChart.getData().clear();
            daysChart.getData().clear();
        });
    }

    public void showData(List<Course> courses) {
        if (courses == null || courses.isEmpty()) {
            showNoData();
            return;
        }

        Platform.runLater(() -> {
            // 1. Update left list (data changed, so any previous highlight is no longer valid)
            resetHighlight();
            coursesListView.setItems(FXCollections.observableArrayList(courses));

            // 2. Aggregate data
            Map<String, Long> sportsCount = courses.stream()
                    .filter(c -> c.getSport() != null)
                    .collect(Collectors.groupingBy(Course::getSport, Collectors.counting()));

            Map<String, Long> trainersCount = courses.stream()
                    .filter(c -> c.getTrainer() != null)
                    .collect(Collectors.groupingBy(c -> c.getTrainer().getName(), Collectors.counting()));

            Map<String, Long> facilitiesCount = courses.stream()
                    .filter(c -> c.getFacility() != null)
                    .collect(Collectors.groupingBy(c -> c.getFacility().getName(), Collectors.counting()));

            Map<DayOfWeek, Long> daysCount = courses.stream()
                    .filter(c -> c.getDaysOfWeek() != null)
                    .flatMap(c -> c.getDaysOfWeek().stream())
                    .collect(Collectors.groupingBy(day -> day, Collectors.counting()));

            // 3. Update charts. Each one says how a slice maps to a filter over the course list
            updatePieChart(sportChart, sportsCount, sportColors, "sport",
                    sport -> course -> sport.equals(course.getSport()));

            updatePieChart(trainerChart, trainersCount, trainerColors, "trainer",
                    name -> course -> course.getTrainer() != null
                            && name.equals(course.getTrainer().getName()));

            updatePieChart(facilityChart, facilitiesCount, facilityColors, "facility",
                    name -> course -> course.getFacility() != null
                            && name.equals(course.getFacility().getName()));

            updateBarChart(daysCount);

            // 4. Force a repaint once everything is updated (same as VoucherUsagePanel)
            repaint();
        });
    }

    // ---------- Course interaction ----------

    private void onCourseDoubleClicked(Course course) {
        CourseDetailsDialog.show(dashboardScreen.getParentWindow(), course);
    }

    // ---------- Course list highlight ----------

    /** Highlights the courses matching the filter; clicking the same element again clears it. */
    private void toggleHighlight(String key, Predicate<Course> filter) {
        if (key.equals(highlightKey)) {
            resetHighlight();
        } else {
            highlightKey = key;
            highlightFilter = filter;
        }
        coursesListView.refresh();
    }

    private void resetHighlight() {
        highlightKey = null;
        highlightFilter = null;
    }

    /** Visual only: it does not touch the selection model, so no selection listeners fire. */
    private void refreshHighlight(ListCell<Course> cell) {
        boolean highlighted = !cell.isEmpty()
                && !cell.isSelected() // let the selection color win over the highlight
                && highlightFilter != null
                && highlightFilter.test(cell.getItem());
        cell.setStyle(highlighted ? HIGHLIGHT_STYLE : null);
    }

    // ---------- Scene & Layout Initialization ----------

    private void initScene() {
        coursesListView = new ListView<>();

        // Show the course name in each cell, but keep the whole Course as the cell item
        coursesListView.setCellFactory(listView -> {
            ListCell<Course> cell = new ListCell<>() {
                @Override
                protected void updateItem(Course course, boolean empty) {
                    super.updateItem(course, empty);
                    setText(empty || course == null ? null : course.getName());
                    refreshHighlight(this);
                }
            };

            // Selecting/deselecting a row changes whether the highlight should be visible
            cell.selectedProperty().addListener((obs, wasSelected, isSelected) -> refreshHighlight(cell));

            // Double click with the primary button on a non-empty cell
            cell.setOnMouseClicked(event -> {
                if (event.getButton() == MouseButton.PRIMARY
                        && event.getClickCount() == 2
                        && !cell.isEmpty()) {
                    onCourseDoubleClicked(cell.getItem());
                }
            });

            return cell;
        });

        sportChart = createPieChart("Distribución por Deportes");
        trainerChart = createPieChart("Distribución por Entrenadores");
        facilityChart = createPieChart("Distribución por Instalaciones");
        daysChart = createBarChart("Frecuencia por Días de la Semana");

        TabPane rightTabPane = new TabPane();
        rightTabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        rightTabPane.getTabs().addAll(
                new Tab("Deportes", sportChart),
                new Tab("Entrenadores", trainerChart),
                new Tab("Instalaciones", facilityChart),
                new Tab("Días", daysChart)
        );

        GridPane grid = new GridPane();
        grid.getColumnConstraints().addAll(createHalfColumn(), createHalfColumn());
        grid.getRowConstraints().add(createFullHeightRow());
        grid.add(coursesListView, 0, 0);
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
        NumberAxis yAxis = new NumberAxis();
        yAxis.setTickUnit(1);
        yAxis.setMinorTickVisible(false);

        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle(title);
        chart.setLegendVisible(false);
        return chart;
    }

    // ---------- Pie charts ----------

    /**
     * @param keyPrefix identifies the chart in the highlight key (e.g. "sport")
     * @param matcher   given a slice name, returns the filter selecting that slice's courses
     */
    private void updatePieChart(PieChart chart,
                                Map<String, Long> data,
                                Map<String, String> colorMap,
                                String keyPrefix,
                                Function<String, Predicate<Course>> matcher) {
        long total = data.values().stream().mapToLong(Long::longValue).sum();

        // Rebuild the label -> color map from scratch so slices and legend share a single source of truth
        colorMap.clear();
        assignColors(data.keySet(), colorMap);

        // Alphabetical order keeps slice order and colors deterministic between updates
        List<PieChart.Data> slices = data.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                .map(e -> {
                    String name = e.getKey();
                    PieChart.Data slice = new PieChart.Data(name, e.getValue().doubleValue());
                    // IMPORTANT: the node listener must be attached BEFORE setData(...).
                    // PieChart creates the slice node synchronously inside setData, so a listener
                    // attached afterwards would never fire (no color, no tooltip, no click).
                    applySliceStyle(slice, colorMap.get(name), total,
                            () -> toggleHighlight(keyPrefix + ":" + name, matcher.apply(name)));
                    return slice;
                })
                .toList();

        chart.setData(FXCollections.observableArrayList(slices));
        applyPieLegendColors(chart, colorMap);
    }

    /** Assigns one palette color per label, in alphabetical order, cycling if there are more labels than colors. */
    private void assignColors(Collection<String> labels, Map<String, String> colorMap) {
        List<String> sortedLabels = labels.stream()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();

        for (int i = 0; i < sortedLabels.size(); i++) {
            colorMap.put(sortedLabels.get(i), PALETTE.get(i % PALETTE.size()));
        }
    }

    /** Applies the slice color, tooltip and click behavior as soon as the slice node exists. */
    private void applySliceStyle(PieChart.Data slice, String color, long total, Runnable onClick) {
        String tooltipText = buildTooltipText(slice.getName(), (long) slice.getPieValue(), total);

        slice.nodeProperty().addListener((obs, oldNode, node) -> {
            if (node != null) {
                node.setStyle("-fx-pie-color: " + color + ";");
                Tooltip.install(node, new Tooltip(tooltipText));

                // Click on a slice highlights its courses in the list
                node.setCursor(Cursor.HAND);
                node.setOnMouseClicked(event -> {
                    if (event.getButton() == MouseButton.PRIMARY) onClick.run();
                });
            }
        });
    }

    /** Tooltip format: "Name: N (P%)", with P using one decimal. */
    private String buildTooltipText(String name, long value, long total) {
        double percentage = total == 0 ? 0.0 : 100.0 * value / total;
        return String.format(Locale.forLanguageTag("es-ES"), "%s: %d (%.1f%%)", name, value, percentage);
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

    private void updateBarChart(Map<DayOfWeek, Long> daysCount) {
        daysChart.getData().clear();

        XYChart.Series<String, Number> series = new XYChart.Series<>();

        // Iterate through all days in logical order (Monday -> Sunday)
        for (DayOfWeek day : DayOfWeek.values()) {
            String dayName = day.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es-ES"));
            // Capitalize first letter safely
            dayName = dayName.substring(0, 1).toUpperCase() + dayName.substring(1);

            long count = daysCount.getOrDefault(day, 0L);
            XYChart.Data<String, Number> dataPoint = new XYChart.Data<>(dayName, count);

            // Apply constant style to every bar
            dataPoint.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node != null) {
                    node.setStyle("-fx-bar-fill: " + BAR_COLOR + ";");

                    // Click on a bar highlights courses held on (at least) that day
                    node.setCursor(Cursor.HAND);
                    node.setOnMouseClicked(event -> {
                        if (event.getButton() == MouseButton.PRIMARY) {
                            toggleHighlight("day:" + day, course ->
                                    course.getDaysOfWeek() != null && course.getDaysOfWeek().contains(day));
                        }
                    });
                }
            });

            series.getData().add(dataPoint);
        }

        daysChart.getData().add(series);
    }
}