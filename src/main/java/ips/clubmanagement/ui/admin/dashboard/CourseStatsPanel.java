package ips.clubmanagement.ui.admin.dashboard;

import ips.clubmanagement.db.tdg.course.CourseGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.service.course.CourseService;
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
import javafx.scene.control.ListView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class CourseStatsPanel extends AbstractStatsPanel {

    private final static CourseService courseService = Factories.service.createCourseService();

    // Extended palette to support more items before repeating colors
    private static final List<String> PALETTE = List.of(
            "#1f77b4", "#ff7f0e", "#2ca02c", "#d62728",
            "#9467bd", "#8c564b", "#e377c2", "#7f7f7f",
            "#bcbd22", "#17becf", "#393b79", "#5254a3", "#6b6ecf"
    );
    private static final String BAR_COLOR = "#17becf";

    // Maps to ensure consistent colors across updates
    private final Map<String, String> sportColors = new HashMap<>();
    private final Map<String, String> trainerColors = new HashMap<>();
    private final Map<String, String> facilityColors = new HashMap<>();

    // UI Components
    private ListView<String> coursesListView;
    private PieChart sportChart;
    private PieChart trainerChart;
    private PieChart facilityChart;
    private BarChart<String, Number> daysChart;

    public CourseStatsPanel() {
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
            // 1. Update left list
            coursesListView.setItems(FXCollections.observableArrayList(
                    courses.stream().map(Course::getName).toList()
            ));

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

            // 3. Update charts
            updatePieChart(sportChart, sportsCount, sportColors);
            updatePieChart(trainerChart, trainersCount, trainerColors);
            updatePieChart(facilityChart, facilitiesCount, facilityColors);
            updateBarChart(daysCount);
        });
    }

    // ---------- Scene & Layout Initialization ----------

    private void initScene() {
        coursesListView = new ListView<>();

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

    // ---------- Chart Updates & Styling ----------

    private void updatePieChart(PieChart chart, Map<String, Long> data, Map<String, String> colorMap) {
        long total = data.values().stream().mapToLong(Long::longValue).sum();

        List<PieChart.Data> slices = data.entrySet().stream()
                .map(e -> new PieChart.Data(e.getKey(), e.getValue()))
                .toList();

        chart.setData(FXCollections.observableArrayList(slices));

        for (PieChart.Data slice : slices) {
            String name = slice.getName();
            int value = (int) slice.getPieValue();

            // Assign color securely using module to allow infinite growth without OutOfBounds
            String color = colorMap.computeIfAbsent(name,
                    key -> PALETTE.get(colorMap.size() % PALETTE.size()));

            String tooltipText = String.format(Locale.forLanguageTag("es-ES"),
                    "%s: %d (%.1f%%)", name, value, total == 0 ? 0.0 : 100.0 * value / total);

            slice.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node != null) {
                    node.setStyle("-fx-pie-color: " + color + ";");
                    Tooltip.install(node, new Tooltip(tooltipText));
                }
            });
        }

        applyPieLegendColors(chart, colorMap);
    }

    private void applyPieLegendColors(PieChart chart, Map<String, String> colorMap) {
        chart.applyCss();
        chart.layout();

        chart.lookupAll(".chart-legend-item").forEach(node -> {
            if (node instanceof Label label && label.getGraphic() != null) {
                String color = colorMap.get(label.getText());
                if (color != null) {
                    label.getGraphic().setStyle("-fx-background-color: " + color + ";");
                }
            }
        });
    }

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
                }
            });

            series.getData().add(dataPoint);
        }

        daysChart.getData().add(series);
    }
}