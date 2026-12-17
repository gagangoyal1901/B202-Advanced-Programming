package payroll;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class PayrollReportExporter {
    public void export(Path path, PayrollService.PayrollSummary summary) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("id,name,department,type,rate_eur,hours,gross_pay_eur");
        for (PayrollService.PayrollEntry entry : summary.entries()) {
            Employee employee = entry.employee();
            lines.add(EmployeeFileRepository.csv(employee.getId(), spreadsheetText(employee.getName()),
                    spreadsheetText(employee.getDepartment()), employee.getType(), employee.getRate().toPlainString(),
                    employee instanceof HourlyEmployee ? employee.getHours().toPlainString() : "",
                    entry.grossPay().toPlainString()));
        }
        lines.add(EmployeeFileRepository.csv("TOTAL", "", "", "", "", "", summary.totalPay().toPlainString()));
        EmployeeFileRepository.writeFile(path, lines);
    }

    private String spreadsheetText(String value) {
        return "=+-@".indexOf(value.charAt(0)) >= 0 ? "'" + value : value;
    }
}