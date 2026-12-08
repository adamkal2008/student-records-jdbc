import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Scanner;

/**
 * Student Records Management System
 * Uses Java, JDBC and SQLite.
 */
public class StudentRecordsApp {

    // JDBC URL: "jdbc:sqlite:" + the database file name (created automatically if missing)
    private static final String DB_URL = "jdbc:sqlite:students.db";
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        // 1. Establish a connection to the SQLite database
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            System.out.println("Connected to SQLite database successfully.");

            // 2. Create the students table
            createTable(conn);

            boolean running = true;
            while (running) {
                showMenu();
                String choice = scanner.nextLine().trim();

                switch (choice) {
                    case "1" -> registerStudent(conn);
                    case "2" -> displayAllStudents(conn);
                    case "3" -> searchStudent(conn);
                    case "4" -> updateDepartment(conn);
                    case "5" -> deleteStudent(conn);
                    case "6" -> {
                        System.out.println("Exiting application. Goodbye!");
                        running = false;
                    }
                    default -> System.out.println("Invalid choice. Please enter a number from 1 to 6.");
                }
            }
        } catch (SQLException e) {
            System.out.println("Database connection error: " + e.getMessage());
        }
    }

    private static void showMenu() {
        System.out.println("\n========== STUDENT RECORDS MANAGEMENT ==========");
        System.out.println("1. Register a new student");
        System.out.println("2. Display all students");
        System.out.println("3. Search for a student (matric number)");
        System.out.println("4. Update a student's department");
        System.out.println("5. Delete a student record");
        System.out.println("6. Exit");
        System.out.print("Enter your choice: ");
    }

    // ------------------------------------------------------------------
    // 2. Create the students table (Statement is fine: no user input here)
    // ------------------------------------------------------------------
    private static void createTable(Connection conn) throws SQLException {
        String sql = """
                CREATE TABLE IF NOT EXISTS students (
                    student_id INTEGER PRIMARY KEY,
                    first_name TEXT NOT NULL,
                    last_name  TEXT NOT NULL,
                    matric_no  TEXT NOT NULL UNIQUE,
                    department TEXT NOT NULL
                )
                """;
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            System.out.println("Table 'students' is ready.");
        }
    }

    // ------------------------------------------------------------------
    // 3. Register a new student (PreparedStatement, user-supplied values)
    // ------------------------------------------------------------------
    private static void registerStudent(Connection conn) {
        System.out.println("\n--- REGISTER NEW STUDENT ---");
        String firstName  = readNonEmpty("First name: ");
        String lastName   = readNonEmpty("Last name: ");
        String matricNo   = readNonEmpty("Matric number: ");
        String department = readNonEmpty("Department: ");

        String sql = "INSERT INTO students (first_name, last_name, matric_no, department) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, firstName);
            ps.setString(2, lastName);
            ps.setString(3, matricNo);
            ps.setString(4, department);
            ps.executeUpdate();
            System.out.println("Student registered successfully.");
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE")) {
                System.out.println("Error: a student with matric number " + matricNo + " already exists.");
            } else {
                System.out.println("Error registering student: " + e.getMessage());
            }
        }
    }

    // ------------------------------------------------------------------
    // 4. Display all registered students
    // ------------------------------------------------------------------
    private static void displayAllStudents(Connection conn) {
        System.out.println("\n--- ALL REGISTERED STUDENTS ---");
        String sql = "SELECT student_id, first_name, last_name, matric_no, department FROM students ORDER BY student_id";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            printHeader();
            int count = 0;
            while (rs.next()) {
                printRow(rs);
                count++;
            }
            System.out.println("-".repeat(86));
            System.out.println("Total students: " + count);
        } catch (SQLException e) {
            System.out.println("Error retrieving students: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // 5. Search for a student using their matriculation number
    // ------------------------------------------------------------------
    private static void searchStudent(Connection conn) {
        System.out.println("\n--- SEARCH STUDENT ---");
        String matricNo = readNonEmpty("Enter matric number: ");

        String sql = "SELECT student_id, first_name, last_name, matric_no, department FROM students WHERE matric_no = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, matricNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    System.out.println("Student found:");
                    printHeader();
                    printRow(rs);
                    System.out.println("-".repeat(86));
                } else {
                    System.out.println("No student found with matric number " + matricNo + ".");
                }
            }
        } catch (SQLException e) {
            System.out.println("Error searching for student: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // 6. Update a student's department
    // ------------------------------------------------------------------
    private static void updateDepartment(Connection conn) {
        System.out.println("\n--- UPDATE DEPARTMENT ---");
        String matricNo      = readNonEmpty("Enter matric number: ");
        String newDepartment = readNonEmpty("Enter new department: ");

        String sql = "UPDATE students SET department = ? WHERE matric_no = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newDepartment);
            ps.setString(2, matricNo);
            int rows = ps.executeUpdate();   // number of rows changed
            if (rows > 0) {
                System.out.println("Department updated successfully.");
            } else {
                System.out.println("No student found with matric number " + matricNo + ".");
            }
        } catch (SQLException e) {
            System.out.println("Error updating department: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // 7. Delete a student record using the matriculation number
    // ------------------------------------------------------------------
    private static void deleteStudent(Connection conn) {
        System.out.println("\n--- DELETE STUDENT ---");
        String matricNo = readNonEmpty("Enter matric number: ");
        System.out.print("Are you sure you want to delete this record? (yes/no): ");
        String confirm = scanner.nextLine().trim();

        if (!confirm.equalsIgnoreCase("yes")) {
            System.out.println("Delete cancelled.");
            return;
        }

        String sql = "DELETE FROM students WHERE matric_no = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, matricNo);
            int rows = ps.executeUpdate();
            if (rows > 0) {
                System.out.println("Student record deleted successfully.");
            } else {
                System.out.println("No student found with matric number " + matricNo + ".");
            }
        } catch (SQLException e) {
            System.out.println("Error deleting student: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Helper methods
    // ------------------------------------------------------------------
    private static String readNonEmpty(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("This field cannot be empty.");
        }
    }

    private static void printHeader() {
        System.out.println("-".repeat(86));
        System.out.printf("%-5s %-15s %-15s %-15s %-30s%n", "ID", "First Name", "Last Name", "Matric No", "Department");
        System.out.println("-".repeat(86));
    }

    private static void printRow(ResultSet rs) throws SQLException {
        System.out.printf("%-5d %-15s %-15s %-15s %-30s%n",
                rs.getInt("student_id"),
                rs.getString("first_name"),
                rs.getString("last_name"),
                rs.getString("matric_no"),
                rs.getString("department"));
    }
}
