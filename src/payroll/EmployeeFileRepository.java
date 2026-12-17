package payroll;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class EmployeeFileRepository {
    private static final String HEADER = "id,name,department,type,rate,hours";
    private final Path path;

    public EmployeeFileRepository(Path path) {
        this.path = path.toAbsolutePath();
    }

    public List<Employee> load() throws IOException {
        if (Files.notExists(path)) return List.of();
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !HEADER.equals(lines.getFirst())) {
            throw new IOException("Invalid employee file header.");
        }
        List<Employee> employees = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (int i = 1; i < lines.size(); i++) {
            try {
                List<String> fields = parseCsv(lines.get(i));
                if (fields.size() != 6) throw new IllegalArgumentException("Expected six fields.");
                BigDecimal rate = new BigDecimal(fields.get(4));
                BigDecimal hours = new BigDecimal(fields.get(5));
                Employee employee = switch (fields.get(3)) {
                    case "Salaried" -> {
                        if (hours.signum() != 0) throw new IllegalArgumentException("Salaried hours must be zero.");
                        yield new SalariedEmployee(fields.get(0), fields.get(1), fields.get(2), rate);
                    }
                    case "Hourly" -> new HourlyEmployee(fields.get(0), fields.get(1), fields.get(2), rate, hours);
                    default -> throw new IllegalArgumentException("Unknown employee type.");
                };
                if (!ids.add(employee.getId())) throw new IllegalArgumentException("Duplicate employee ID.");
                employees.add(employee);
            } catch (IllegalArgumentException ex) {
                throw new IOException("Invalid employee record on line " + (i + 1) + ": " + ex.getMessage(), ex);
            }
        }
        return employees;
    }

    public void save(List<Employee> employees) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (Employee employee : employees) {
            lines.add(csv(employee.getId(), employee.getName(), employee.getDepartment(), employee.getType(),
                    employee.getRate().toPlainString(), employee.getHours().toPlainString()));
        }
        writeFile(path, lines);
    }

    static String csv(String... fields) {
        return String.join(",", Arrays.stream(fields).map(field ->
                field.contains(",") || field.contains("\"") ? "\"" + field.replace("\"", "\"\"") + "\"" : field).toList());
    }

    static List<String> parseCsv(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder value = new StringBuilder();
        boolean quoted = false;
        boolean closed = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (quoted) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        value.append('"');
                        i++;
                    } else {
                        quoted = false;
                        closed = true;
                    }
                } else value.append(ch);
            } else if (ch == ',') {
                fields.add(value.toString());
                value.setLength(0);
                closed = false;
            } else if (ch == '"' && value.isEmpty() && !closed) {
                quoted = true;
            } else {
                if (closed || ch == '"') throw new IllegalArgumentException("Malformed CSV field.");
                value.append(ch);
            }
        }
        if (quoted) throw new IllegalArgumentException("Unclosed CSV field.");
        fields.add(value.toString());
        return fields;
    }

    static void writeFile(Path target, List<String> lines) throws IOException {
        Path absolute = target.toAbsolutePath();
        Files.createDirectories(absolute.getParent());
        Path temporary = Files.createTempFile(absolute.getParent(), "payroll-", ".tmp");
        try {
            Files.write(temporary, lines, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, absolute, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporary, absolute, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}