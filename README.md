# CS 510/410 Grade Management Project

## Overview

This project implements a Java 21 command-line grade management system backed by a MySQL 8.0 database. It supports:

- Managing multiple classes (course/term/section)
- Category and assignment configuration with weights
- Student management and enrollment
- Assigning grades
- Computing and reporting grades:
  - Per-student grade breakdown (`student-grades`)
  - Class gradebook (`gradebook`)
  - Both total and attempted grades out of 100

## Folder Structure

- `src/GradebookShell.java` – main Java source file for the CLI
- `sql/schema.sql` – MySQL DDL to create tables
- `sql/dump.sql` – Example data (classes, students, assignments, grades)
- `diagrams/model.pdf` – ER diagram (placeholder; customize as needed)

## Requirements

- Java 21
- MySQL 8.0
- MySQL Connector/J (JDBC driver) on your classpath

## Database Setup

1. Create the database:

   ```sql
   CREATE DATABASE gradebook CHARACTER SET utf8mb4;
   ```

2. Load the schema:

   ```bash
   mysql -u root -p gradebook < sql/schema.sql
   ```

3. Load the example data (optional but recommended):

   ```bash
   mysql -u root -p gradebook < sql/dump.sql
   ```

4. Update the DB credentials in `src/GradebookShell.java` if needed:

   ```java
   private static final String DB_URL = "jdbc:mysql://localhost:3306/gradebook?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
   private static final String DB_USER = "root";
   private static final String DB_PASS = "password";
   ```

## Compilation and Running

### 1. Compile

Make sure `javac` from Java 21 is on your PATH and that the MySQL JDBC driver JAR is available.

Example (Linux/macOS):

```bash
cd src
javac -cp .:/path/to/mysql-connector-j.jar GradebookShell.java
```

Example (Windows PowerShell):

```powershell
cd src
javac -cp .;C:\path\to\mysql-connector-j.jar GradebookShell.java
```

### 2. Run

Linux/macOS:

```bash
cd src
java -cp .:/path/to/mysql-connector-j.jar GradebookShell
```

Windows:

```powershell
cd src
java -cp .;C:\path\to\mysql-connector-j.jar GradebookShell
```

## Example Commands

Once the program is running, you can try:

```text
list-classes
new-class CS510 Fa25 1 "Databases (Grad)"
select-class CS510 Fa25 1
show-class

add-category Homework 30
add-category Exam 50
add-category Project 20
show-categories

add-assignment HW1 Homework "Intro homework" 10
add-assignment Midterm Exam "Midterm exam" 100
show-assignments

add-student tg123 001234567 Ghosh Tanmai
add-student jsmith 001111111 Smith John
add-student tg123 
show-students
show-students tg123

grade HW1 tg123 10
grade HW1 jsmith 8
grade Midterm tg123 85

student-grades tg123
gradebook
```

## Grade Calculation

- Category weights are normalized to sum to 100 during reporting.
- For each category:
  - `total_possible` = sum of points of all assignments in that category
  - `total_earned` = sum of earned points (missing grades treated as 0)
  - `attempted_possible` = sum of points only for assignments where the student has a grade
  - `attempted_earned` = sum of grades only where they exist
- Each category contributes to:
  - **Total grade**: `(total_earned / total_possible) * normalized_weight`
  - **Attempted grade**: `(attempted_earned / attempted_possible) * normalized_weight`
- Overall grade is the sum of category contributions, scaled to 0–100.

## Notes


