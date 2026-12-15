---
title: "Employee Salary Management System"
subtitle: "Project Report: 25CSE0202 Programming in Java"
author: "Name: ____________   Roll No: ____________   Group: ____________"
date: "Submitted to: ____________"
---

# 1. Problem definition
Maintaining salary records by hand is slow and error-prone. This console application stores employee records, calculates monthly salary by employee type, produces payslips and reports, and keeps the data after the program closes.

**Scope:** a single user at a console, monthly salary only. Salary rules are educational examples and not statutory payroll.

# 2. Use cases
The user (a payroll clerk) can:

- add, view, search, update and delete employees, and undo recent changes;
- view a salary slip, total the payroll and generate payslip files for everyone;
- apply increments to a department or from a text file;
- sort, filter and summarise records;
- import, export and back up data.

# 3. Package structure

| Package | Classes | Responsibility |
|---|---|---|
| (default) | Main | Menu and user interaction |
| model | Employee, PermanentEmployee, ContractEmployee, InternEmployee, EmployeeType, SalaryDetails | Data and salary rules |
| payroll | SalaryCalculable | Salary calculation interface |
| service | EmployeeManager, ReportService | Business rules and reports |
| repository | EmployeeRepository, CsvEmployeeRepository, JdbcEmployeeRepository | Persistence |
| concurrency | PayrollProcessor, PayslipGenerator, BoundedBuffer, AutoBackupTask | Threads |
| util | InputHelper, CsvUtil, FileUtil | Input and files |
| exception | Four custom exceptions | Error handling |

```
SalaryCalculable (interface)      EmployeeRepository (interface)
        ^                              ^                ^
Employee (abstract)           CsvEmployeeRepository  JdbcEmployeeRepository
  ^        ^        ^
Permanent Contract Intern
```

# 4. Architecture and data flow

```
User -> Main -> EmployeeManager -> EmployeeRepository -> CSV file or database
          |
          +--> ReportService, PayrollProcessor, PayslipGenerator
```

When an employee is added, Main reads the input and EmployeeType creates the matching subclass, whose constructor validates the data. EmployeeManager rejects duplicate IDs, saves through the repository and only then updates its in-memory map. A failed save therefore leaves memory unchanged.

# 5. Data model

| Column | Type | Rule |
|---|---|---|
| id | INT, primary key | 1 to 999999 |
| type | VARCHAR(10) | PERMANENT, CONTRACT or INTERN |
| name | VARCHAR(40) | letters, spaces, . ' - |
| department | VARCHAR(30) | required, no commas |
| designation | VARCHAR(30) | required, no commas |
| basic_salary | DECIMAL(12,2) | 1 to 10,000,000 |

The CSV file has the same six fields. Gross, net, PF and tax are calculated when needed and are not stored.

# 6. Salary rules

| Type | HRA | DA | TA | PF | Tax when gross > 50,000 |
|------------|------|------|------|--------------|--------------|
| Permanent | 20% | 10% | 2000 | 12% of basic | 5% of gross |
| Contract | 10% | 5% | 1000 | none | 2% of gross |
| Intern | none | none | 500 | none | none |

Example: a permanent employee with basic 50,000 has gross 67,000, PF 6,000, tax 3,350 and net 57,650.

# 7. Syllabus concepts used

| Concept | Where |
|---|---|
| Classes, constructors, this, static | Employee and its subclasses |
| Inheritance, polymorphism, abstraction, interfaces | Employee, SalaryCalculable, EmployeeRepository |
| 2D arrays | ReportService.matrix |
| String handling, StringBuilder, wrappers | SalaryDetails.toSlip, Employee.clean, InputHelper |
| Checked and unchecked exceptions, multi-catch, throws, custom exceptions | exception package, Main.runMenu |
| List, Map, Set, Deque, PriorityQueue | EmployeeManager, ReportService |
| Iterator and ListIterator | ReportService.table, Main.showActivity |
| Comparable and Comparator | Employee, ReportService |
| Threads, join, interrupt, daemon, priority, states | PayrollProcessor, AutoBackupTask, Main |
| synchronized and race conditions | PayrollProcessor, EmployeeManager |
| wait, notifyAll, producer-consumer | BoundedBuffer, PayslipGenerator |
| JDBC, PreparedStatement, ResultSet, CRUD | JdbcEmployeeRepository |
| Lambdas, method references, Stream API | ReportService |
| Generics and bounded wildcard | BoundedBuffer, ReportService.totalNet |
| Byte streams, character streams, StreamTokenizer | FileUtil, CsvUtil |

# 8. Design decisions

- **LinkedHashMap** stores records: fast lookup by ID while keeping entry order.
- **Deque** as an undo stack holds the last 20 changes of the current session.
- **Immutable employees** mean an update creates a new object, so background threads never see a half-updated record.
- **Repository interface** lets CSV and JDBC be swapped without changing business logic.
- **Safe file writing:** data goes to a temporary file which then replaces the original.
- **All-or-nothing increments:** every entry is validated before any salary changes. This does not protect against a storage failure midway through saving.

# 9. Testing
Run `run.bat test` or `sh run.sh test`. There are 28 automated checks, all passing (see TEST_RESULTS.txt).

| Area | Cases |
|---|---|
| Salary | each type, both sides of the tax limit |
| Validation | zero ID, negative and NaN salary, comma in name |
| Records | duplicate ID, missing ID, reload, undo, increments |
| Files | increment file, damaged CSV lines |
| Threads | multithreaded total, payslip generation, auto-backup |
| Reports | top earner, search, department totals |

# 10. Limitations and future scope
There is no login, no payment history by month and no attendance. Money uses double, so BigDecimal would be needed for real payroll. The database mode opens one connection per operation and does not use transactions. Possible additions are monthly history, leave deductions and a graphical interface.

# 11. Conclusion
The project applies the course's object-oriented, collections, exception, concurrency, JDBC, stream and file-handling topics to one working payroll application.
