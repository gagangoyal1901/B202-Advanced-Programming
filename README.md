# Employee Payroll Management System

A JavaFX desktop application for managing employee records and calculating gross payroll in euros for a single pay period. The application supports salaried and hourly employees and stores employee records locally in CSV format.

## Features

- Add, view, update, delete and search employee records.
- Calculate gross pay for salaried and hourly employees.
- Process batch payroll using parallel streams and a JavaFX background task.
- Display employee counts, payroll subtotals and total gross pay.
- Save employee records automatically and export payroll results to CSV.
- Validate employee details and handle file errors.
- Switch between dark and light dashboard themes.

## Technologies

- Eclipse Temurin OpenJDK jdk-21.0.13.1+2 (LTS)
- JavaFX 21.0.13.1
- CSV file storage
- Visual Studio Code

## Prerequisites

- Windows x64
- [Eclipse Temurin OpenJDK jdk-21.0.13.1+2 (LTS)](https://adoptium.net/temurin/releases/?arch=x64&os=windows&package=jdk&version=21)
- [JavaFX 21.0.13.1 SDK](https://gluonhq.com/products/javafx/#downloads) for Windows x64
- [Visual Studio Code](https://code.visualstudio.com/download)
- [Extension Pack for Java](https://marketplace.visualstudio.com/items?itemName=vscjava.vscode-java-pack) by Microsoft

## Installation and Setup

1. Download [Eclipse Temurin OpenJDK jdk-21.0.13.1+2](https://adoptium.net/temurin/releases/?arch=x64&os=windows&package=jdk&version=21) using the Windows x64 JDK MSI installer. Enable **Modify PATH variable** and **Set or override JAVA_HOME variable** during installation. On the Custom Setup screen, select **Will be installed on local hard drive** for both features.
2. After installation, close all existing PowerShell, Command Prompt and VS Code windows so that the updated environment variables are loaded.
3. If `javafx-sdk/` is already included in the supplied project folder, skip the SDK download. Otherwise, download the [JavaFX 21.0.13.1 Windows x64 SDK ZIP archive](https://gluonhq.com/products/javafx/#downloads) (SDK, not JMODs) and extract it into the project directory. Rename the extracted SDK folder to `javafx-sdk`. Ensure `javafx-sdk/lib/javafx.controls.jar` exists.
4. Install [Visual Studio Code](https://code.visualstudio.com/download). In VS Code, press `Ctrl+Shift+X`, search for **Extension Pack for Java** published by Microsoft, and click **Install**.
5. Open the project root directory in VS Code using **File > Open Folder**.
6. In VS Code, select **Terminal > New Terminal** and ensure the terminal shell is PowerShell. If necessary, select PowerShell using the dropdown beside the plus button in the terminal panel. Execute:

   ```powershell
   java -version
   javac -version
   $env:JAVA_HOME
   ```

   Both Java commands must report version 21.0.13.1, and the runtime build must be Temurin 21.0.13.1+2-LTS. `JAVA_HOME` must point to the installed JDK directory. The default installation directory is `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot`. Retain the actual path displayed for the runtime configuration below.

## Java Runtime Configuration

1. With the project folder open in VS Code, press `Ctrl+Shift+P` to open the Command Palette.
2. Type **Preferences: Open User Settings (JSON)**, select the matching command and press Enter. Do not open Default Settings (JSON) or Workspace Settings (JSON).
3. The user-level `settings.json` file opens in the VS Code editor. If it contains only an empty JSON object (`{}`), replace its contents with the following configuration:

   ```json
   {
       "java.configuration.runtimes": [
           {
               "name": "JavaSE-21",
               "path": "C:/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot",
               "default": true
           }
       ]
   }
   ```

   Replace the example path with the actual JDK installation directory from `JAVA_HOME` if it differs. Use forward slashes in the JSON path.

4. If `settings.json` already contains other properties but does not contain `java.configuration.runtimes`, preserve all existing properties. Add a comma after the last existing property if one is not already present, then insert the following property before the final outer closing curly bracket. Do not add a comma after the new final property.

   ```json
   "java.configuration.runtimes": [
       {
           "name": "JavaSE-21",
           "path": "C:/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot",
           "default": true
       }
   ]
   ```

5. If `java.configuration.runtimes` already exists, do not add a duplicate property. Update the existing JavaSE-21 entry with the actual JDK path and set its `default` value to `true`. If no JavaSE-21 entry exists, add the JavaSE-21 object shown above inside the existing array, separating objects with commas. Preserve other runtime entries and remove their `default` designation or set it to `false` so that only JavaSE-21 is the default.
6. Press `Ctrl+S` to save the User Settings JSON file.
7. In VS Code, press `Ctrl+Shift+P`, select **Java: Clean Java Language Server Workspace** and confirm **Restart and delete** if prompted.
8. After VS Code restarts, press `Ctrl+Shift+P` and select **Java: Configure Java Runtime**. Confirm that the Project JDK is JavaSE-21 and points to the installed Eclipse Temurin JDK directory.

When launching the application, verify that the execution command in the VS Code terminal references the installed JDK 21 `bin/java.exe`, rather than the newer runtime bundled with the Java extension. If an `UnsupportedClassVersionError` occurs, stop debugging, verify the User Settings JSON configuration and clean the Java Language Server workspace again before launching.

## Running the Application

1. Open the **Run and Debug** panel in VS Code (`Ctrl+Shift+D`).
2. Select **Employee Payroll Management System** from the launch configuration dropdown.
3. Press `F5` to start the application.

The supplied VS Code configuration specifies the main class, project working directory and JavaFX module path.

The application loads employee records from `data/employees.csv`, which initially contains six fictional employees. The default appearance is dark mode; use the theme button or Appearance navigation item to switch themes. Enter employee details to add a record or select an existing employee to update, delete or calculate individual gross pay. Select **Run payroll** to calculate payroll for all employees and **Export CSV** to save the results.

## Project Structure

```text
Employee Payroll Management System/
├── .vscode/
│   ├── launch.json
│   └── settings.json
├── data/
│   └── employees.csv
├── src/
│   └── payroll/
│       ├── Employee.java
│       ├── EmployeeFileRepository.java
│       ├── EmployeeService.java
│       ├── HourlyEmployee.java
│       ├── Payable.java
│       ├── PayrollApplication.java
│       ├── PayrollController.java
│       ├── PayrollReportExporter.java
│       ├── PayrollService.java
│       ├── SalariedEmployee.java
│       └── payroll.css
├── tests/
│   ├── fixtures/
│   │   └── employees.csv
│   └── payroll/
│       └── PayrollTests.java
├── .gitignore
└── README.md
```

The JavaFX SDK is installed locally in `javafx-sdk/`. Compiled classes are generated in `build/vscode/`. Both directories are excluded from version control.

The `Employee` abstract class and `Payable` interface define common payroll behaviour. The `SalariedEmployee` and `HourlyEmployee` subclasses implement their respective gross-pay calculations. Service classes handle employee management and payroll processing, while repository and exporter classes manage CSV operations. The JavaFX controller handles user interaction. The stylesheet defines the dashboard and both appearance modes.

## Testing

1. Open `tests/payroll/PayrollTests.java` in VS Code.
2. Select **Run** above the `main` method to execute the automated checks.
3. Review the results in the terminal.

Alternatively, compile and execute the tests directly from PowerShell:

1. With the project folder open in VS Code, select **Terminal > New Terminal** and confirm that PowerShell is selected. Execute `Get-Location` to verify that the current directory is the project root containing `src`, `tests` and `README.md`.
2. Create the directory for compiled test classes:

   ```powershell
   New-Item -ItemType Directory -Force -Path "build/tests"
   ```

3. Copy and execute the following complete command block in the same PowerShell terminal:

   ```powershell
   javac --release 21 -encoding UTF-8 -d build/tests src/payroll/Payable.java src/payroll/Employee.java src/payroll/SalariedEmployee.java src/payroll/HourlyEmployee.java src/payroll/EmployeeFileRepository.java src/payroll/EmployeeService.java src/payroll/PayrollService.java src/payroll/PayrollReportExporter.java tests/payroll/PayrollTests.java
   if ($LASTEXITCODE -eq 0) {
       java -cp build/tests payroll.PayrollTests
   }
   ```

   The tests run only if compilation succeeds.

Expected output after all checks pass:

```text
All 50 checks passed.
```

The tests cover payroll calculations, rounding, input validation, employee management, CSV persistence, report export, file errors and consistency between sequential and parallel payroll calculations. Tests use a separate fixture and temporary files without modifying the live employee records.

## Project Links

- GitHub repository: [Insert GitHub repository URL here]
- Demonstration video: [Insert demonstration video URL here]
