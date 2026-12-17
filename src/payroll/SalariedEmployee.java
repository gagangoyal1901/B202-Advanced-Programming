package payroll;

import java.math.BigDecimal;

public final class SalariedEmployee extends Employee {
    private final BigDecimal salary;

    public SalariedEmployee(String id, String name, String department, BigDecimal salary) {
        super(id, name, department);
        this.salary = validateNumber(salary, "Period salary", new BigDecimal("1000000000"));
    }

    @Override
    public BigDecimal calculateGrossPay() { return salary; }
    @Override
    public String getType() { return "Salaried"; }
    @Override
    public BigDecimal getRate() { return salary; }
    @Override
    public BigDecimal getHours() { return BigDecimal.ZERO; }
}