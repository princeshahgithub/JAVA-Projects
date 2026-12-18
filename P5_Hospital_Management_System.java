// #5
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;

public class P5_Hospital_Management_System {
    private static final Set<String> BLOOD_GROUPS =
            Set.of("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");

    static boolean isValidBloodGroup(String bloodGroup) {
        return bloodGroup != null && BLOOD_GROUPS.contains(bloodGroup.trim().toUpperCase());
    }

    static String normalizeBloodGroup(String bloodGroup) {
        return bloodGroup.trim().toUpperCase();
    }

    static boolean isValidPhone(String phone) {
        if (phone == null) {
            return false;
        }
        String trimmed = phone.trim();
        if (!trimmed.matches("[+0-9][0-9 \\-]{6,14}")) {
            return false;
        }
        long digits = trimmed.chars().filter(Character::isDigit).count();
        return digits >= 7 && digits <= 15;
    }

    static class Person {
        private final int id;
        private String name;
        private int age;

        Person(int id, String name, int age) {
            this.id = id;
            this.name = name;
            this.age = age;
        }

        int getId() {
            return id;
        }

        String getName() {
            return name;
        }

        void setName(String name) {
            this.name = name;
        }

        int getAge() {
            return age;
        }

        void setAge(int age) {
            this.age = age;
        }
    }

    static class Patient extends Person {
        private String gender;
        private String condition;
        private String phone;
        private String bloodGroup;
        private LocalDate admissionDate;
        private boolean admitted;
        private int wardDays;

        Patient(int id, String name, int age, String gender, String condition,
                String phone, String bloodGroup, LocalDate admissionDate) {
            super(id, name, age);
            this.gender = gender;
            this.condition = condition;
            this.phone = phone;
            this.bloodGroup = bloodGroup;
            this.admissionDate = admissionDate;
            this.admitted = false;
            this.wardDays = 0;
        }

        String getGender() {
            return gender;
        }

        void setGender(String gender) {
            this.gender = gender;
        }

        String getCondition() {
            return condition;
        }

        void setCondition(String condition) {
            this.condition = condition;
        }

        String getPhone() {
            return phone;
        }

        void setPhone(String phone) {
            this.phone = phone;
        }

        String getBloodGroup() {
            return bloodGroup;
        }

        void setBloodGroup(String bloodGroup) {
            this.bloodGroup = bloodGroup;
        }

        LocalDate getAdmissionDate() {
            return admissionDate;
        }

        void setAdmissionDate(LocalDate admissionDate) {
            this.admissionDate = admissionDate;
        }

        boolean isAdmitted() {
            return admitted;
        }

        void admit(int days) {
            admitted = true;
            wardDays = days;
        }

        void discharge() {
            admitted = false;
        }

        int getWardDays() {
            return wardDays;
        }
    }

    static class Doctor extends Person {
        private final String specialization;
        private final double consultationFee;

        Doctor(int id, String name, int age, String specialization, double consultationFee) {
            super(id, name, age);
            this.specialization = specialization;
            this.consultationFee = consultationFee;
        }

        String getSpecialization() {
            return specialization;
        }

        double getConsultationFee() {
            return consultationFee;
        }
    }

    static class Staff extends Person {
        private final String role;

        Staff(int id, String name, int age, String role) {
            super(id, name, age);
            this.role = role;
        }

        String getRole() {
            return role;
        }
    }

    static class Appointment {
        private final int patientId;
        private final int doctorId;
        private final LocalDate date;

        Appointment(int patientId, int doctorId, LocalDate date) {
            this.patientId = patientId;
            this.doctorId = doctorId;
            this.date = date;
        }

        int getPatientId() {
            return patientId;
        }

        int getDoctorId() {
            return doctorId;
        }

        LocalDate getDate() {
            return date;
        }
    }

    static class Bill {
        private static final double WARD_CHARGE_PER_DAY = 1000.0;
        private final Patient patient;
        private final Doctor doctor;
        private final int days;

        Bill(Patient patient, Doctor doctor, int days) {
            this.patient = patient;
            this.doctor = doctor;
            this.days = days;
        }

        double total() {
            return doctor.getConsultationFee() + days * WARD_CHARGE_PER_DAY;
        }

        void print() {
            System.out.println("Bill for " + patient.getName() + " (ID " + patient.getId() + ")");
            System.out.println("Doctor: " + doctor.getName() + " (" + doctor.getSpecialization() + ")");
            System.out.printf("Consultation fee: Rs %.2f%n", doctor.getConsultationFee());
            System.out.printf("Ward charges: %d day(s) x Rs %.2f = Rs %.2f%n",
                    days, WARD_CHARGE_PER_DAY, days * WARD_CHARGE_PER_DAY);
            System.out.printf("Total amount: Rs %.2f%n", total());
        }
    }

