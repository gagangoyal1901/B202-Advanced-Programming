package payroll;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

public abstract class Employee implements Payable {
    private final String id;
    private final String name;
    private final String department;

    protected Employee(String id, String name, String department) {
        this.id = validateText(id, "Employee ID", 20).toUpperCase(Locale.ROOT);
        if (!this.id.matches("[A-Z0-9][A-Z0-9_-]*")) {
            throw new IllegalArgumentException("Employee ID must contain letters, numbers, hyphens or underscores.");
        }
        this.name = validateText(name, "Name", 100);
        this.department = validateText(department, "Department", 100);
    }

    private static String validateText(String value, String field, int maxLength) {
        if (value == null || value.isBlank() || value.strip().length() > maxLength
                || value.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(field + " must contain 1 to " + maxLength + " valid characters.");
        }
        return value.strip();
    }

    protected static BigDecimal validateNumber(BigDecimal value, String field, BigDecimal maximum) {
        if (value == null || value.signum() < 0 || value.compareTo(maximum) > 0) {
            throw new IllegalArgumentException(field + " must be between 0 and " + maximum.toPlainString() + ".");
        }
        try {
            return value.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(field + " must have at most two decimal places.", ex);
        }
    }

    public final String getId() { return id; }
    public final String getName() { return name; }
    public final String getDepartment() { return department; }
    public abstract String getType();
    public abstract BigDecimal getRate();
    public abstract BigDecimal getHours();

    @Override
    public String toString() {
        return id + " - " + name + " (" + getType() + ")";
    }
}