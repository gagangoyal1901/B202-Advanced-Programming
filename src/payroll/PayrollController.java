package payroll;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.stage.Window;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.function.Function;

public final class PayrollController {
    private final EmployeeService employees;
    private final PayrollService payroll;
    private final PayrollReportExporter exporter;
    private final TableView<Employee> table = new TableView<>();
    private final TextField search = new TextField();
    private final TextField id = new TextField();
    private final TextField name = new TextField();
    private final TextField department = new TextField();
    private final ComboBox<String> type = new ComboBox<>(FXCollections.observableArrayList("Salaried", "Hourly"));
    private final TextField rate = new TextField();
    private final TextField hours = new TextField();
    private final Label rateLabel = new Label("Period salary");
    private final Label status = new Label("Ready");
    private final Label count = new Label();
    private final Label summary = new Label("Run payroll to calculate the total gross pay.");
    private final Label individual = new Label("Select an employee to calculate individual gross pay.");
    private final Button add = new Button("Add employee");
    private final Button update = new Button("Update");
    private final Button delete = new Button("Delete");
    private final Button clear = new Button("Clear form");
    private final Button calculate = new Button("Calculate individual");
    private final Button batch = new Button("Run payroll");
    private final Button export = new Button("Export CSV");
    private PayrollService.PayrollSummary lastSummary;
    private boolean busy;
    private boolean dark = true;
    private final BorderPane root = new BorderPane();
    private final ScrollPane scroll = new ScrollPane();
    private final VBox dashboard = new VBox(6);
    private final Label totalEmployees = new Label("0");
    private final Label salariedEmployees = new Label("0");
    private final Label hourlyEmployees = new Label("0");
    private final Label grossPayroll = new Label("—");
    private final Label salariedCaption = label("Salaried payroll", "muted");
    private final Label hourlyCaption = label("Hourly payroll", "muted");
    private final Label salariedPay = new Label("—");
    private final Label hourlyPay = new Label("—");
    private final Region salariedSegment = new Region();
    private final Region hourlySegment = new Region();
    private final Region emptySegment = new Region();
    private final HBox breakdownBar = new HBox(salariedSegment, hourlySegment, emptySegment);
    private final Button theme = new Button("Light mode");
    private final ToggleGroup navigation = new ToggleGroup();
    private VBox records;
    private VBox payrollPanel;
    private ToggleButton dashboardNav;
    private static final String STYLESHEET = Path.of("src", "payroll", "payroll.css").toAbsolutePath().toUri().toString();

    public PayrollController(EmployeeService employees, PayrollService payroll, PayrollReportExporter exporter) {
        this.employees = employees;
        this.payroll = payroll;
        this.exporter = exporter;
    }

