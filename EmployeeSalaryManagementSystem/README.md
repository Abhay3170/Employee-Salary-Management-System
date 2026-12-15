# Employee Salary Management System

A menu-driven Core Java console application for employee records and monthly payroll.

## Requirements
JDK 8 or later (a JDK, not only a JRE).

## Run
Open a terminal in this folder.

| Task | Windows | Linux / macOS |
|---|---|---|
| Start the program | `run.bat` | `sh run.sh` |
| Run the test cases | `run.bat test` | `sh run.sh test` |

In PowerShell type `.\run.bat`. In VS Code or an IDE, mark `src` as the source folder and keep this folder as the working directory.

**First run:** copy `data/sample_employees.csv` to `data/employees.csv` to load 8 sample employees.

## Desktop window
Run `run.bat gui` (Windows) or `sh run.sh gui`. It offers add, edit, delete, undo, live search, sortable columns, salary slips, raises with preview, reports and payslip files. Use either the window or the console at one time, not both.

## Storage
CSV (`data/employees.csv`) is the default and needs no setup.

To use MySQL:
1. Run `sql/schema.sql` in MySQL.
2. Download MySQL Connector/J and put the jar in `lib/`.
3. In `config/db.properties` set `storage=jdbc`, `jdbc.url=jdbc:mysql://localhost:3306/payroll`, `jdbc.user` and `jdbc.password`.

Remove your database password before submitting or sharing the project.

## Salary rules (educational examples, not statutory payroll)
| Type | HRA | DA | TA | PF | Tax when gross > 50,000 |
|---|---|---|---|---|---|
| Permanent | 20% | 10% | 2000 | 12% of basic | 5% of gross |
| Contract | 10% | 5% | 1000 | none | 2% of gross |
| Intern | none | none | 500 | none | none |

Gross = basic + HRA + DA + TA. Net = gross - PF - tax.

## Payroll extras
- Options 11 (department) and 12 (one employee) show old and new salaries and ask before saving.
- A bulk increment or undo that fails part-way is reverted.
- Payslips show the pay month.

## Files the program creates
`payslips/` (option 10), and `data/autosave.csv` (a background copy saved about every 30 seconds after a change).
