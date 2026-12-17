import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class P5_Hospital_Management_System {
    static class Person {
        private final int id;
        private final String name;
        private final int age;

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

        int getAge() {
            return age;
        }
    }

    static class Patient extends Person {
        private final String ailment;
        private boolean admitted;
        private int wardDays;

        Patient(int id, String name, int age, String ailment) {
            super(id, name, age);
            this.ailment = ailment;
            this.admitted = false;
            this.wardDays = 0;
        }

        String getAilment() {
            return ailment;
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

    private final Map<Integer, Patient> patients = new HashMap<>();
    private final Map<Integer, Doctor> doctors = new HashMap<>();
    private final List<Staff> staffMembers = new ArrayList<>();
    private final List<Appointment> appointments = new ArrayList<>();
    private final BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));

    public static void main(String[] args) {
        new P5_Hospital_Management_System().run();
    }

    private void run() {
        System.out.println("Hospital Management System");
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
                case "3" -> addDoctor();
                case "4" -> bookAppointment();
                case "5" -> admitPatient();
                case "6" -> dischargePatient();
                case "7" -> generateBill();
                case "8" -> search();
                case "9" -> displayRecords();
                case "10" -> showStatistics();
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
        System.out.println("3. Add doctor");
        System.out.println("4. Book appointment");
        System.out.println("5. Admit patient");
        System.out.println("6. Discharge patient");
        System.out.println("7. Generate bill");
        System.out.println("8. Search patient or doctor");
        System.out.println("9. Display all records");
        System.out.println("10. Hospital statistics");
        System.out.println("0. Exit");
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
        patients.putIfAbsent(101, new Patient(101, "Aarav Shah", 30, "Flu"));
        patients.putIfAbsent(102, new Patient(102, "Meera Patel", 45, "Diabetes"));
        patients.putIfAbsent(103, new Patient(103, "Kabir Singh", 62, "Heart checkup"));
        doctors.putIfAbsent(201, new Doctor(201, "Dr. Rao", 50, "Cardiology", 500.0));
        doctors.putIfAbsent(202, new Doctor(202, "Dr. Iyer", 42, "General Medicine", 400.0));
        doctors.putIfAbsent(203, new Doctor(203, "Dr. Khan", 38, "Orthopedics", 600.0));
        if (staffMembers.isEmpty()) {
            staffMembers.add(new Staff(301, "Nina Das", 28, "Nurse"));
            staffMembers.add(new Staff(302, "Ravi Kumar", 35, "Receptionist"));
        }
        System.out.println("Sample data loaded: " + patients.size() + " patients, "
                + doctors.size() + " doctors, " + staffMembers.size() + " staff.");
    }

    private void addPatient() {
        Integer id = readInt("Patient ID: ");
        if (id == null) {
            return;
        }
        if (patients.containsKey(id)) {
            System.out.println("Patient ID " + id + " already exists.");
            return;
        }
        String name = readText("Patient name: ");
        if (name == null) {
            return;
        }
        Integer age = readInt("Patient age: ");
        if (age == null || age < 0 || age > 120) {
            System.out.println("Age must be between 0 and 120.");
            return;
        }
        String ailment = readText("Ailment: ");
        if (ailment == null) {
            return;
        }
        patients.put(id, new Patient(id, name, age, ailment));
        System.out.println("Patient " + name + " added with ID " + id + ".");
    }

    private void addDoctor() {
        Integer id = readInt("Doctor ID: ");
        if (id == null) {
            return;
        }
        if (doctors.containsKey(id)) {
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
        doctors.put(id, new Doctor(id, name, age, specialization, fee));
        System.out.println("Doctor " + name + " added with ID " + id + ".");
    }

    private void bookAppointment() {
        Integer patientId = readInt("Patient ID: ");
        if (patientId == null) {
            return;
        }
        Patient patient = patients.get(patientId);
        if (patient == null) {
            System.out.println("No patient found with ID " + patientId + ".");
            return;
        }
        Integer doctorId = readInt("Doctor ID: ");
        if (doctorId == null) {
            return;
        }
        Doctor doctor = doctors.get(doctorId);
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
        for (Appointment existing : appointments) {
            if (existing.getDoctorId() == doctorId && existing.getDate().equals(date)) {
                System.out.println(doctor.getName() + " already has an appointment on " + date + ".");
                return;
            }
        }
        appointments.add(new Appointment(patientId, doctorId, date));
        System.out.println("Appointment booked: " + patient.getName() + " with "
                + doctor.getName() + " on " + date + ".");
    }

    private void admitPatient() {
        Integer id = readInt("Patient ID: ");
        if (id == null) {
            return;
        }
        Patient patient = patients.get(id);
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
        Patient patient = patients.get(id);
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
        Patient patient = patients.get(patientId);
        if (patient == null) {
            System.out.println("No patient found with ID " + patientId + ".");
            return;
        }
        Integer doctorId = readInt("Doctor ID: ");
        if (doctorId == null) {
            return;
        }
        Doctor doctor = doctors.get(doctorId);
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
        new Bill(patient, doctor, days).print();
    }

    private void search() {
        String query = readText("Enter ID or name to search: ");
        if (query == null) {
            return;
        }
        boolean found = false;
        for (Patient patient : patients.values()) {
            if (String.valueOf(patient.getId()).equals(query)
                    || patient.getName().toLowerCase().contains(query.toLowerCase())) {
                System.out.println("Patient: " + patient.getId() + " | " + patient.getName()
                        + " | Age " + patient.getAge() + " | " + patient.getAilment()
                        + " | " + (patient.isAdmitted() ? "Admitted" : "Not admitted"));
                found = true;
            }
        }
        for (Doctor doctor : doctors.values()) {
            if (String.valueOf(doctor.getId()).equals(query)
                    || doctor.getName().toLowerCase().contains(query.toLowerCase())
                    || doctor.getSpecialization().toLowerCase().contains(query.toLowerCase())) {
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
        if (patients.isEmpty()) {
            System.out.println("No patients recorded.");
        }
        for (Patient patient : patients.values()) {
            System.out.println(patient.getId() + " | " + patient.getName() + " | Age "
                    + patient.getAge() + " | " + patient.getAilment() + " | "
                    + (patient.isAdmitted() ? "Admitted" : "Not admitted"));
        }
        System.out.println("Doctors:");
        if (doctors.isEmpty()) {
            System.out.println("No doctors recorded.");
        }
        for (Doctor doctor : doctors.values()) {
            System.out.printf("%d | %s | Age %d | %s | Fee Rs %.2f%n",
                    doctor.getId(), doctor.getName(), doctor.getAge(),
                    doctor.getSpecialization(), doctor.getConsultationFee());
        }
        System.out.println("Staff:");
        if (staffMembers.isEmpty()) {
            System.out.println("No staff recorded.");
        }
        for (Staff staff : staffMembers) {
            System.out.println(staff.getId() + " | " + staff.getName() + " | " + staff.getRole());
        }
        System.out.println("Appointments:");
        if (appointments.isEmpty()) {
            System.out.println("No appointments booked.");
        }
        for (Appointment appointment : appointments) {
            Patient patient = patients.get(appointment.getPatientId());
            Doctor doctor = doctors.get(appointment.getDoctorId());
            System.out.println(appointment.getDate() + " | "
                    + (patient == null ? appointment.getPatientId() : patient.getName())
                    + " with " + (doctor == null ? appointment.getDoctorId() : doctor.getName()));
        }
    }

    private void showStatistics() {
        long admitted = patients.values().stream().filter(Patient::isAdmitted).count();
        System.out.println("Total patients: " + patients.size());
        System.out.println("Currently admitted: " + admitted);
        System.out.println("Total doctors: " + doctors.size());
        System.out.println("Total staff: " + staffMembers.size());
        System.out.println("Total appointments: " + appointments.size());
    }
}