    public Parent createView() {
        root.getStyleClass().addAll("app-root", "dark");
        root.getStylesheets().add(STYLESHEET);
        Label title = label("Employee Payroll Management System", "page-title");
        title.setWrapText(true);
        Label subtitle = label("Employee records and gross pay for one pay period", "muted");
        VBox heading = new VBox(2, title, subtitle);
        HBox.setHgrow(heading, Priority.ALWAYS);
        theme.getStyleClass().add("secondary-button");
        theme.setGraphic(icon("sun"));
        theme.setOnAction(event -> switchTheme());
        HBox header = new HBox(10, heading, theme);
        header.setAlignment(Pos.CENTER_LEFT);
        HBox cards = new HBox(8,
                metric("Total employees", totalEmployees, "users"),
                metric("Salaried employees", salariedEmployees, "briefcase"),
                metric("Hourly employees", hourlyEmployees, "clock"),
                metric("Gross payroll", grossPayroll, "wallet"));
        for (Node card : cards.getChildren()) HBox.setHgrow(card, Priority.ALWAYS);

        search.setPromptText("Search by employee ID or name");
        HBox.setHgrow(search, Priority.ALWAYS);
        count.getStyleClass().add("muted");
        HBox filter = new HBox(8, search, count);
        filter.setAlignment(Pos.CENTER_LEFT);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(label("No matching employees", "muted"));
        table.setMinHeight(198);
        table.setPrefHeight(210);
        table.getColumns().add(column("ID", Employee::getId, 65, false));
        table.getColumns().add(column("Name", Employee::getName, 125, false));
        table.getColumns().add(column("Department", Employee::getDepartment, 115, false));
        table.getColumns().add(column("Type", Employee::getType, 82, false));
        table.getColumns().add(column("Rate / salary", e -> money(e.getRate()), 98, true));
        table.getColumns().add(column("Hours", e -> e instanceof HourlyEmployee ? e.getHours().toPlainString() : "—", 62, true));
        table.getColumns().add(column("Gross pay", e -> money(e.calculateGrossPay()), 100, true));
        VBox.setVgrow(table, Priority.ALWAYS);
        individual.setWrapText(true);
        individual.setMinHeight(Region.USE_PREF_SIZE);
        individual.getStyleClass().add("muted");
        calculate.getStyleClass().add("secondary-button");
        calculate.setGraphic(icon("calculator"));
        HBox individualActions = new HBox(8, individual, calculate);
        individualActions.setAlignment(Pos.CENTER_LEFT);
        individual.setMinWidth(0);
        HBox.setHgrow(individual, Priority.ALWAYS);
        calculate.setMinWidth(Region.USE_PREF_SIZE);
        records = panel(label("Employee directory", "section-title"), filter, table, individualActions);
        records.setMinWidth(580);
        HBox.setHgrow(records, Priority.ALWAYS);

        type.setMaxWidth(Double.MAX_VALUE);
        type.setValue("Salaried");
        type.valueProperty().addListener((obs, oldValue, newValue) -> configureType());
        id.setPromptText("E007");
        name.setPromptText("Full name");
        department.setPromptText("Department");
        rate.setPromptText("€0.00");
        hours.setPromptText("0.00");
        rate.setAccessibleText("Pay amount in euros");
        for (TextField field : List.of(id, name, department, rate, hours)) field.setMaxWidth(Double.MAX_VALUE);
        GridPane fields = new GridPane();
        fields.setHgap(8);
        fields.setVgap(5);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints constraint = new ColumnConstraints();
            constraint.setPercentWidth(50);
            constraint.setHgrow(Priority.ALWAYS);
            fields.getColumnConstraints().add(constraint);
        }
        fields.add(field(label("Employee ID", "field-label"), id), 0, 0);
        fields.add(field(label("Employment type", "field-label"), type), 1, 0);
        fields.add(field(label("Name", "field-label"), name), 0, 1, 2, 1);
        fields.add(field(label("Department", "field-label"), department), 0, 2, 2, 1);
        rateLabel.getStyleClass().add("field-label");
        fields.add(field(rateLabel, rate), 0, 3);
        fields.add(field(label("Hours worked", "field-label"), hours), 1, 3);
        add.getStyleClass().add("primary-button");
        add.setGraphic(icon("plus"));
        update.getStyleClass().add("update-button");
        delete.getStyleClass().add("danger-button");
        clear.getStyleClass().add("secondary-button");
        add.setMaxWidth(Double.MAX_VALUE);
        clear.setMaxWidth(Double.MAX_VALUE);
        update.setMaxWidth(Double.MAX_VALUE);
        delete.setMaxWidth(Double.MAX_VALUE);
        HBox primaryActions = new HBox(6, add, clear);
        HBox.setHgrow(add, Priority.ALWAYS);
        HBox.setHgrow(clear, Priority.ALWAYS);
        HBox actions = new HBox(6, update, delete);
        HBox.setHgrow(update, Priority.ALWAYS);
        HBox.setHgrow(delete, Priority.ALWAYS);
        VBox form = panel(label("Employee details", "section-title"), fields, primaryActions, actions);
        form.setPrefWidth(266);
        form.setMinWidth(250);
        form.setMaxWidth(310);
        HBox content = new HBox(8, records, form);
        VBox.setVgrow(content, Priority.ALWAYS);