    static class Hospital {
        private final Map<Integer, Patient> patients = new HashMap<>();
        private final Map<Integer, Doctor> doctors = new HashMap<>();
        private final List<Staff> staffMembers = new ArrayList<>();
        private final List<Appointment> appointments = new ArrayList<>();
        private final List<Bill> bills = new ArrayList<>();

        Map<Integer, Patient> getPatients() {
            return patients;
        }

        Map<Integer, Doctor> getDoctors() {
            return doctors;
        }

        List<Staff> getStaffMembers() {
            return staffMembers;
        }

        List<Appointment> getAppointments() {
            return appointments;
        }

        List<Bill> getBills() {
            return bills;
        }

        List<Patient> sortedPatients() {
            List<Patient> list = new ArrayList<>(patients.values());
            list.sort(Comparator.comparingInt(Patient::getId));
            return list;
        }

        List<Doctor> sortedDoctors() {
            List<Doctor> list = new ArrayList<>(doctors.values());
            list.sort(Comparator.comparingInt(Doctor::getId));
            return list;
        }

        boolean addPatient(Patient patient) {
            return patients.putIfAbsent(patient.getId(), patient) == null;
        }

        boolean deletePatient(int id) {
            if (patients.remove(id) == null) {
                return false;
            }
            appointments.removeIf(a -> a.getPatientId() == id);
            return true;
        }

        long admittedCount() {
            return patients.values().stream().filter(Patient::isAdmitted).count();
        }

        double totalRevenue() {
            return bills.stream().mapToDouble(Bill::total).sum();
        }

        double averagePatientAge() {
            if (patients.isEmpty()) {
                return 0.0;
            }
            return patients.values().stream().mapToInt(Patient::getAge).average().orElse(0.0);
        }

        Map<String, Integer> bloodGroupDistribution() {
            Map<String, Integer> distribution = new LinkedHashMap<>();
            for (String group : List.of("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")) {
                distribution.put(group, 0);
            }
            for (Patient patient : patients.values()) {
                distribution.merge(patient.getBloodGroup(), 1, Integer::sum);
            }
            return distribution;
        }

        Map<String, Integer> conditionCounts() {
            Map<String, Integer> counts = new HashMap<>();
            for (Patient patient : patients.values()) {
                counts.merge(patient.getCondition(), 1, Integer::sum);
            }
            return counts;
        }

        void loadSampleData() {
            addPatient(new Patient(101, "John Smith", 45, "Male", "Hypertension",
                    "123-456-7890", "O+", LocalDate.of(2023, 1, 15)));
            addPatient(new Patient(102, "Emma Wilson", 32, "Female", "Diabetes Type 2",
                    "234-567-8901", "A-", LocalDate.of(2023, 2, 22)));
            addPatient(new Patient(103, "Michael Brown", 57, "Male", "Coronary Artery Disease",
                    "345-678-9012", "B+", LocalDate.of(2023, 3, 10)));
            addPatient(new Patient(104, "Sophia Garcia", 28, "Female", "Pneumonia",
                    "456-789-0123", "AB+", LocalDate.of(2023, 4, 5)));
            addPatient(new Patient(105, "Robert Johnson", 72, "Male", "Arthritis",
                    "567-890-1234", "O-", LocalDate.of(2023, 5, 20)));
            addPatient(new Patient(106, "Olivia Martinez", 19, "Female", "Asthma",
                    "678-901-2345", "A+", LocalDate.of(2023, 6, 15)));
            addPatient(new Patient(107, "William Taylor", 41, "Male", "Migraine",
                    "789-012-3456", "B-", LocalDate.of(2023, 7, 8)));
            doctors.putIfAbsent(201, new Doctor(201, "Dr. Rao", 50, "Cardiology", 500.0));
            doctors.putIfAbsent(202, new Doctor(202, "Dr. Iyer", 42, "General Medicine", 400.0));
            doctors.putIfAbsent(203, new Doctor(203, "Dr. Khan", 38, "Orthopedics", 600.0));
            if (staffMembers.isEmpty()) {
                staffMembers.add(new Staff(301, "Nina Das", 28, "Nurse"));
                staffMembers.add(new Staff(302, "Ravi Kumar", 35, "Receptionist"));
            }
        }
    }

