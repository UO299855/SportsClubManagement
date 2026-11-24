package ips.clubmanagement.ui.admin.dashboard.comparison;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.service.course.CourseService;
import ips.clubmanagement.ui.member.course.CourseDetailsDialog;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Cursor;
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
import javafx.scene.input.MouseButton;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class ComparativeCourseStats extends AbstractComparativePanel {

    private static final CourseService courseService = Factories.service.createCourseService();

    private static final String PERIOD_1_COLOR = "#1f77b4";
    private static final String PERIOD_2_COLOR = "#ff7f0e";
    private static final String HIGHLIGHT_STYLE = "-fx-background-color: #fff3b0;";
    private static final Locale LOCALE = Locale.forLanguageTag("es-ES");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ComparativeDashboardScreen dashboardScreen;

    // UI Components
    private Label period1ListHeader;
    private Label period2ListHeader;
    private ListView<Course> coursesListView1;
    private ListView<Course> coursesListView2;

    private BarChart<String, Number> sportChart;
    private BarChart<String, Number> trainerChart;
    private BarChart<String, Number> facilityChart;
    private BarChart<String, Number> daysChart;

    // Base header texts (without active highlight suffix)
    private String baseHeader1 = "Periodo 1";
    private String baseHeader2 = "Periodo 2";

    // Current highlight across both course lists: null means nothing is highlighted
    private Predicate<Course> highlightFilter;
    private String highlightKey;
    private String highlightDisplayLabel;

    // Interval cache to avoid unnecessary reloads
    private LocalDate lastStart1;
    private LocalDate lastEnd1;
    private LocalDate lastStart2;
    private LocalDate lastEnd2;

    public ComparativeCourseStats(ComparativeDashboardScreen dashboardScreen) {
        this.dashboardScreen = dashboardScreen;
        Platform.runLater(this::initScene);
    }

    @Override
    public String getTabTitle() {
        return "Cursos";
    }

    @Override
    public void onChange(ChangeInfo changeForPeriod1, ChangeInfo changeForPeriod2) {
        LocalDate start1 = changeForPeriod1.start();
        LocalDate end1 = changeForPeriod1.end();
        LocalDate start2 = changeForPeriod2.start();
        LocalDate end2 = changeForPeriod2.end();

        if (Objects.equals(start1, lastStart1) && Objects.equals(end1, lastEnd1)
                && Objects.equals(start2, lastStart2) && Objects.equals(end2, lastEnd2)) {
            return;
        }
        this.lastStart1 = start1;
        this.lastEnd1 = end1;
        this.lastStart2 = start2;
        this.lastEnd2 = end2;

        var courses1 = courseService.findInTimeInterval(start1, end1);
        var courses2 = courseService.findInTimeInterval(start2, end2);

        List<Course> safeCourses1 = courses1 == null ? List.of() : courses1;
        List<Course> safeCourses2 = courses2 == null ? List.of() : courses2;

        Platform.runLater(() -> {
            if (coursesListView1 == null || sportChart == null || daysChart == null) {
                initScene();
            }
            if (safeCourses1.isEmpty() && safeCourses2.isEmpty()) {
                showNoData();
                return;
            }
            showData(
                    safeCourses1, changeForPeriod1,
                    safeCourses2, changeForPeriod2
            );
            repaint();
        });
    }

    private void showNoData() {
        resetHighlight();
        baseHeader1 = "Periodo 1: sin cursos";
        baseHeader2 = "Periodo 2: sin cursos";
        updateHeaderTexts();

        coursesListView1.getItems().clear();
        coursesListView2.getItems().clear();
        sportChart.getData().clear();
        trainerChart.getData().clear();
        facilityChart.getData().clear();
        daysChart.getData().clear();
    }

    private void showData(List<Course> courses1, ChangeInfo info1,
                          List<Course> courses2, ChangeInfo info2) {
        // 1. Update left lists (data changed, so any previous highlight is no longer valid)
        resetHighlight();

        String labelPeriod1 = formatPeriodLabel("Periodo 1", info1.start(), info1.end());
        String labelPeriod2 = formatPeriodLabel("Periodo 2", info2.start(), info2.end());

        baseHeader1 = String.format("%s — %d curso(s)", labelPeriod1, courses1.size());
        baseHeader2 = String.format("%s — %d curso(s)", labelPeriod2, courses2.size());
        updateHeaderTexts();

        coursesListView1.setItems(FXCollections.observableArrayList(courses1));
        coursesListView2.setItems(FXCollections.observableArrayList(courses2));

        // 2. Aggregate comparative data
        Map<String, Long> sportsCount1 = countBySport(courses1);
        Map<String, Long> sportsCount2 = countBySport(courses2);

        Map<String, Long> trainersCount1 = countByTrainer(courses1);
        Map<String, Long> trainersCount2 = countByTrainer(courses2);

        Map<String, Long> facilitiesCount1 = countByFacility(courses1);
        Map<String, Long> facilitiesCount2 = countByFacility(courses2);

        Map<DayOfWeek, Long> daysCount1 = countByDayOfWeek(courses1);
        Map<DayOfWeek, Long> daysCount2 = countByDayOfWeek(courses2);

        // 3. Update charts with click-to-highlight interaction across both course lists
        updateCategoryBarChart(
                sportChart,
                sportsCount1, labelPeriod1,
                sportsCount2, labelPeriod2,
                "sport",
                sport -> course -> sport.equals(course.getSport())
        );

        updateCategoryBarChart(
                trainerChart,
                trainersCount1, labelPeriod1,
                trainersCount2, labelPeriod2,
                "trainer",
                name -> course -> course.getTrainer() != null
                        && name.equals(course.getTrainer().getName())
        );

        updateCategoryBarChart(
                facilityChart,
                facilitiesCount1, labelPeriod1,
                facilitiesCount2, labelPeriod2,
                "facility",
                name -> course -> course.getFacility() != null
                        && name.equals(course.getFacility().getName())
        );

        updateDaysBarChart(daysCount1, labelPeriod1, daysCount2, labelPeriod2);
    }

    private String formatPeriodLabel(String prefix, LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            return prefix;
        }
        return String.format("%s (%s - %s)",
                prefix, start.format(DATE_FORMAT), end.format(DATE_FORMAT));
    }

    // ---------- Data Aggregation ----------

    private Map<String, Long> countBySport(List<Course> courses) {
        return courses.stream()
                .filter(c -> c.getSport() != null)
                .collect(Collectors.groupingBy(Course::getSport, Collectors.counting()));
    }

    private Map<String, Long> countByTrainer(List<Course> courses) {
        return courses.stream()
                .filter(c -> c.getTrainer() != null && c.getTrainer().getName() != null)
                .collect(Collectors.groupingBy(c -> c.getTrainer().getName(), Collectors.counting()));
    }

    private Map<String, Long> countByFacility(List<Course> courses) {
        return courses.stream()
                .filter(c -> c.getFacility() != null && c.getFacility().getName() != null)
                .collect(Collectors.groupingBy(c -> c.getFacility().getName(), Collectors.counting()));
    }

    private Map<DayOfWeek, Long> countByDayOfWeek(List<Course> courses) {
        return courses.stream()
                .filter(c -> c.getDaysOfWeek() != null)
                .flatMap(c -> c.getDaysOfWeek().stream())
                .collect(Collectors.groupingBy(day -> day, Collectors.counting()));
    }

    // ---------- Course Interaction & Cross-List Highlight ----------

    private void onCourseDoubleClicked(Course course) {
        CourseDetailsDialog.show(dashboardScreen.getHostPanel().getParentWindow(), course);
    }

    /** Highlights matching courses in both period lists; clicking the same bar again clears it. */
    private void toggleHighlight(String key, String displayLabel, Predicate<Course> filter) {
        if (key.equals(highlightKey)) {
            resetHighlight();
        } else {
            highlightKey = key;
            highlightDisplayLabel = displayLabel;
            highlightFilter = filter;
        }
        updateHeaderTexts();
        coursesListView1.refresh();
        coursesListView2.refresh();
    }

    private void resetHighlight() {
        highlightKey = null;
        highlightDisplayLabel = null;
        highlightFilter = null;
    }

    private void updateHeaderTexts() {
        if (period1ListHeader == null || period2ListHeader == null) return;
        String suffix = highlightDisplayLabel == null
                ? ""
                : " · Resaltado: " + highlightDisplayLabel;
        period1ListHeader.setText(baseHeader1 + suffix);
        period2ListHeader.setText(baseHeader2 + suffix);
    }

    /** Visual only: does not modify the selection model, so no selection listeners fire. */
    private void refreshHighlight(ListCell<Course> cell) {
        boolean highlighted = !cell.isEmpty()
                && !cell.isSelected()
                && highlightFilter != null
                && highlightFilter.test(cell.getItem());
        cell.setStyle(highlighted ? HIGHLIGHT_STYLE : null);
    }

    // ---------- Scene & Layout Initialization ----------

    private void initScene() {
        period1ListHeader = createPeriodHeader(baseHeader1);
        period2ListHeader = createPeriodHeader(baseHeader2);
        coursesListView1 = createCourseListView();
        coursesListView2 = createCourseListView();

        GridPane leftListsPane = createLeftListsPane();

        sportChart = createBarChart("Distribución por Deportes", "Deporte", "Número de cursos");
        trainerChart = createBarChart("Distribución por Entrenadores", "Entrenador", "Número de cursos");
        facilityChart = createBarChart("Distribución por Instalaciones", "Instalación", "Número de cursos");
        daysChart = createBarChart("Frecuencia por Días de la Semana", "Día de la semana", "Número de cursos");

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
        grid.add(leftListsPane, 0, 0);
        grid.add(rightTabPane, 1, 0);

        setScene(new Scene(grid));
    }

    private GridPane createLeftListsPane() {
        VBox box1 = new VBox(4, period1ListHeader, coursesListView1);
        VBox.setVgrow(coursesListView1, Priority.ALWAYS);

        VBox box2 = new VBox(4, period2ListHeader, coursesListView2);
        VBox.setVgrow(coursesListView2, Priority.ALWAYS);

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

    private ListView<Course> createCourseListView() {
        ListView<Course> listView = new ListView<>();

        listView.setCellFactory(lv -> {
            ListCell<Course> cell = new ListCell<>() {
                @Override
                protected void updateItem(Course course, boolean empty) {
                    super.updateItem(course, empty);
                    setText(empty || course == null ? null : course.getName());
                    refreshHighlight(this);
                }
            };

            cell.selectedProperty().addListener((obs, wasSelected, isSelected) -> refreshHighlight(cell));

            cell.setOnMouseClicked(event -> {
                if (event.getButton() == MouseButton.PRIMARY
                        && event.getClickCount() == 2
                        && !cell.isEmpty()) {
                    onCourseDoubleClicked(cell.getItem());
                }
            });

            return cell;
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

    // ---------- Comparative Bar Charts ----------

    private void updateCategoryBarChart(BarChart<String, Number> chart,
                                        Map<String, Long> counts1, String labelPeriod1,
                                        Map<String, Long> counts2, String labelPeriod2,
                                        String keyPrefix,
                                        Function<String, Predicate<Course>> matcher) {
        chart.getData().clear();

        Set<String> allCategories = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        allCategories.addAll(counts1.keySet());
        allCategories.addAll(counts2.keySet());

        var xAxis = (CategoryAxis) chart.getXAxis();
        xAxis.setCategories(FXCollections.observableArrayList(allCategories));

        long total1 = counts1.values().stream().mapToLong(Long::longValue).sum();
        long total2 = counts2.values().stream().mapToLong(Long::longValue).sum();

        XYChart.Series<String, Number> series1 = buildCategorySeries(
                labelPeriod1, allCategories, counts1, total1, PERIOD_1_COLOR, keyPrefix, matcher);
        XYChart.Series<String, Number> series2 = buildCategorySeries(
                labelPeriod2, allCategories, counts2, total2, PERIOD_2_COLOR, keyPrefix, matcher);

        chart.getData().addAll(series1, series2);
        applyLegendColors(chart, List.of(PERIOD_1_COLOR, PERIOD_2_COLOR));
    }

    private XYChart.Series<String, Number> buildCategorySeries(
            String seriesName,
            Set<String> categories,
            Map<String, Long> counts,
            long total,
            String color,
            String keyPrefix,
            Function<String, Predicate<Course>> matcher) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(seriesName);

        for (String category : categories) {
            long value = counts.getOrDefault(category, 0L);
            XYChart.Data<String, Number> dataPoint = new XYChart.Data<>(category, value);

            double percentage = total == 0 ? 0.0 : 100.0 * value / total;
            String tooltipText = String.format(LOCALE,
                    "%s — %s: %d curso(s) (%.1f%%)",
                    category, seriesName, value, percentage);

            Runnable onClick = () -> toggleHighlight(
                    keyPrefix + ":" + category,
                    category,
                    matcher.apply(category));

            dataPoint.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node != null) {
                    node.setStyle("-fx-bar-fill: " + color + ";");
                    Tooltip.install(node, new Tooltip(tooltipText));

                    node.setCursor(Cursor.HAND);
                    node.setOnMouseClicked(event -> {
                        if (event.getButton() == MouseButton.PRIMARY) {
                            onClick.run();
                        }
                    });
                }
            });

            series.getData().add(dataPoint);
        }
        return series;
    }

    private void updateDaysBarChart(Map<DayOfWeek, Long> daysCount1, String labelPeriod1,
                                    Map<DayOfWeek, Long> daysCount2, String labelPeriod2) {
        daysChart.getData().clear();

        List<String> dayCategories = new ArrayList<>(DayOfWeek.values().length);
        for (DayOfWeek day : DayOfWeek.values()) {
            dayCategories.add(formatDayName(day));
        }

        var xAxis = (CategoryAxis) daysChart.getXAxis();
        xAxis.setCategories(FXCollections.observableArrayList(dayCategories));

        XYChart.Series<String, Number> series1 = buildDaysSeries(
                labelPeriod1, daysCount1, PERIOD_1_COLOR);
        XYChart.Series<String, Number> series2 = buildDaysSeries(
                labelPeriod2, daysCount2, PERIOD_2_COLOR);

        daysChart.getData().addAll(series1, series2);
        applyLegendColors(daysChart, List.of(PERIOD_1_COLOR, PERIOD_2_COLOR));
    }

    private XYChart.Series<String, Number> buildDaysSeries(String seriesName,
                                                           Map<DayOfWeek, Long> daysCount,
                                                           String color) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(seriesName);

        for (DayOfWeek day : DayOfWeek.values()) {
            String dayName = formatDayName(day);
            long count = daysCount.getOrDefault(day, 0L);
            XYChart.Data<String, Number> dataPoint = new XYChart.Data<>(dayName, count);

            String tooltipText = String.format(LOCALE,
                    "%s — %s: %d curso(s)",
                    dayName, seriesName, count);

            dataPoint.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node != null) {
                    node.setStyle("-fx-bar-fill: " + color + ";");
                    Tooltip.install(node, new Tooltip(tooltipText));

                    node.setCursor(Cursor.HAND);
                    node.setOnMouseClicked(event -> {
                        if (event.getButton() == MouseButton.PRIMARY) {
                            toggleHighlight(
                                    "day:" + day,
                                    dayName,
                                    course -> course.getDaysOfWeek() != null
                                            && course.getDaysOfWeek().contains(day)
                            );
                        }
                    });
                }
            });

            series.getData().add(dataPoint);
        }
        return series;
    }

    private String formatDayName(DayOfWeek day) {
        String dayName = day.getDisplayName(TextStyle.FULL, LOCALE);
        return dayName.substring(0, 1).toUpperCase(LOCALE) + dayName.substring(1);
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