        summary.setText("Run payroll to calculate the gross payroll.");
        summary.setWrapText(true);
        summary.setMinHeight(Region.USE_PREF_SIZE);
        summary.getStyleClass().add("muted");
        salariedSegment.getStyleClass().add("salaried-segment");
        hourlySegment.getStyleClass().add("hourly-segment");
        emptySegment.getStyleClass().add("empty-segment");
        for (Region segment : List.of(salariedSegment, hourlySegment, emptySegment)) {
            segment.setMinWidth(0);
            segment.setPrefHeight(8);
        }
        breakdownBar.setMinHeight(8);
        breakdownBar.setMaxHeight(8);
        breakdownBar.getStyleClass().add("breakdown-bar");
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(breakdownBar.widthProperty());
        clip.heightProperty().bind(breakdownBar.heightProperty());
        clip.setArcWidth(8);
        clip.setArcHeight(8);
        breakdownBar.setClip(clip);
        breakdownBar.widthProperty().addListener((obs, oldValue, newValue) -> updateBreakdown());
        VBox salaried = new VBox(2, salariedCaption, salariedPay);
        VBox hourly = new VBox(2, hourlyCaption, hourlyPay);
        salariedCaption.setWrapText(true);
        hourlyCaption.setWrapText(true);
        salariedPay.getStyleClass().addAll("breakdown-value", "salaried-value");
        hourlyPay.getStyleClass().addAll("breakdown-value", "hourly-value");
        salariedPay.setWrapText(true);
        hourlyPay.setWrapText(true);
        HBox.setHgrow(salaried, Priority.ALWAYS);
        HBox.setHgrow(hourly, Priority.ALWAYS);
        HBox amounts = new HBox(18, salaried, hourly);
        VBox breakdown = new VBox(4, amounts, breakdownBar, summary);
        breakdown.setMinWidth(0);
        breakdownBar.setMinWidth(0);
        HBox.setHgrow(breakdown, Priority.ALWAYS);
        batch.getStyleClass().add("primary-button");
        batch.setGraphic(icon("play"));
        export.getStyleClass().add("export-button");
        export.setGraphic(icon("download"));
        batch.setMaxWidth(Double.MAX_VALUE);
        export.setMaxWidth(Double.MAX_VALUE);
        HBox payrollActions = new HBox(6, batch, export);
        payrollActions.setAlignment(Pos.CENTER_RIGHT);
        HBox payrollContent = new HBox(12, breakdown, payrollActions);
        payrollContent.setAlignment(Pos.CENTER_LEFT);
        payrollPanel = panel(label("Payroll breakdown", "section-title"), payrollContent);
        status.setWrapText(true);
        status.setMinHeight(Region.USE_PREF_SIZE);
        status.getStyleClass().add("status-line");
        dashboard.getStyleClass().add("dashboard");
        dashboard.getChildren().addAll(header, cards, content, payrollPanel, status);
        dashboard.setMinWidth(0);
        scroll.setContent(dashboard);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.getStyleClass().add("dashboard-scroll");
        root.setCenter(scroll);
        root.setLeft(sidebar());
        search.textProperty().addListener((obs, oldValue, newValue) -> refreshTable());
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, selected) -> {
            if (selected != null) populate(selected);
            else resetForm();
            individual.setText("Select an employee to calculate individual gross pay.");
            updateButtons();
        });
        add.setOnAction(event -> changeEmployee("Employee added and saved.", () -> employees.add(readForm())));
        update.setOnAction(event -> changeEmployee("Employee updated and saved.", () -> employees.update(selected().getId(), readForm())));
        delete.setOnAction(event -> deleteEmployee());
        clear.setOnAction(event -> { table.getSelectionModel().clearSelection(); resetForm(); updateButtons(); });
        calculate.setOnAction(event -> {
            Employee employee = selected();
            individual.setText(employee.getId() + " · " + employee.getName() + ": " + money(payroll.calculateIndividual(employee)));
            status.setText("Individual gross pay calculated.");
        });
        batch.setOnAction(event -> runPayroll());
        export.setOnAction(event -> exportPayroll());
        configureType();
        refreshTable();
        updateMetrics();
        updateButtons();
        return root;
    }

    private static Label label(String text, String style) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        return label;
    }

    private static VBox panel(Node... children) {
        VBox panel = new VBox(6, children);
        panel.getStyleClass().add("panel");
        return panel;
    }

    private static VBox field(Label label, Node input) {
        label.setWrapText(true);
        label.setLabelFor(input);
        return new VBox(2, label, input);
    }

    private static VBox metric(String caption, Label value, String symbol) {
        Label label = label(caption, "muted");
        label.setWrapText(true);
        HBox heading = new HBox(7, icon(symbol), label);
        heading.setAlignment(Pos.CENTER_LEFT);
        value.getStyleClass().add("metric-value");
        value.setWrapText(true);
        value.setMinWidth(0);
        VBox card = new VBox(3, heading, value);
        card.getStyleClass().add("metric-card");
        card.setMinWidth(0);
        card.setPrefWidth(185);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private VBox sidebar() {
        Label brand = label("Payroll", "brand");
        HBox brandRow = new HBox(8, icon("wallet"), brand);
        brandRow.setAlignment(Pos.CENTER_LEFT);
        dashboardNav = nav("Dashboard", "dashboard", () -> { scroll.setVvalue(0); dashboard.requestFocus(); });
        ToggleButton employeeNav = nav("Employees", "users", () -> focusSection(records, search));
        ToggleButton payrollNav = nav("Payroll", "calculator", () -> focusSection(payrollPanel, batch));
        ToggleButton reportsNav = nav("Reports", "download", () -> {
            focusSection(payrollPanel, export.isDisabled() ? batch : export);
            if (lastSummary == null && !busy) status.setText("Run payroll before exporting a report.");
        });
        dashboardNav.setSelected(true);
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Button appearance = new Button("Appearance", icon("sun"));
        appearance.getStyleClass().add("nav-action");
        appearance.setMaxWidth(Double.MAX_VALUE);
        appearance.setOnAction(event -> switchTheme());
        Button exit = new Button("Exit", icon("exit"));
        exit.getStyleClass().add("nav-action");
        exit.setMaxWidth(Double.MAX_VALUE);
        exit.setOnAction(event -> root.getScene().getWindow().hide());
        VBox sidebar = new VBox(8, brandRow, label("WORKSPACE", "sidebar-caption"), dashboardNav,
                employeeNav, payrollNav, reportsNav, spacer, appearance, exit);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(148);
        sidebar.setMinWidth(148);
        return sidebar;
    }

    private ToggleButton nav(String text, String symbol, Runnable action) {
        ToggleButton button = new ToggleButton(text, icon(symbol));
        button.getStyleClass().add("nav-action");
        button.setToggleGroup(navigation);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> { button.setSelected(true); action.run(); });
        return button;
    }

    private void focusSection(Node section, Node target) {
        double range = dashboard.getHeight() - scroll.getViewportBounds().getHeight();
        double position = dashboard.sceneToLocal(section.localToScene(section.getBoundsInLocal())).getMinY();
        if (range > 0) scroll.setVvalue(Math.max(0, Math.min(1, position / range)));
        target.requestFocus();
    }

    private void switchTheme() {
        dark = !dark;
        root.getStyleClass().removeAll("dark", "light");
        root.getStyleClass().add(dark ? "dark" : "light");
        theme.setText(dark ? "Light mode" : "Dark mode");
        theme.setGraphic(icon(dark ? "sun" : "moon"));
    }

    private static StackPane icon(String name) {
        String path = switch (name) {
            case "wallet" -> "M2 5 H18 V16 H2 Z M13 8 H18 V13 H13 Z";
            case "users" -> "M7 8 A3 3 0 1 0 7 2 A3 3 0 1 0 7 8 M1 17 V14 Q1 10 7 10 Q13 10 13 14 V17 M14 3 A3 3 0 0 1 14 9 M15 11 Q19 12 19 16";
            case "briefcase" -> "M2 6 H18 V17 H2 Z M6 6 V3 H14 V6 M2 11 H18";
            case "clock" -> "M10 1 A9 9 0 1 0 10 19 A9 9 0 1 0 10 1 M10 5 V10 L14 12";
            case "dashboard" -> "M2 2 H8 V8 H2 Z M12 2 H18 V8 H12 Z M2 12 H8 V18 H2 Z M12 12 H18 V18 H12 Z";
            case "calculator" -> "M4 1 H16 V19 H4 Z M7 5 H13 M7 9 H8 M12 9 H13 M7 13 H8 M12 13 H13 M7 16 H8 M12 16 H13";
            case "download" -> "M10 2 V13 M5 8 L10 13 L15 8 M3 14 V18 H17 V14";
            case "play" -> "M5 2 L17 10 L5 18 Z";
            case "plus" -> "M10 3 V17 M3 10 H17";
            case "exit" -> "M9 2 H2 V18 H9 M7 10 H19 M15 6 L19 10 L15 14";
            case "moon" -> "M14 2 A9 9 0 1 0 18 15 A8 8 0 0 1 14 2";
            default -> "M10 6 A4 4 0 1 0 10 14 A4 4 0 1 0 10 6 M10 1 V3 M10 17 V19 M1 10 H3 M17 10 H19 M3 3 L5 5 M15 15 L17 17 M3 17 L5 15 M15 5 L17 3";
        };
        SVGPath shape = new SVGPath();
        shape.setContent(path);
        shape.getStyleClass().add("line-icon");
        StackPane pane = new StackPane(shape);
        pane.setMinSize(20, 20);
        pane.setPrefSize(20, 20);
        pane.setMaxSize(20, 20);
        pane.setMouseTransparent(true);
        return pane;
    }

    private static String money(BigDecimal value) {
        DecimalFormat format = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        return "€" + format.format(value);
    }

    private void updateMetrics() {
        List<Employee> all = employees.getAll();
        long salaried = all.stream().filter(SalariedEmployee.class::isInstance).count();
        totalEmployees.setText(Integer.toString(all.size()));
        salariedEmployees.setText(Long.toString(salaried));
        hourlyEmployees.setText(Long.toString(all.size() - salaried));
        grossPayroll.setText(lastSummary == null ? "—" : money(lastSummary.totalPay()));
        salariedPay.setText(lastSummary == null ? "—" : money(lastSummary.salariedPay()));
        hourlyPay.setText(lastSummary == null ? "—" : money(lastSummary.hourlyPay()));
        if (lastSummary != null && lastSummary.totalPay().signum() > 0) {
            BigDecimal percentage = lastSummary.salariedPay().multiply(BigDecimal.valueOf(100))
                    .divide(lastSummary.totalPay(), 1, java.math.RoundingMode.HALF_UP);
            salariedCaption.setText("Salaried payroll · " + percentage.toPlainString() + "%");
            hourlyCaption.setText("Hourly payroll · " + BigDecimal.valueOf(100).subtract(percentage).toPlainString() + "%");
        } else {
            salariedCaption.setText("Salaried payroll");
            hourlyCaption.setText("Hourly payroll");
        }
        updateBreakdown();
    }

    private void updateBreakdown() {
        double width = breakdownBar.getWidth();
        double share = lastSummary == null || lastSummary.totalPay().signum() == 0 ? 0 :
                lastSummary.salariedPay().divide(lastSummary.totalPay(), 10, java.math.RoundingMode.HALF_UP).doubleValue();
        boolean hasPay = lastSummary != null && lastSummary.totalPay().signum() > 0;
        setSegment(salariedSegment, hasPay ? width * share : 0);
        setSegment(hourlySegment, hasPay ? width * (1 - share) : 0);
        setSegment(emptySegment, hasPay ? 0 : width);
        breakdownBar.setAccessibleText(hasPay ? "Salaried " + Math.round(share * 100) + " percent, hourly " + (100 - Math.round(share * 100)) + " percent" : "No payroll breakdown available");
    }

    private static void setSegment(Region segment, double width) {
        segment.setPrefWidth(width);
        segment.setMaxWidth(width);
    }

    private TableColumn<Employee, String> column(String title, Function<Employee, String> value, double width, boolean numeric) {
        TableColumn<Employee, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        column.setPrefWidth(width);
        column.setMinWidth(Math.min(width, 55));
        if (numeric) column.setComparator((a, b) -> numericValue(a).compareTo(numericValue(b)));
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setTooltip(empty || item == null ? null : new Tooltip(item));
                setAlignment(numeric ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
                getStyleClass().removeAll("salaried-type", "hourly-type");
                if (!empty && "Type".equals(title)) getStyleClass().add("Salaried".equals(item) ? "salaried-type" : "hourly-type");
            }
        });
        return column;
    }

    private static BigDecimal numericValue(String value) {
        return value == null || "—".equals(value) ? BigDecimal.ZERO : new BigDecimal(value.replace("€", "").replace(",", ""));
    }

    private void configureType() {
        boolean hourly = "Hourly".equals(type.getValue());
        rateLabel.setText(hourly ? "Hourly rate" : "Period salary");
        hours.setDisable(!hourly || busy);
        if (!hourly) hours.clear();
    }

    private void refreshTable() {
        table.getSelectionModel().clearSelection();
        table.setItems(FXCollections.observableArrayList(employees.search(search.getText())));
        count.setText(table.getItems().size() + " of " + employees.getAll().size() + " employees");
        resetForm();
        updateButtons();
    }

    private void populate(Employee employee) {
        id.setText(employee.getId());
        name.setText(employee.getName());
        department.setText(employee.getDepartment());
        type.setValue(employee.getType());
        rate.setText(employee.getRate().toPlainString());
        hours.setText(employee instanceof HourlyEmployee ? employee.getHours().toPlainString() : "");
    }

    private void resetForm() {
        id.clear(); name.clear(); department.clear(); rate.clear(); hours.clear();
        type.setValue("Salaried");
    }

    private Employee selected() {
        Employee employee = table.getSelectionModel().getSelectedItem();
        if (employee == null) throw new IllegalArgumentException("Select an employee first.");
        return employee;
    }

    private Employee readForm() {
        BigDecimal payRate = decimal(rate.getText(), rateLabel.getText());
        if ("Hourly".equals(type.getValue())) {
            return new HourlyEmployee(id.getText(), name.getText(), department.getText(), payRate,
                    decimal(hours.getText(), "Hours worked"));
        }
        return new SalariedEmployee(id.getText(), name.getText(), department.getText(), payRate);
    }

    private BigDecimal decimal(String text, String field) {
        if (!text.strip().matches("[0-9]{1,12}(\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException(field + " must be a non-negative number with up to two decimal places.");
        }
        return new BigDecimal(text.strip());
    }

    @FunctionalInterface
    private interface EmployeeChange { void execute() throws IOException; }

    private void changeEmployee(String message, EmployeeChange change) {
        try {
            change.execute();
            lastSummary = null;
            summary.setText("Employee records changed. Run payroll to refresh the summary.");
            refreshTable();
            updateMetrics();
            status.setText(message);
        } catch (IOException | IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void deleteEmployee() {
        Employee employee = selected();
        Alert confirmation = dialog(Alert.AlertType.CONFIRMATION, "Delete employee", "Delete " + employee.getId() + " – " + employee.getName() + "?", root.getScene().getWindow(), dark, ButtonType.YES, ButtonType.NO);
        if (confirmation.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            changeEmployee("Employee deleted and saved.", () -> employees.delete(employee.getId()));
        }
    }

    private void runPayroll() {
        List<Employee> snapshot = employees.getAll();
        lastSummary = null;
        busy = true;
        updateMetrics();
        summary.setText("Calculating payroll for all employees...");
        status.setText("Payroll calculation in progress.");
        updateButtons();
        Task<PayrollService.PayrollSummary> task = new Task<>() {
            @Override
            protected PayrollService.PayrollSummary call() {
                return payroll.calculateBatch(snapshot, true);
            }
        };
        task.setOnSucceeded(event -> {
            lastSummary = task.getValue();
            busy = false;
            updateMetrics();
            summary.setText("Payroll calculated for " + lastSummary.entries().size() + " employees.");
            status.setText("Parallel payroll calculation completed.");
            updateButtons();
        });
        task.setOnFailed(event -> {
            busy = false;
            updateMetrics();
            summary.setText("Payroll calculation failed. Run payroll again.");
            updateButtons();
            showError(task.getException().getMessage());
        });
        Thread worker = new Thread(task, "payroll-worker");
        worker.setDaemon(true);
        worker.start();
    }

    private void exportPayroll() {
        if (lastSummary == null) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export payroll report");
        chooser.setInitialFileName("payroll-report.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        File file = chooser.showSaveDialog(table.getScene().getWindow());
        if (file == null) return;
        try {
            Path target = file.toPath().toAbsolutePath().normalize();
            Path employeeFile = Path.of("data", "employees.csv").toAbsolutePath().normalize();
            if (target.toString().equalsIgnoreCase(employeeFile.toString()) ||
                    (java.nio.file.Files.exists(target) && java.nio.file.Files.exists(employeeFile)
                    && java.nio.file.Files.isSameFile(target, employeeFile))) {
                throw new IOException("Choose a different filename. The employee data file cannot be overwritten.");
            }
            exporter.export(target, lastSummary);
            status.setText("Payroll report exported to " + target.getFileName() + ".");
        } catch (IOException ex) { showError(ex.getMessage()); }
    }

    private void updateButtons() {
        boolean selected = table.getSelectionModel().getSelectedItem() != null;
        add.setDisable(busy);
        update.setDisable(busy || !selected);
        delete.setDisable(busy || !selected);
        clear.setDisable(busy);
        calculate.setDisable(busy || !selected);
        batch.setDisable(busy || employees.getAll().isEmpty());
        export.setDisable(busy || lastSummary == null);
        table.setDisable(busy);
        search.setDisable(busy);
        for (TextField field : List.of(id, name, department, rate)) field.setDisable(busy);
        type.setDisable(busy);
        hours.setDisable(busy || !"Hourly".equals(type.getValue()));
    }

    private void showError(String message) {
        String detail = message == null || message.isBlank() ? "An unexpected error occurred." : message;
        status.setText(detail);
        dialog(Alert.AlertType.ERROR, "Operation could not be completed", detail, root.getScene().getWindow(), dark, ButtonType.OK).showAndWait();
    }

    static Alert dialog(Alert.AlertType type, String heading, String message, Window owner, boolean dark, ButtonType... buttons) {
        Alert alert = new Alert(type, "", buttons);
        if (owner != null) alert.initOwner(owner);
        alert.setTitle(type == Alert.AlertType.ERROR ? "Error" : "Confirmation");
        alert.setHeaderText(null);
        DialogPane pane = alert.getDialogPane();
        pane.getStylesheets().add(STYLESHEET);
        pane.getStyleClass().addAll("app-root", dark ? "dark" : "light", "payroll-dialog");
        Label title = label(heading, "section-title");
        title.setWrapText(true);
        title.setMinWidth(0);
        Label detail = new Label(message == null || message.isBlank() ? "An unexpected error occurred." : message);
        detail.setWrapText(true);
        detail.setMinWidth(0);
        detail.setMinHeight(Region.USE_PREF_SIZE);
        detail.setMaxWidth(Double.MAX_VALUE);
        VBox content = new VBox(12, title, detail);
        content.setPadding(new Insets(4));
        ScrollPane messageArea = new ScrollPane(content);
        messageArea.setFitToWidth(true);
        messageArea.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        messageArea.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        messageArea.setPrefViewportWidth(440);
        messageArea.setPrefViewportHeight(message != null && message.length() > 250 ? 230 : 135);
        pane.setContent(messageArea);
        pane.setPrefWidth(500);
        pane.setMinHeight(Region.USE_PREF_SIZE);
        alert.setResizable(true);
        return alert;
    }
}