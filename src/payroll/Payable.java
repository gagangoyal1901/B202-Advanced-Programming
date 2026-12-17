package payroll;

import java.math.BigDecimal;

public interface Payable {
    BigDecimal calculateGrossPay();
}