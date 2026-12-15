# Viva preparation

**Why is Employee abstract?** Every employee is of a specific type, and each type calculates salary differently.

**Where is polymorphism?** `employee.calculateSalary()` runs the method of the actual subclass at run time.

**Abstract class or interface?** Employee shares fields and code. SalaryCalculable and EmployeeRepository only state what a class must do.

**Why LinkedHashMap?** O(1) average lookup by ID and predictable entry order.

**Why override equals and hashCode together?** Equal objects must have equal hash codes for hash collections to work.

**Comparable vs Comparator?** Comparable is the natural order (ID). Comparators give other orders (name, net salary, department).

**Checked vs unchecked here?** Invalid, duplicate and missing records are checked because the menu can recover. DataAccessException is unchecked so storage errors can propagate to one place.

**start() vs run()?** start() creates a new thread that calls run(). Calling run() directly stays on the current thread.

**Why synchronized in addToTotal?** `total += amount` reads, adds and writes. Two threads could overwrite each other.

**Why join()?** The main thread must wait for all workers before reading the total.

**Why `while` around wait()?** The condition must be checked again after waking.

**Why notifyAll()?** Producers and consumers wait on the same monitor, so all must get a chance to check.

**What is a daemon thread?** One that does not keep the JVM running. It is used for auto-backup.

**Why PreparedStatement?** Values are bound as parameters, which prevents SQL injection and handles names such as D'Souza.

**executeQuery vs executeUpdate?** The first returns a ResultSet, the second the number of affected rows.

**What does try-with-resources do?** It closes streams and connections automatically, even after an exception.

**Byte vs character streams?** FileInputStream copies raw bytes for backup. FileReader and FileWriter handle CSV text.

**Are streams lazy?** Yes. filter, sorted and distinct run only when a terminal operation such as collect is called.

**What would you improve?** BigDecimal for money, database transactions and monthly salary history.