    private final Hospital hospital = new Hospital();
    private final BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));

    public static void main(String[] args) {
        P5_Hospital_Management_System app = new P5_Hospital_Management_System();
        if (args.length > 0 && args[0].equalsIgnoreCase("gui")) {
            app.hospital.loadSampleData();
            Hospital shared = app.hospital;
            SwingUtilities.invokeLater(() -> new HospitalGui(shared).setVisible(true));
            return;
        }
        app.run();
    }

    private void run() {
        System.out.println("Hospital Management System");
        System.out.println("Tip: run with the gui argument for the Swing dashboard interface.");
        boolean running = true;
        while (running) {
            printMenu();
            String choice = readLine("Enter your choice: ");
            if (choice == null) {
                break;
            }
            switch (choice.trim()) {
                case "1" -> loadSampleData();
                case "2" -> addPatient();
                case "3" -> updatePatient();
                case "4" -> deletePatient();
                case "5" -> addDoctor();
                case "6" -> bookAppointment();
                case "7" -> admitPatient();
                case "8" -> dischargePatient();
                case "9" -> generateBill();
                case "10" -> search();
                case "11" -> displayRecords();
                case "12" -> showDashboard();
                case "13" -> launchGui();
                case "0" -> running = false;
                default -> System.out.println("Invalid choice. Please enter a number from the menu.");
            }
        }
        System.out.println("Thank you for using the Hospital Management System.");
    }

    private void printMenu() {
        System.out.println();
        System.out.println("1. Load sample data");
        System.out.println("2. Add patient");
        System.out.println("3. Update patient");
        System.out.println("4. Delete patient");
        System.out.println("5. Add doctor");
        System.out.println("6. Book appointment");
        System.out.println("7. Admit patient");
        System.out.println("8. Discharge patient");
        System.out.println("9. Generate bill");
        System.out.println("10. Search patient or doctor");
        System.out.println("11. Display all records");
        System.out.println("12. Dashboard statistics");
        System.out.println("13. Open Swing GUI dashboard");
        System.out.println("0. Exit");
    }

    private void launchGui() {
        Hospital shared = hospital;
        SwingUtilities.invokeLater(() -> new HospitalGui(shared).setVisible(true));
        System.out.println("GUI dashboard opened in a separate window.");
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        try {
            String line = reader.readLine();
            if (line == null) {
                System.out.println();
                System.out.println("Input closed. Exiting.");
                return null;
            }
            return line;
        } catch (IOException e) {
            System.out.println("Input error. Exiting.");
            return null;
        }
    }

    private Integer readInt(String prompt) {
        String line = readLine(prompt);
        if (line == null) {
            return null;
        }
        try {
            return Integer.valueOf(line.trim());
        } catch (NumberFormatException e) {
            System.out.println("Invalid number. Please enter a whole number.");
            return null;
        }
    }

    private String readText(String prompt) {
        String line = readLine(prompt);
        if (line == null) {
            return null;
        }
        String text = line.trim();
        if (text.isEmpty()) {
            System.out.println("This field cannot be empty.");
            return null;
        }
        return text;
    }

    private void loadSampleData() {
        hospital.loadSampleData();
        System.out.println("Sample data loaded: " + hospital.getPatients().size() + " patients, "
                + hospital.getDoctors().size() + " doctors, "
                + hospital.getStaffMembers().size() + " staff.");
    }

    private Patient readPatientDetails(int id) {
        String name = readText("Patient name: ");
        if (name == null) {
            return null;
        }
        Integer age = readInt("Patient age: ");
        if (age == null || age < 0 || age > 120) {
            System.out.println("Age must be between 0 and 120.");
            return null;
        }
        String gender = readText("Gender: ");
        if (gender == null) {
            return null;
        }
        String condition = readText("Condition: ");
        if (condition == null) {
            return null;
        }
        String phone = readText("Phone: ");
        if (phone == null) {
            return null;
        }
        if (!isValidPhone(phone)) {
            System.out.println("Invalid phone number. Use 7 to 15 digits, spaces, dashes, or a leading +.");
            return null;
        }
        String bloodGroup = readText("Blood group (A+, A-, B+, B-, AB+, AB-, O+, O-): ");
        if (bloodGroup == null) {
            return null;
        }
        if (!isValidBloodGroup(bloodGroup)) {
            System.out.println("Invalid blood group. Use one of A+, A-, B+, B-, AB+, AB-, O+, O-.");
            return null;
        }
        String dateText = readLine("Admission date (YYYY-MM-DD, blank for today): ");
        if (dateText == null) {
            return null;
        }
        LocalDate admissionDate;
        if (dateText.trim().isEmpty()) {
            admissionDate = LocalDate.now();
        } else {
            try {
                admissionDate = LocalDate.parse(dateText.trim());
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date. Use the format YYYY-MM-DD.");
                return null;
            }
        }
        return new Patient(id, name, age, gender, condition, phone,
                normalizeBloodGroup(bloodGroup), admissionDate);
    }

    private void addPatient() {
        Integer id = readInt("Patient ID: ");
        if (id == null) {
            return;
        }
        if (hospital.getPatients().containsKey(id)) {
            System.out.println("Patient ID " + id + " already exists.");
            return;
        }
        Patient patient = readPatientDetails(id);
        if (patient == null) {
            return;
        }
        hospital.addPatient(patient);
        System.out.println("Patient " + patient.getName() + " added with ID " + id + ".");
    }

    private void updatePatient() {
        Integer id = readInt("Patient ID to update: ");
        if (id == null) {
            return;
        }
        Patient existing = hospital.getPatients().get(id);
        if (existing == null) {
            System.out.println("No patient found with ID " + id + ".");
            return;
        }
        System.out.println("Updating " + existing.getName() + ". Enter the new details.");
        Patient updated = readPatientDetails(id);
        if (updated == null) {
            return;
        }
        existing.setName(updated.getName());
        existing.setAge(updated.getAge());
        existing.setGender(updated.getGender());
        existing.setCondition(updated.getCondition());
        existing.setPhone(updated.getPhone());
        existing.setBloodGroup(updated.getBloodGroup());
        existing.setAdmissionDate(updated.getAdmissionDate());
        System.out.println("Patient " + existing.getName() + " updated successfully.");
    }

    private void deletePatient() {
        Integer id = readInt("Patient ID to delete: ");
        if (id == null) {
            return;
        }
        Patient existing = hospital.getPatients().get(id);
        if (existing == null) {
            System.out.println("No patient found with ID " + id + ".");
            return;
        }
        hospital.deletePatient(id);
        System.out.println("Patient " + existing.getName() + " deleted successfully.");
    }

    private void addDoctor() {
        Integer id = readInt("Doctor ID: ");
        if (id == null) {
            return;
        }
        if (hospital.getDoctors().containsKey(id)) {
            System.out.println("Doctor ID " + id + " already exists.");
            return;
        }
        String name = readText("Doctor name: ");
        if (name == null) {
            return;
        }
        Integer age = readInt("Doctor age: ");
        if (age == null || age < 18 || age > 100) {
            System.out.println("Age must be between 18 and 100.");
            return;
        }
        String specialization = readText("Specialization: ");
        if (specialization == null) {
            return;
        }
        String feeText = readLine("Consultation fee: ");
        if (feeText == null) {
            return;
        }
        double fee;
        try {
            fee = Double.parseDouble(feeText.trim());
        } catch (NumberFormatException e) {
            System.out.println("Invalid fee. Please enter a number.");
            return;
        }
        if (fee < 0) {
            System.out.println("Fee cannot be negative.");
            return;
        }
        hospital.getDoctors().put(id, new Doctor(id, name, age, specialization, fee));
        System.out.println("Doctor " + name + " added with ID " + id + ".");
    }

    private void bookAppointment() {
        Integer patientId = readInt("Patient ID: ");
        if (patientId == null) {
            return;
        }
        Patient patient = hospital.getPatients().get(patientId);
        if (patient == null) {
            System.out.println("No patient found with ID " + patientId + ".");
            return;
        }
        Integer doctorId = readInt("Doctor ID: ");
        if (doctorId == null) {
            return;
        }
        Doctor doctor = hospital.getDoctors().get(doctorId);
        if (doctor == null) {
            System.out.println("No doctor found with ID " + doctorId + ".");
            return;
        }
        String dateText = readLine("Appointment date (YYYY-MM-DD): ");
        if (dateText == null) {
            return;
        }
        LocalDate date;
        try {
            date = LocalDate.parse(dateText.trim());
        } catch (DateTimeParseException e) {
            System.out.println("Invalid date. Use the format YYYY-MM-DD.");
            return;
        }
        for (Appointment existing : hospital.getAppointments()) {
            if (existing.getDoctorId() == doctorId && existing.getDate().equals(date)) {
                System.out.println(doctor.getName() + " already has an appointment on " + date + ".");
                return;
            }
        }
        hospital.getAppointments().add(new Appointment(patientId, doctorId, date));
        System.out.println("Appointment booked: " + patient.getName() + " with "
                + doctor.getName() + " on " + date + ".");
    }

    private void admitPatient() {
        Integer id = readInt("Patient ID: ");
        if (id == null) {
            return;
        }
        Patient patient = hospital.getPatients().get(id);
        if (patient == null) {
            System.out.println("No patient found with ID " + id + ".");
            return;
        }
        if (patient.isAdmitted()) {
            System.out.println(patient.getName() + " is already admitted.");
            return;
        }
        Integer days = readInt("Expected ward days: ");
        if (days == null || days <= 0) {
            System.out.println("Ward days must be a positive number.");
            return;
        }
        patient.admit(days);
        System.out.println(patient.getName() + " admitted for " + days + " day(s).");
    }

    private void dischargePatient() {
        Integer id = readInt("Patient ID: ");
        if (id == null) {
            return;
        }
        Patient patient = hospital.getPatients().get(id);
        if (patient == null) {
            System.out.println("No patient found with ID " + id + ".");
            return;
        }
        if (!patient.isAdmitted()) {
            System.out.println(patient.getName() + " is not admitted.");
            return;
        }
        patient.discharge();
        System.out.println(patient.getName() + " discharged after " + patient.getWardDays() + " day(s).");
    }

    private void generateBill() {
        Integer patientId = readInt("Patient ID: ");
        if (patientId == null) {
            return;
        }
        Patient patient = hospital.getPatients().get(patientId);
        if (patient == null) {
            System.out.println("No patient found with ID " + patientId + ".");
            return;
        }
        Integer doctorId = readInt("Doctor ID: ");
        if (doctorId == null) {
            return;
        }
        Doctor doctor = hospital.getDoctors().get(doctorId);
        if (doctor == null) {
            System.out.println("No doctor found with ID " + doctorId + ".");
            return;
        }
        int days = patient.getWardDays();
        if (days <= 0) {
            Integer entered = readInt("Ward days: ");
            if (entered == null || entered < 0) {
                System.out.println("Ward days cannot be negative.");
                return;
            }
            days = entered;
        }
        Bill bill = new Bill(patient, doctor, days);
        hospital.getBills().add(bill);
        bill.print();
    }

    private String patientLine(Patient patient) {
        return patient.getId() + " | " + patient.getName() + " | Age " + patient.getAge()
                + " | " + patient.getGender() + " | " + patient.getCondition()
                + " | " + patient.getPhone() + " | Blood " + patient.getBloodGroup()
                + " | Admitted on " + patient.getAdmissionDate()
                + " | " + (patient.isAdmitted() ? "Admitted" : "Not admitted");
    }

    private void search() {
        String query = readText("Enter ID or name to search: ");
        if (query == null) {
            return;
        }
        String lower = query.toLowerCase();
        boolean found = false;
        for (Patient patient : hospital.sortedPatients()) {
            if (String.valueOf(patient.getId()).equals(query)
                    || patient.getName().toLowerCase().contains(lower)
                    || patient.getCondition().toLowerCase().contains(lower)
                    || patient.getBloodGroup().equalsIgnoreCase(query)) {
                System.out.println("Patient: " + patientLine(patient));
                found = true;
            }
        }
        for (Doctor doctor : hospital.sortedDoctors()) {
            if (String.valueOf(doctor.getId()).equals(query)
                    || doctor.getName().toLowerCase().contains(lower)
                    || doctor.getSpecialization().toLowerCase().contains(lower)) {
                System.out.printf("Doctor: %d | %s | Age %d | %s | Fee Rs %.2f%n",
                        doctor.getId(), doctor.getName(), doctor.getAge(),
                        doctor.getSpecialization(), doctor.getConsultationFee());
                found = true;
            }
        }
        if (!found) {
            System.out.println("No records found for: " + query);
        }
    }

    private void displayRecords() {
        System.out.println("Patients:");
        if (hospital.getPatients().isEmpty()) {
            System.out.println("No patients recorded.");
        }
        for (Patient patient : hospital.sortedPatients()) {
            System.out.println(patientLine(patient));
        }
        System.out.println("Doctors:");
        if (hospital.getDoctors().isEmpty()) {
            System.out.println("No doctors recorded.");
        }
        for (Doctor doctor : hospital.sortedDoctors()) {
            System.out.printf("%d | %s | Age %d | %s | Fee Rs %.2f%n",
                    doctor.getId(), doctor.getName(), doctor.getAge(),
                    doctor.getSpecialization(), doctor.getConsultationFee());
        }
        System.out.println("Staff:");
        if (hospital.getStaffMembers().isEmpty()) {
            System.out.println("No staff recorded.");
        }
        for (Staff staff : hospital.getStaffMembers()) {
            System.out.println(staff.getId() + " | " + staff.getName() + " | " + staff.getRole());
        }
        System.out.println("Appointments:");
        if (hospital.getAppointments().isEmpty()) {
            System.out.println("No appointments booked.");
        }
        for (Appointment appointment : hospital.getAppointments()) {
            Patient patient = hospital.getPatients().get(appointment.getPatientId());
            Doctor doctor = hospital.getDoctors().get(appointment.getDoctorId());
            System.out.println(appointment.getDate() + " | "
                    + (patient == null ? appointment.getPatientId() : patient.getName())
                    + " with " + (doctor == null ? appointment.getDoctorId() : doctor.getName()));
        }
    }

    private void showDashboard() {
        System.out.println("Hospital Dashboard");
        System.out.println("Total patients: " + hospital.getPatients().size());
        System.out.println("Currently admitted: " + hospital.admittedCount());
        System.out.println("Total doctors: " + hospital.getDoctors().size());
        System.out.println("Total staff: " + hospital.getStaffMembers().size());
        System.out.println("Total appointments: " + hospital.getAppointments().size());
        System.out.println("Bills generated: " + hospital.getBills().size());
        System.out.printf("Total revenue: Rs %.2f%n", hospital.totalRevenue());
        System.out.printf("Average patient age: %.1f%n", hospital.averagePatientAge());
        System.out.println("Blood group distribution:");
        hospital.bloodGroupDistribution().forEach(
                (group, count) -> System.out.println(group + ": " + count));
        System.out.println("Conditions:");
        if (hospital.conditionCounts().isEmpty()) {
            System.out.println("No patients recorded.");
        }
        hospital.conditionCounts().entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .forEach(entry -> System.out.println(entry.getKey() + ": " + entry.getValue()));
    }

    static class HospitalGui extends JFrame {
        private static final long serialVersionUID = 1L;
        private final transient Hospital hospital;
        private final DefaultTableModel tableModel;
        private final JTable patientTable;
        private final JTextField idField = new JTextField(8);
        private final JTextField nameField = new JTextField(16);
        private final JTextField ageField = new JTextField(5);
        private final JComboBox<String> genderBox =
                new JComboBox<>(new String[] {"Male", "Female", "Other"});
        private final JTextField conditionField = new JTextField(16);
        private final JTextField phoneField = new JTextField(14);
        private final JComboBox<String> bloodBox = new JComboBox<>(
                new String[] {"A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"});
        private final JTextField dateField = new JTextField(10);
        private final JLabel statusLabel = new JLabel("Ready");
        private final JTextArea dashboardArea = new JTextArea();

        @SuppressWarnings("this-escape")
        HospitalGui(Hospital hospital) {
            this.hospital = hospital;
            setTitle("Hospital Management System");
            setSize(1000, 700);
            setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            setLayout(new BorderLayout());

            JPanel headerPanel = new JPanel(new BorderLayout());
            headerPanel.setBackground(new Color(41, 128, 185));
            headerPanel.setPreferredSize(new Dimension(1000, 60));
            JLabel titleLabel = new JLabel("Hospital Management System");
            titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
            titleLabel.setForeground(Color.WHITE);
            titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 0));
            headerPanel.add(titleLabel, BorderLayout.WEST);
            add(headerPanel, BorderLayout.NORTH);

            String[] columns = {"ID", "Name", "Age", "Gender", "Condition",
                    "Phone", "Blood", "Admission Date", "Admitted"};
            tableModel = new DefaultTableModel(columns, 0) {
                private static final long serialVersionUID = 1L;

                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            patientTable = new JTable(tableModel);

            JPanel formPanel = new JPanel(new GridLayout(0, 4, 8, 6));
            formPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            formPanel.add(new JLabel("Patient ID"));
            formPanel.add(idField);
            formPanel.add(new JLabel("Name"));
            formPanel.add(nameField);
            formPanel.add(new JLabel("Age"));
            formPanel.add(ageField);
            formPanel.add(new JLabel("Gender"));
            formPanel.add(genderBox);
            formPanel.add(new JLabel("Condition"));
            formPanel.add(conditionField);
            formPanel.add(new JLabel("Phone"));
            formPanel.add(phoneField);
            formPanel.add(new JLabel("Blood group"));
            formPanel.add(bloodBox);
            formPanel.add(new JLabel("Admission date"));
            formPanel.add(dateField);

            JButton addButton = new JButton("Add Patient");
            JButton updateButton = new JButton("Update Patient");
            JButton editButton = new JButton("Edit Selected");
            JButton deleteButton = new JButton("Delete Patient");
            JButton clearButton = new JButton("Clear Fields");
            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            buttonPanel.add(addButton);
            buttonPanel.add(updateButton);
            buttonPanel.add(editButton);
            buttonPanel.add(deleteButton);
            buttonPanel.add(clearButton);

            JPanel patientPanel = new JPanel(new BorderLayout());
            patientPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            JPanel northPanel = new JPanel(new BorderLayout());
            northPanel.add(formPanel, BorderLayout.CENTER);
            northPanel.add(buttonPanel, BorderLayout.SOUTH);
            patientPanel.add(northPanel, BorderLayout.NORTH);
            patientPanel.add(new JScrollPane(patientTable), BorderLayout.CENTER);

            dashboardArea.setEditable(false);
            dashboardArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
            JPanel dashboardPanel = new JPanel(new BorderLayout());
            dashboardPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            dashboardPanel.add(new JScrollPane(dashboardArea), BorderLayout.CENTER);

            JTabbedPane tabbedPane = new JTabbedPane();
            tabbedPane.setFont(new Font("Arial", Font.PLAIN, 14));
            tabbedPane.addTab("Patient Management", null, patientPanel, "Manage patient records");
            tabbedPane.addTab("Dashboard", null, dashboardPanel, "View hospital statistics");
            tabbedPane.addChangeListener(e -> {
                if (tabbedPane.getSelectedIndex() == 1) {
                    refreshDashboard();
                }
            });
            add(tabbedPane, BorderLayout.CENTER);

            JPanel statusPanel = new JPanel(new BorderLayout());
            statusPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            statusPanel.add(statusLabel, BorderLayout.WEST);
            add(statusPanel, BorderLayout.SOUTH);

            addButton.addActionListener(e -> addPatientFromForm());
            updateButton.addActionListener(e -> updatePatientFromForm());
            editButton.addActionListener(e -> editSelectedPatient());
            deleteButton.addActionListener(e -> deletePatientFromForm());
            clearButton.addActionListener(e -> clearFields());

            dateField.setText(LocalDate.now().toString());
            refreshTable();
            refreshDashboard();
            setLocationRelativeTo(null);
        }

        private void updateStatus(String message) {
            statusLabel.setText(message);
            Timer timer = new Timer(3000, e -> statusLabel.setText("Ready"));
            timer.setRepeats(false);
            timer.start();
        }

        private void showError(String message) {
            JOptionPane.showMessageDialog(this, message, "Invalid Input",
                    JOptionPane.WARNING_MESSAGE);
            updateStatus(message);
        }

        private Patient patientFromForm() {
            int id;
            int age;
            try {
                id = Integer.parseInt(idField.getText().trim());
                age = Integer.parseInt(ageField.getText().trim());
            } catch (NumberFormatException e) {
                showError("Patient ID and age must be whole numbers.");
                return null;
            }
            String patientName = nameField.getText().trim();
            String condition = conditionField.getText().trim();
            String phone = phoneField.getText().trim();
            String bloodGroup = String.valueOf(bloodBox.getSelectedItem());
            String gender = String.valueOf(genderBox.getSelectedItem());
            if (patientName.isEmpty() || condition.isEmpty()) {
                showError("Name and condition cannot be empty.");
                return null;
            }
            if (age < 0 || age > 120) {
                showError("Age must be between 0 and 120.");
                return null;
            }
            if (!isValidPhone(phone)) {
                showError("Invalid phone number. Use 7 to 15 digits.");
                return null;
            }
            LocalDate admissionDate;
            try {
                admissionDate = dateField.getText().trim().isEmpty()
                        ? LocalDate.now() : LocalDate.parse(dateField.getText().trim());
            } catch (DateTimeParseException e) {
                showError("Admission date must use the format YYYY-MM-DD.");
                return null;
            }
            return new Patient(id, patientName, age, gender, condition, phone,
                    bloodGroup, admissionDate);
        }

        private void addPatientFromForm() {
            Patient patient = patientFromForm();
            if (patient == null) {
                return;
            }
            if (!hospital.addPatient(patient)) {
                showError("Patient ID " + patient.getId() + " already exists.");
                return;
            }
            refreshTable();
            refreshDashboard();
            clearFields();
            updateStatus("Patient added successfully: " + patient.getName());
        }

        private void updatePatientFromForm() {
            Patient updated = patientFromForm();
            if (updated == null) {
                return;
            }
            Patient existing = hospital.getPatients().get(updated.getId());
            if (existing == null) {
                showError("No patient found with ID " + updated.getId() + ".");
                return;
            }
            existing.setName(updated.getName());
            existing.setAge(updated.getAge());
            existing.setGender(updated.getGender());
            existing.setCondition(updated.getCondition());
            existing.setPhone(updated.getPhone());
            existing.setBloodGroup(updated.getBloodGroup());
            existing.setAdmissionDate(updated.getAdmissionDate());
            refreshTable();
            refreshDashboard();
            clearFields();
            updateStatus("Patient updated successfully: " + existing.getName());
        }

        private Patient selectedPatient() {
            int row = patientTable.getSelectedRow();
            if (row < 0) {
                return null;
            }
            int id = Integer.parseInt(String.valueOf(tableModel.getValueAt(row, 0)));
            return hospital.getPatients().get(id);
        }

        private void editSelectedPatient() {
            Patient patient = selectedPatient();
            if (patient == null) {
                JOptionPane.showMessageDialog(this, "Please select a patient to edit",
                        "No Selection", JOptionPane.WARNING_MESSAGE);
                return;
            }
            idField.setText(String.valueOf(patient.getId()));
            nameField.setText(patient.getName());
            ageField.setText(String.valueOf(patient.getAge()));
            genderBox.setSelectedItem(patient.getGender());
            conditionField.setText(patient.getCondition());
            phoneField.setText(patient.getPhone());
            bloodBox.setSelectedItem(patient.getBloodGroup());
            dateField.setText(patient.getAdmissionDate().toString());
            updateStatus("Editing patient: " + patient.getName());
        }

        private void deletePatientFromForm() {
            Patient patient = selectedPatient();
            if (patient == null) {
                try {
                    int id = Integer.parseInt(idField.getText().trim());
                    patient = hospital.getPatients().get(id);
                } catch (NumberFormatException e) {
                    patient = null;
                }
            }
            if (patient == null) {
                showError("Select a patient or enter an existing patient ID to delete.");
                return;
            }
            hospital.deletePatient(patient.getId());
            refreshTable();
            refreshDashboard();
            clearFields();
            updateStatus("Patient deleted successfully");
        }

        private void clearFields() {
            idField.setText("");
            nameField.setText("");
            ageField.setText("");
            conditionField.setText("");
            phoneField.setText("");
            genderBox.setSelectedIndex(0);
            bloodBox.setSelectedIndex(0);
            dateField.setText(LocalDate.now().toString());
        }

        private void refreshTable() {
            tableModel.setRowCount(0);
            for (Patient patient : hospital.sortedPatients()) {
                tableModel.addRow(new Object[] {
                    patient.getId(), patient.getName(), patient.getAge(), patient.getGender(),
                    patient.getCondition(), patient.getPhone(), patient.getBloodGroup(),
                    patient.getAdmissionDate(), patient.isAdmitted() ? "Yes" : "No"
                });
            }
        }

        private void refreshDashboard() {
            StringBuilder text = new StringBuilder();
            text.append("Hospital Dashboard\n\n");
            text.append("Total patients: ").append(hospital.getPatients().size()).append('\n');
            text.append("Currently admitted: ").append(hospital.admittedCount()).append('\n');
            text.append("Total doctors: ").append(hospital.getDoctors().size()).append('\n');
            text.append("Total staff: ").append(hospital.getStaffMembers().size()).append('\n');
            text.append("Total appointments: ").append(hospital.getAppointments().size()).append('\n');
            text.append("Bills generated: ").append(hospital.getBills().size()).append('\n');
            text.append(String.format("Total revenue: Rs %.2f%n", hospital.totalRevenue()));
            text.append(String.format("Average patient age: %.1f%n", hospital.averagePatientAge()));
            text.append("\nBlood group distribution:\n");
            hospital.bloodGroupDistribution().forEach(
                    (group, count) -> text.append(group).append(": ").append(count).append('\n'));
            text.append("\nConditions:\n");
            if (hospital.conditionCounts().isEmpty()) {
                text.append("No patients recorded.\n");
            }
            hospital.conditionCounts().entrySet().stream()
                    .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()
                            .thenComparing(Map.Entry.comparingByKey()))
                    .forEach(entry -> text.append(entry.getKey()).append(": ")
                            .append(entry.getValue()).append('\n'));
            dashboardArea.setText(text.toString());
            dashboardArea.setCaretPosition(0);
        }
    }
}
