package payroll;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import java.io.IOException;
import java.nio.file.Path;

public final class PayrollApplication extends Application {
    @Override
    public void start(Stage stage) {
        try {
            EmployeeService employees = new EmployeeService(new EmployeeFileRepository(Path.of("data", "employees.csv")));
            PayrollController controller = new PayrollController(employees, new PayrollService(), new PayrollReportExporter());
            Scene scene = new Scene(controller.createView(), 1220, 690);
            stage.setTitle("Employee Payroll Management System");
            stage.setMinWidth(1080);
            stage.setMinHeight(580);
            stage.setScene(scene);
            stage.show();
        } catch (IOException ex) {
            PayrollController.dialog(Alert.AlertType.ERROR, "Employee data could not be loaded", ex.getMessage(),
                    null, true, javafx.scene.control.ButtonType.OK).showAndWait();
        }
    }

    public static void main(String[] args) { launch(args); }
}