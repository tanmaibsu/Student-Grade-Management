import java.io.*;
import java.sql.*;
import java.util.*;

/**
 * GradebookShell
 *
 * Command-line grade management system.
 * Target runtime: Java 21
 * Database: MySQL 8.0 with JDBC driver (Connector/J).
 */
public class GradebookShell {

    // ----------------------------- DB CONFIG ---------------------------------

    /** JDBC URL for the gradebook database. */
    private static final String DB_URL =
        "jdbc:mysql://localhost:3306/gradebook?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";


    /** Database username. */
    private static final String DB_USER = "root";

    /** Database password. */
    private static final String DB_PASS = "qwerty";

    /** Shared Connection to the MySQL database. */
    private Connection conn;

    /** class_id of the currently selected class section, or null if none. */
    private Integer activeClassId = null;

    // ----------------------------- MAIN --------------------------------------

    /**
     * Program entry point: creates an instance and starts the shell.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        GradebookShell shell = new GradebookShell();
        shell.run();
    }

    /**
     * Open a database connection and start the interactive command loop.
     */
    public void run() {
        try {
            // Ensure MySQL JDBC driver is registered
            Class.forName("com.mysql.cj.jdbc.Driver");

            conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
            System.out.println("Connected to database.");
            BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
            String line;

            while (true) {
                System.out.print("> ");
                line = reader.readLine();
                if (line == null) break;
                line = line.trim();
                if (line.isEmpty()) continue;
                if (line.equalsIgnoreCase("quit") || line.equalsIgnoreCase("exit")) {
                    break;
                }

                handleCommand(line);
            }

        } catch (SQLException | IOException | ClassNotFoundException e) {
            e.printStackTrace();
        } finally {
            try { if (conn != null) conn.close(); } catch (SQLException e) { /* ignore */ }
        }
    }

    // ----------------------------- COMMAND PARSER ----------------------------

    /**
     * Parse a line of input and dispatch it to the correct command handler.
     *
     * @param line the raw input line
     */
    private void handleCommand(String line) {
        List<String> tokens = tokenize(line);
        if (tokens.isEmpty()) return;

        String cmd = tokens.get(0);
        List<String> args = tokens.subList(1, tokens.size());

        try {
            switch (cmd) {
                case "new-class":
                    cmdNewClass(args);
                    break;
                case "list-classes":
                    cmdListClasses();
                    break;
                case "select-class":
                    cmdSelectClass(args);
                    break;
                case "show-class":
                    cmdShowClass();
                    break;
                case "show-categories":
                    cmdShowCategories();
                    break;
                case "add-category":
                    cmdAddCategory(args);
                    break;
                case "show-assignments":
                case "show-assignment":
                    cmdShowAssignments();
                    break;
                case "add-assignment":
                    cmdAddAssignment(args);
                    break;
                case "add-student":
                    cmdAddStudent(args);
                    break;
                case "show-students":
                    cmdShowStudents(args);
                    break;
                case "grade":
                    cmdGrade(args);
                    break;
                case "student-grades":
                    cmdStudentGrades(args);
                    break;
                case "gradebook":
                    cmdGradebook();
                    break;
                default:
                    System.out.println("Unknown command: " + cmd);
            }
        } catch (SQLException e) {
            System.out.println("SQL Error: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            System.out.println("Usage error: " + e.getMessage());
        }
    }

    /**
     * Split an input line into tokens, preserving text inside double quotes
     * as a single token.
     *
     * @param line the raw input line
     * @return list of tokens
     */
    private List<String> tokenize(String line) {
        List<String> result = new ArrayList<>();
        boolean inQuotes = false;
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (c == '\"') {
                inQuotes = !inQuotes;
                continue;
            }

            if (Character.isWhitespace(c) && !inQuotes) {
                if (sb.length() > 0) {
                    result.add(sb.toString());
                    sb.setLength(0);
                }
            } else {
                sb.append(c);
            }
        }

        if (sb.length() > 0) {
            result.add(sb.toString());
        }
        return result;
    }

