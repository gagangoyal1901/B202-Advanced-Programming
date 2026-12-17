package payroll;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.*;

public final class PayrollTests {
    private static int passed;

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("payroll-tests-");
        try {
            runTests(directory);
            System.out.println("All " + passed + " checks passed.");
        } finally {
            try (var paths = Files.walk(directory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }

    private static void runTests(Path directory) throws Exception {
        Employee salaried = new SalariedEmployee("e001", "Anna Weber", "Finance", money("3200"));
        Employee hourly = new HourlyEmployee("E002", "Daniel Fischer", "Operations", money("18.50"), money("150"));
        Employee rounded = new HourlyEmployee("E003", "Test Employee", "Sales", money("10.25"), money("1.01"));
        PayrollService payroll = new PayrollService();
        check("Salaried gross pay", payroll.calculateIndividual(salaried).equals(money("3200.00")));
        check("Hourly gross pay", payroll.calculateIndividual(hourly).equals(money("2775.00")));
        check("Currency rounding", rounded.calculateGrossPay().equals(money("10.35")));
        check("ID normalization", salaried.getId().equals("E001"));
        rejects("Blank ID", IllegalArgumentException.class, () -> new SalariedEmployee("", "A", "B", money("10")));
        rejects("Invalid ID", IllegalArgumentException.class, () -> new SalariedEmployee("A,1", "A", "B", money("10")));
        rejects("Blank name", IllegalArgumentException.class, () -> new SalariedEmployee("A1", " ", "B", money("10")));
        rejects("Blank department", IllegalArgumentException.class, () -> new SalariedEmployee("A1", "A", "", money("10")));
        rejects("Negative salary", IllegalArgumentException.class, () -> new SalariedEmployee("A1", "A", "B", money("-1")));
        rejects("Negative hours", IllegalArgumentException.class, () -> new HourlyEmployee("A1", "A", "B", money("10"), money("-1")));
        rejects("Excess decimal places", IllegalArgumentException.class, () -> new SalariedEmployee("A1", "A", "B", money("1.001")));
        rejects("Out-of-range hours", IllegalArgumentException.class, () -> new HourlyEmployee("A1", "A", "B", money("10"), money("10001")));
        rejects("Newline in name", IllegalArgumentException.class, () -> new SalariedEmployee("A1", "A\nB", "B", money("10")));
        check("Zero pay allowed", new HourlyEmployee("A1", "A", "B", money("10"), money("0")).calculateGrossPay().equals(money("0.00")));

        Path data = directory.resolve("employees.csv");
        EmployeeFileRepository repository = new EmployeeFileRepository(data);
        EmployeeService service = new EmployeeService(repository);
        check("Missing file starts empty", service.getAll().isEmpty());
        service.add(salaried);
        service.add(hourly);
        check("Add and list employees", service.getAll().size() == 2);
        check("Search by ID", service.search("e001").equals(List.of(salaried)));
        check("Search by partial name", service.search("FISCH").equals(List.of(hourly)));
        check("Search without results", service.search("missing").isEmpty());
        rejects("Duplicate ID", IllegalArgumentException.class, () -> service.add(new SalariedEmployee("e001", "A", "B", money("1"))));
        rejects("Read-only snapshot", UnsupportedOperationException.class, () -> service.getAll().clear());
        rejects("Duplicate ID on update", IllegalArgumentException.class, () -> service.update("E002", salaried));
        rejects("Missing employee update", IllegalArgumentException.class, () -> service.update("MISSING", salaried));
        rejects("Missing employee delete", IllegalArgumentException.class, () -> service.delete("MISSING"));
        Employee changed = new HourlyEmployee("E001", "Anna, \"A\" Weber", "Finance", money("20"), money("100"));
        service.update("E001", changed);
        check("Update and change employee type", service.getAll().getFirst() instanceof HourlyEmployee);
        EmployeeService reloaded = new EmployeeService(repository);
        Employee restored = reloaded.getAll().getFirst();
        check("CSV quoted text round trip", restored.getName().equals(changed.getName()));
        check("CSV numerical round trip", restored.calculateGrossPay().equals(money("2000.00")));
        check("CSV reload preserves two employees", reloaded.getAll().size() == 2);
        service.delete("E002");
        check("Delete persists to CSV", new EmployeeService(repository).getAll().size() == 1);
        service.delete("E001");
        check("Empty employee file reloads", new EmployeeService(repository).getAll().isEmpty());

        List<Employee> staff = List.of(salaried, hourly, rounded);
        var sequential = payroll.calculateBatch(staff, false);
        var parallel = payroll.calculateBatch(staff, true);
        check("Sequential and parallel results match", sequential.equals(parallel));
        check("Payroll counts", parallel.salariedCount() == 1 && parallel.hourlyCount() == 2);
        check("Salaried subtotal", parallel.salariedPay().equals(money("3200.00")));
        check("Hourly subtotal", parallel.hourlyPay().equals(money("2785.35")));
        check("Total gross payroll", parallel.totalPay().equals(money("5985.35")));
        check("Empty payroll total", payroll.calculateBatch(List.of(), true).totalPay().equals(money("0.00")));
        List<Employee> large = new ArrayList<>();
        for (int i = 0; i < 2000; i++) large.add(new HourlyEmployee("T" + i, "Employee " + i, "Sales", money("17.25"), money("100.25")));
        check("Parallel consistency for 2000 records", payroll.calculateBatch(large, false).equals(payroll.calculateBatch(large, true)));
        Path report = directory.resolve("report.csv");
        new PayrollReportExporter().export(report, parallel);
        List<String> lines = Files.readAllLines(report);
        check("Export header and row count", lines.size() == 5 && lines.getFirst().endsWith("gross_pay_eur"));
        check("Export total", lines.getLast().equals("TOTAL,,,,,,5985.35"));
        check("Export salaried hours blank", lines.get(1).contains(",3200.00,,3200.00"));
        new PayrollReportExporter().export(report, payroll.calculateBatch(List.of(new SalariedEmployee("E1", "=1+1", "@Sales", money("10"))), true));
        check("Export protects spreadsheet text", Files.readString(report).contains("'=1+1,'@Sales"));

        Files.writeString(data, "wrong header\n");
        rejects("Invalid CSV header", IOException.class, repository::load);
        Files.writeString(data, "id,name,department,type,rate,hours\nE1,A,B,Unknown,10,0\n");
        rejects("Invalid CSV employee type", IOException.class, repository::load);
        Files.writeString(data, "id,name,department,type,rate,hours\nE1,A,B,Salaried,10,0\ne1,C,D,Salaried,20,0\n");
        rejects("Duplicate CSV IDs", IOException.class, repository::load);
        Files.writeString(data, "id,name,department,type,rate,hours\nE1,\"A,B,Salaried,10,0\n");
        rejects("Malformed CSV quotes", IOException.class, repository::load);
        Files.writeString(data, "id,name,department,type,rate,hours\nE1,A,B,Salaried,10,1\n");
        rejects("Invalid salaried hours in CSV", IOException.class, repository::load);
        Path blocked = directory.resolve("blocked");
        EmployeeService failing = new EmployeeService(new EmployeeFileRepository(blocked.resolve("employees.csv")));
        Files.writeString(blocked, "not a directory");
        rejects("File write failure", IOException.class, () -> failing.add(salaried));
        check("Failed save leaves memory unchanged", failing.getAll().isEmpty());
        EmployeeService sample = new EmployeeService(new EmployeeFileRepository(Path.of("tests", "fixtures", "employees.csv")));
        check("Sample file contains six valid employees", sample.getAll().size() == 6);
        check("Sample payroll total", payroll.calculateBatch(sample.getAll(), true).totalPay().equals(money("15971.80")));
    }

    private static BigDecimal money(String value) { return new BigDecimal(value); }

    private static void check(String name, boolean condition) {
        if (!condition) throw new AssertionError(name);
        passed++;
        System.out.println("PASS: " + name);
    }

    private static void rejects(String name, Class<? extends Exception> expected, CheckedAction action) throws Exception {
        try {
            action.run();
        } catch (Exception ex) {
            if (!expected.isInstance(ex)) throw ex;
            check(name, true);
            return;
        }
        throw new AssertionError(name + " did not reject invalid input.");
    }

    @FunctionalInterface
    private interface CheckedAction { void run() throws Exception; }
}