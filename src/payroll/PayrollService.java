package payroll;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

public final class PayrollService {
    public record PayrollEntry(Employee employee, BigDecimal grossPay) {}

    public record PayrollSummary(List<PayrollEntry> entries, int salariedCount, int hourlyCount,
                                 BigDecimal salariedPay, BigDecimal hourlyPay, BigDecimal totalPay) {
        public PayrollSummary { entries = List.copyOf(entries); }
    }

    public BigDecimal calculateIndividual(Payable employee) {
        return employee.calculateGrossPay();
    }

    public PayrollSummary calculateBatch(List<Employee> employees, boolean parallel) {
        List<Employee> snapshot = List.copyOf(employees);
        Stream<Employee> stream = parallel ? snapshot.parallelStream() : snapshot.stream();
        List<PayrollEntry> entries = stream.map(employee -> new PayrollEntry(employee, calculateIndividual(employee))).toList();
        int salaried = 0;
        int hourly = 0;
        BigDecimal salariedPay = new BigDecimal("0.00");
        BigDecimal hourlyPay = new BigDecimal("0.00");
        for (PayrollEntry entry : entries) {
            if (entry.employee() instanceof SalariedEmployee) {
                salaried++;
                salariedPay = salariedPay.add(entry.grossPay());
            } else if (entry.employee() instanceof HourlyEmployee) {
                hourly++;
                hourlyPay = hourlyPay.add(entry.grossPay());
            } else throw new IllegalArgumentException("Unsupported employee type.");
        }
        return new PayrollSummary(entries, salaried, hourly, salariedPay, hourlyPay, salariedPay.add(hourlyPay));
    }
}