    // ----------------------------- CLASS MANAGEMENT --------------------------

    /**
     * Create a new class section.
     * Usage: new-class CS410 Sp20 1 "Databases"
     *
     * @param args COURSE TERM SECTION "Description"
     * @throws SQLException on DB error
     */
    private void cmdNewClass(List<String> args) throws SQLException {
        if (args.size() < 4) {
            throw new IllegalArgumentException("new-class COURSE TERM SECTION \"Description\"");
        }
        String course = args.get(0);
        String term = args.get(1);
        int section = Integer.parseInt(args.get(2));
        String description = args.get(3);

        String sql = "INSERT INTO ClassSection (course_number, term, section_number, description) " +
                     "VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, course);
            ps.setString(2, term);
            ps.setInt(3, section);
            ps.setString(4, description);
            ps.executeUpdate();
            System.out.println("Class created.");
        }
    }

    /**
     * List all classes with the number of enrolled students in each.
     *
     * @throws SQLException on DB error
     */
    private void cmdListClasses() throws SQLException {
        String sql =
          "SELECT c.class_id, c.course_number, c.term, c.section_number, c.description, " +
          "       COUNT(e.student_pk) AS num_students " +
          "FROM ClassSection c " +
          "LEFT JOIN Enrollment e ON c.class_id = e.class_id " +
          "GROUP BY c.class_id " +
          "ORDER BY c.course_number, c.term, c.section_number";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            System.out.printf("%-5s %-10s %-8s %-8s %-30s %-10s%n",
                              "ID", "Course", "Term", "Section", "Description", "#Students");
            while (rs.next()) {
                System.out.printf("%-5d %-10s %-8s %-8d %-30s %-10d%n",
                        rs.getInt("class_id"),
                        rs.getString("course_number"),
                        rs.getString("term"),
                        rs.getInt("section_number"),
                        rs.getString("description"),
                        rs.getInt("num_students"));
            }
        }
    }

    /**
     * Select the active class based on course, term, and optional section.
     * Supported forms:
     *  - select-class CS410
     *  - select-class CS410 Sp20
     *  - select-class CS410 Sp20 1
     *
     * @param args arguments for selection
     * @throws SQLException on DB error
     */
    private void cmdSelectClass(List<String> args) throws SQLException {
        if (args.size() < 1 || args.size() > 3) {
            throw new IllegalArgumentException("select-class COURSE [TERM] [SECTION]");
        }

        String course = args.get(0);
        String term = null;
        Integer section = null;

        if (args.size() >= 2) {
            term = args.get(1);
        }
        if (args.size() == 3) {
            section = Integer.parseInt(args.get(2));
        }

        StringBuilder sql = new StringBuilder(
                "SELECT class_id, course_number, term, section_number, description " +
                "FROM ClassSection WHERE course_number = ?"
        );

        if (term != null) {
            sql.append(" AND term = ?");
        }
        if (section != null) {
            sql.append(" AND section_number = ?");
        }

        // If term is not specified, select the class with the most recent term
        if (term == null) {
            sql.append(" AND term = (SELECT MAX(term) FROM ClassSection WHERE course_number = ?)");
        }

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            ps.setString(idx++, course);
            if (term != null) {
                ps.setString(idx++, term);
            }
            if (section != null) {
                ps.setInt(idx++, section);
            }
            if (term == null) {
                ps.setString(idx++, course);
            }

            try (ResultSet rs = ps.executeQuery()) {
                int count = 0;
                int chosenId = -1;
                String desc = null;
                while (rs.next()) {
                    chosenId = rs.getInt("class_id");
                    desc = rs.getString("course_number") + " " +
                           rs.getString("term") + " sec " +
                           rs.getInt("section_number") + " - " +
                           rs.getString("description");
                    count++;
                }

                if (count == 1) {
                    activeClassId = chosenId;
                    System.out.println("Selected class: " + desc + " (id=" + chosenId + ")");
                } else if (count == 0) {
                    System.out.println("No matching class found.");
                } else {
                    System.out.println("Multiple matching classes; please specify term/section.");
                }
            }
        }
    }

    /**
     * Show information for the currently active class.
     *
     * @throws SQLException on DB error
     */
    private void cmdShowClass() throws SQLException {
        if (activeClassId == null) {
            System.out.println("No active class selected.");
            return;
        }
        String sql = "SELECT class_id, course_number, term, section_number, description " +
                     "FROM ClassSection WHERE class_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activeClassId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    System.out.printf("Active class: %s %s sec %d - %s (id=%d)%n",
                            rs.getString("course_number"),
                            rs.getString("term"),
                            rs.getInt("section_number"),
                            rs.getString("description"),
                            rs.getInt("class_id"));
                } else {
                    System.out.println("Active class not found.");
                }
            }
        }
    }

    // ----------------------------- CATEGORY & ASSIGNMENTS --------------------

    /**
     * Show all categories and their weights for the active class.
     *
     * @throws SQLException on DB error
     */
    private void cmdShowCategories() throws SQLException {
        requireActiveClass();
        String sql = "SELECT category_id, name, weight FROM Category WHERE class_id = ? ORDER BY name";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activeClassId);
            try (ResultSet rs = ps.executeQuery()) {
                System.out.printf("%-5s %-20s %-10s%n", "ID", "Name", "Weight");
                while (rs.next()) {
                    System.out.printf("%-5d %-20s %-10.2f%n",
                            rs.getInt("category_id"),
                            rs.getString("name"),
                            rs.getDouble("weight"));
                }
            }
        }
    }

    /**
     * Add a new category to the active class.
     * Usage: add-category Name weight
     *
     * @param args the category name and weight
     * @throws SQLException on DB error
     */
    private void cmdAddCategory(List<String> args) throws SQLException {
        requireActiveClass();
        if (args.size() != 2) {
            throw new IllegalArgumentException("add-category Name weight");
        }
        String name = args.get(0);
        double weight = Double.parseDouble(args.get(1));

        String sql = "INSERT INTO Category (class_id, name, weight) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activeClassId);
            ps.setString(2, name);
            ps.setDouble(3, weight);
            ps.executeUpdate();
            System.out.println("Category added.");
        }
    }

    /**
     * Show assignments for the active class, grouped by category.
     *
     * @throws SQLException on DB error
     */
    private void cmdShowAssignments() throws SQLException {
        requireActiveClass();
        String sql =
          "SELECT a.assignment_id, a.name AS assignment_name, a.points, c.name AS category_name " +
          "FROM Assignment a " +
          "JOIN Category c ON a.category_id = c.category_id " +
          "WHERE a.class_id = ? " +
          "ORDER BY c.name, a.name";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activeClassId);
            try (ResultSet rs = ps.executeQuery()) {
                String lastCat = null;
                while (rs.next()) {
                    String cat = rs.getString("category_name");
                    if (!cat.equals(lastCat)) {
                        System.out.println("Category: " + cat);
                        lastCat = cat;
                    }
                    System.out.printf("  [%d] %s (%.2f points)%n",
                            rs.getInt("assignment_id"),
                            rs.getString("assignment_name"),
                            rs.getDouble("points"));
                }
            }
        }
    }

    /**
     * Add a new assignment to the active class.
     * Usage: add-assignment name Category "Description" points
     *
     * @param args assignment name, category name, description, and points
     * @throws SQLException on DB error
     */
    private void cmdAddAssignment(List<String> args) throws SQLException {
        requireActiveClass();
        if (args.size() < 4) {
            throw new IllegalArgumentException(
                    "add-assignment name Category \"Description\" points");
        }
        String name = args.get(0);
        String categoryName = args.get(1);
        String description = args.get(2);
        double points = Double.parseDouble(args.get(3));

        Integer categoryId = findCategoryIdByName(categoryName);
        if (categoryId == null) {
            System.out.println("Category not found: " + categoryName);
            return;
        }

        String sql = "INSERT INTO Assignment (class_id, category_id, name, description, points) " +
                     "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activeClassId);
            ps.setInt(2, categoryId);
            ps.setString(3, name);
            ps.setString(4, description);
            ps.setDouble(5, points);
            ps.executeUpdate();
            System.out.println("Assignment added.");
        }
    }

    /**
     * Look up a category_id by name for the active class.
     *
     * @param name the category name
     * @return category_id or null if not found
     * @throws SQLException on DB error
     */
    private Integer findCategoryIdByName(String name) throws SQLException {
        String sql = "SELECT category_id FROM Category WHERE class_id = ? AND name = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activeClassId);
            ps.setString(2, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("category_id");
                }
            }
        }
        return null;
    }

    // ----------------------------- STUDENT MANAGEMENT ------------------------

    /**
     * Add or enroll a student in the active class.
     * Forms:
     *  - add-student username studentid Last First
     *  - add-student username
     *
     *  add-student username       → enroll existing student; if not found, report error.
     *
     * @param args the student parameters
     * @throws SQLException on DB error
     */
    private void cmdAddStudent(List<String> args) throws SQLException {
        requireActiveClass();

        if (args.size() == 1) {
            // --------- add-student username ---------
            String username = args.get(0);
            Integer studentPk = findStudentByUsername(username);
            if (studentPk == null) {
                System.out.println("Student not found: " + username);
                return; // "report an error" – do nothing else
            }
            enrollStudent(studentPk);
            System.out.println("Student enrolled in class.");

        } else if (args.size() == 4) {
            // --------- add-student username studentid Last First ---------
            String username = args.get(0);
            String studentId = args.get(1);
            String last = args.get(2);
            String first = args.get(3);

            Integer existingPk = findStudentByUsername(username);
            if (existingPk == null) {
                // create brand-new student row, then enroll
                String sql = "INSERT INTO Student (username, student_id, first_name, last_name) " +
                             "VALUES (?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, username);
                    ps.setString(2, studentId);
                    ps.setString(3, first);
                    ps.setString(4, last);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            int newPk = keys.getInt(1);
                            enrollStudent(newPk);
                            System.out.println("Student created and enrolled.");
                        }
                    }
                }
            } else {
                // student with this username already exists → optionally update their name
                String sql = "SELECT first_name, last_name FROM Student WHERE student_pk = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, existingPk);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            String oldFirst = rs.getString("first_name");
                            String oldLast = rs.getString("last_name");
                            if (!oldFirst.equals(first) || !oldLast.equals(last)) {
                                System.out.println("Warning: updating student name from " +
                                        oldFirst + " " + oldLast + " to " + first + " " + last);
                                String up = "UPDATE Student SET first_name = ?, last_name = ? " +
                                            "WHERE student_pk = ?";
                                try (PreparedStatement ups = conn.prepareStatement(up)) {
                                    ups.setString(1, first);
                                    ups.setString(2, last);
                                    ups.setInt(3, existingPk);
                                    ups.executeUpdate();
                                }
                            }
                        }
                    }
                }
                enrollStudent(existingPk);
                System.out.println("Existing student enrolled.");
            }
        } else {
            throw new IllegalArgumentException(
                    "add-student username studentid Last First   OR   add-student username");
        }
    }

    /**
     * Look up a student_pk by username.
     *
     * @param username the student's username
     * @return student_pk or null if not found
     * @throws SQLException on DB error
     */
    private Integer findStudentByUsername(String username) throws SQLException {
        String sql = "SELECT student_pk FROM Student WHERE username = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("student_pk");
            }
        }
        return null;
    }

    /**
     * Enroll a student in the active class (no-op if already enrolled).
     *
     * @param studentPk the student_pk to enroll
     * @throws SQLException on DB error
     */
    private void enrollStudent(int studentPk) throws SQLException {
        String sql = "INSERT IGNORE INTO Enrollment (class_id, student_pk) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activeClassId);
            ps.setInt(2, studentPk);
            ps.executeUpdate();
        }
    }

    /**
     * Show students enrolled in the active class, optionally filtered by a substring.
     * Usage:
     *  - show-students
     *  - show-students substring
     *
     * Shows students whose username, first name, or last name contains the substring
     * (case-insensitive).
     *
     * @param args optional search string
     * @throws SQLException on DB error
     */
    private void cmdShowStudents(List<String> args) throws SQLException {
        requireActiveClass();

        String baseSql =
          "SELECT s.username, s.student_id, s.first_name, s.last_name " +
          "FROM Enrollment e " +
          "JOIN Student s ON e.student_pk = s.student_pk " +
          "WHERE e.class_id = ?";

        boolean hasFilter = !args.isEmpty();
        if (hasFilter) {
            baseSql +=
              " AND (LOWER(s.username) LIKE ? " +
              "OR LOWER(s.first_name) LIKE ? " +
              "OR LOWER(s.last_name) LIKE ?)";
        }
        baseSql += " ORDER BY s.username";

        try (PreparedStatement ps = conn.prepareStatement(baseSql)) {
            ps.setInt(1, activeClassId);
            if (hasFilter) {
                String pattern = "%" + args.get(0).toLowerCase() + "%";
                ps.setString(2, pattern);
                ps.setString(3, pattern);
                ps.setString(4, pattern);
            }
            try (ResultSet rs = ps.executeQuery()) {
                System.out.printf("%-15s %-12s %-20s%n", "Username", "StudentID", "Name");
                while (rs.next()) {
                    System.out.printf("%-15s %-12s %-20s%n",
                            rs.getString("username"),
                            rs.getString("student_id"),
                            rs.getString("first_name") + " " + rs.getString("last_name"));
                }
            }
        }
    }

    // ----------------------------- GRADING -----------------------------------

    /**
     * Assign or update a grade for a student on an assignment.
     * Usage: grade assignmentname username grade
     *
     * @param args assignment name, username, and grade points
     * @throws SQLException on DB error
     */
    private void cmdGrade(List<String> args) throws SQLException {
        requireActiveClass();
        if (args.size() != 3) {
            throw new IllegalArgumentException("grade assignmentname username points");
        }
        String assignmentName = args.get(0);
        String username = args.get(1);
        double points = Double.parseDouble(args.get(2));

        Integer assignmentId = findAssignmentIdByName(assignmentName);
        if (assignmentId == null) {
            System.out.println("Assignment not found: " + assignmentName);
            return;
        }

        Integer studentPk = findStudentByUsername(username);
        if (studentPk == null) {
            System.out.println("Student not found: " + username);
            return;
        }

        double maxPoints = getAssignmentMaxPoints(assignmentId);
        if (points > maxPoints) {
            System.out.printf("Warning: assigning %.2f points, but assignment has max %.2f%n",
                    points, maxPoints);
        }

        String sql = "INSERT INTO Grade (assignment_id, student_pk, points) VALUES (?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE points = VALUES(points)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, assignmentId);
            ps.setInt(2, studentPk);
            ps.setDouble(3, points);
            ps.executeUpdate();
            System.out.println("Grade recorded.");
        }
    }

    /**
     * Look up an assignment_id by name for the active class.
     *
     * @param name assignment name
     * @return assignment_id or null if not found
     * @throws SQLException on DB error
     */
    private Integer findAssignmentIdByName(String name) throws SQLException {
        String sql = "SELECT assignment_id FROM Assignment WHERE class_id = ? AND name = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activeClassId);
            ps.setString(2, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("assignment_id");
            }
        }
        return null;
    }

    /**
     * Get the maximum points configured for an assignment.
     *
     * @param assignmentId assignment primary key
     * @return maximum points configured
     * @throws SQLException on DB error
     */
    private double getAssignmentMaxPoints(int assignmentId) throws SQLException {
        String sql = "SELECT points FROM Assignment WHERE assignment_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, assignmentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble("points");
            }
        }
        return 0.0;
    }

    // ----------------------------- GRADE REPORTING ---------------------------

    /**
     * Show detailed grade breakdown for a student, grouped by category, along with
     * total and attempted overall grades out of 100.
     * Usage: student-grades username
     *
     * @param args single argument: username
     * @throws SQLException on DB error
     */
    private void cmdStudentGrades(List<String> args) throws SQLException {
        requireActiveClass();
        if (args.size() != 1) {
            throw new IllegalArgumentException("student-grades username");
        }

        String username = args.get(0);
        Integer studentPk = findStudentByUsername(username);
        if (studentPk == null) {
            System.out.println("Student not found: " + username);
            return;
        }

        // Detailed list of assignments
        String detailSql =
          "SELECT c.name AS category_name, a.name AS assignment_name, a.points AS max_points, " +
          "       g.points AS earned_points " +
          "FROM Assignment a " +
          "JOIN Category c ON a.category_id = c.category_id " +
          "LEFT JOIN Grade g ON g.assignment_id = a.assignment_id AND g.student_pk = ? " +
          "WHERE a.class_id = ? " +
          "ORDER BY c.name, a.name";

        try (PreparedStatement ps = conn.prepareStatement(detailSql)) {
            ps.setInt(1, studentPk);
            ps.setInt(2, activeClassId);
            try (ResultSet rs = ps.executeQuery()) {
                String lastCat = null;
                while (rs.next()) {
                    String cat = rs.getString("category_name");
                    if (!cat.equals(lastCat)) {
                        System.out.println("Category: " + cat);
                        lastCat = cat;
                    }
                    double earned = rs.getDouble("earned_points");
                    boolean hasEarned = !rs.wasNull();  // was NULL in DB?

                    String gradeStr = hasEarned ? String.format("%.2f", earned) : "-";

                    System.out.printf("  %-15s  (%6.2f)  Grade: %s%n",
                    rs.getString("assignment_name"),
                    rs.getDouble("max_points"),
                    gradeStr);

                }
            }
        }

        // Category and overall totals in one query
        String summarySql =
          "SELECT " +
          "  SUM(c.weight) AS total_weight, " +
          "  SUM(CASE WHEN totals.total_possible > 0 THEN " +
          "      (totals.total_earned / totals.total_possible) * c.weight " +
          "      ELSE 0 END) AS weighted_total, " +
          "  SUM(CASE WHEN totals.attempted_possible > 0 THEN " +
          "      (totals.attempted_earned / totals.attempted_possible) * c.weight " +
          "      ELSE 0 END) AS weighted_attempted " +
          "FROM Category c " +
          "JOIN ( " +
          "  SELECT a.category_id, " +
          "         SUM(a.points) AS total_possible, " +
          "         SUM(COALESCE(g.points, 0)) AS total_earned, " +
          "         SUM(CASE WHEN g.points IS NOT NULL THEN a.points ELSE 0 END) AS attempted_possible, " +
          "         SUM(CASE WHEN g.points IS NOT NULL THEN g.points ELSE 0 END) AS attempted_earned " +
          "  FROM Assignment a " +
          "  LEFT JOIN Grade g ON a.assignment_id = g.assignment_id AND g.student_pk = ? " +
          "  WHERE a.class_id = ? " +
          "  GROUP BY a.category_id " +
          ") AS totals ON totals.category_id = c.category_id " +
          "WHERE c.class_id = ?";

        try (PreparedStatement ps = conn.prepareStatement(summarySql)) {
            ps.setInt(1, studentPk);
            ps.setInt(2, activeClassId);
            ps.setInt(3, activeClassId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    double totalWeight = rs.getDouble("total_weight");
                    if (totalWeight == 0) {
                        System.out.println("No category weights configured.");
                        return;
                    }
                    double weightedTotal = rs.getDouble("weighted_total");
                    double weightedAttempted = rs.getDouble("weighted_attempted");

                    double totalGrade = (weightedTotal / totalWeight) * 100.0;
                    double attemptedGrade = (weightedAttempted / totalWeight) * 100.0;

                    System.out.printf("Overall total grade:     %.2f / 100%n", totalGrade);
                    System.out.printf("Overall attempted grade: %.2f / 100%n", attemptedGrade);
                }
            }
        }
    }

    /**
     * Show the gradebook for the active class, listing each student's total and
     * attempted grades.
     *
     * @throws SQLException on DB error
     */
    private void cmdGradebook() throws SQLException {
        requireActiveClass();

        String sql =
          "SELECT s.username, s.student_id, s.first_name, s.last_name, " +
          "       CASE WHEN weights.total_weight > 0 THEN " +
          "            (SUM(cat_contrib.total_earned_weight) / weights.total_weight) * 100 " +
          "            ELSE 0 END AS total_grade, " +
          "       CASE WHEN weights.total_weight > 0 THEN " +
          "            (SUM(cat_contrib.attempted_earned_weight) / weights.total_weight) * 100 " +
          "            ELSE 0 END AS attempted_grade " +
          "FROM Enrollment e " +
          "JOIN Student s ON e.student_pk = s.student_pk " +
          "LEFT JOIN ( " +
          "  SELECT g.student_pk, c.category_id, " +
          "         c.weight AS cat_weight, " +
          "         SUM(a.points) AS total_possible, " +
          "         SUM(COALESCE(g.points, 0)) AS total_earned, " +
          "         SUM(CASE WHEN g.points IS NOT NULL THEN a.points ELSE 0 END) AS attempted_possible, " +
          "         SUM(CASE WHEN g.points IS NOT NULL THEN g.points ELSE 0 END) AS attempted_earned, " +
          "         CASE WHEN SUM(a.points) > 0 THEN " +
          "              (SUM(COALESCE(g.points, 0)) / SUM(a.points)) * c.weight ELSE 0 END AS total_earned_weight, " +
          "         CASE WHEN SUM(CASE WHEN g.points IS NOT NULL THEN g.points ELSE 0 END) > 0 " +
          "              THEN (SUM(CASE WHEN g.points IS NOT NULL THEN g.points ELSE 0 END) / " +
          "                    SUM(CASE WHEN g.points IS NOT NULL THEN a.points ELSE 0 END)) * c.weight " +
          "              ELSE 0 END AS attempted_earned_weight " +
          "  FROM Category c " +
          "  JOIN Assignment a ON a.category_id = c.category_id " +
          "  LEFT JOIN Grade g ON g.assignment_id = a.assignment_id " +
          "  WHERE c.class_id = ? " +
          "  GROUP BY g.student_pk, c.category_id " +
          ") AS cat_contrib ON cat_contrib.student_pk = e.student_pk " +
          "JOIN ( " +
          "  SELECT class_id, SUM(weight) AS total_weight " +
          "  FROM Category WHERE class_id = ? " +
          ") AS weights ON weights.class_id = e.class_id " +
          "WHERE e.class_id = ? " +
          "GROUP BY s.username, s.student_id, s.first_name, s.last_name, weights.total_weight " +
          "ORDER BY s.username";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activeClassId);
            ps.setInt(2, activeClassId);
            ps.setInt(3, activeClassId);
            try (ResultSet rs = ps.executeQuery()) {
                System.out.printf("%-12s %-10s %-20s %-12s %-12s%n",
                                  "Username", "StudentID", "Name", "Total", "Attempted");
                while (rs.next()) {
                    System.out.printf("%-12s %-10s %-20s %8.2f %8.2f%n",
                            rs.getString("username"),
                            rs.getString("student_id"),
                            rs.getString("first_name") + " " + rs.getString("last_name"),
                            rs.getDouble("total_grade"),
                            rs.getDouble("attempted_grade"));
                }
            }
        }
    }

    // ----------------------------- UTILITIES ---------------------------------

    /**
     * Ensure that a class has been selected before executing class-specific commands.
     *
     * @throws IllegalArgumentException if no active class is selected
     */
    private void requireActiveClass() {
        if (activeClassId == null) {
            throw new IllegalArgumentException("No active class selected. Use select-class first.");
        }
    }
}
