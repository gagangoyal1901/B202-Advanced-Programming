package payroll;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class HourlyEmployee extends Employee {
    private final BigDecimal hourlyRate;
    private final BigDecimal hours;

    public HourlyEmployee(String id, String name, String department, BigDecimal hourlyRate, BigDecimal hours) {
        super(id, name, department);
        this.hourlyRate = validateNumber(hourlyRate, "Hourly rate", new BigDecimal("1000000"));
        this.hours = validateNumber(hours, "Hours worked", new BigDecimal("10000"));
    }

    @Override
    public BigDecimal calculateGrossPay() {
        return hourlyRate.multiply(hours).setScale(2, RoundingMode.HALF_UP);
    }
    @Override
    public String getType() { return "Hourly"; }
    @Override
    public BigDecimal getRate() { return hourlyRate; }
    @Override
    public BigDecimal getHours() { return hours; }
}