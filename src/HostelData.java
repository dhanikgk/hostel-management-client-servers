import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * All hostel business logic and storage. Every public method is synchronized, so when many clients
 * (many server threads) call it at the same time only one runs at a time and the data stays consistent.
 */
public class HostelData {
    public static final String ADMIN = "ADMIN", STUDENT = "STUDENT";
    public static final String DEFAULT_STUDENT_PASSWORD = "welcome123";
    public static final String[] ROOM_TYPES = {"Single", "Double", "Triple", "Dormitory"};
    public static final String[] COMPLAINT_CATEGORIES = {"Electrical", "Plumbing", "Cleaning", "Internet", "Mess/Food", "Furniture", "Other"};
    public static final String[] COMPLAINT_STATUS = {"OPEN", "IN_PROGRESS", "RESOLVED"};
    public static final String[] PAY_MODES = {"Cash", "UPI", "Card", "Cheque"};

    private final Table users, students, rooms, payments, complaints, visitors, notices;

    public HostelData(File dir) throws IOException {
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("cannot create " + dir);
        users      = new Table(dir, "users", "username", "salt", "hash", "role", "usn");
        students   = new Table(dir, "students", "usn", "name", "phone", "course", "year", "guardian", "guardianPhone", "room", "allotDate");
        rooms      = new Table(dir, "rooms", "roomNo", "capacity", "type", "fee", "floor");
        payments   = new Table(dir, "payments", "id", "usn", "month", "amount", "date", "mode");
        complaints = new Table(dir, "complaints", "id", "usn", "category", "description", "status", "date", "remark");
        visitors   = new Table(dir, "visitors", "id", "usn", "visitor", "relation", "purpose", "timeIn", "timeOut");
        notices    = new Table(dir, "notices", "id", "title", "body", "date", "postedBy");
        if (users.find("username", "admin") == null) addUserRow("admin", "admin123", ADMIN, "");
    }

    // ================================================================ login and accounts

    /** Returns {role, displayName, usn}. users columns: 0 username, 1 salt, 2 hash, 3 role, 4 usn. */
    public synchronized String[] login(String username, String password) throws HostelException {
        String[] u = users.find("username", username == null ? "" : username.trim().toLowerCase());
        if (u == null || !hash(u[1], password == null ? "" : password).equals(u[2]))
            throw new HostelException("Invalid username or password");
        String name = "Warden";
        if (!u[4].isEmpty()) {
            String[] s = students.find("usn", u[4]);
            name = s == null ? u[0] : s[1];
        }
        return new String[] {u[3], name, u[4]};
    }

    public synchronized void changePassword(String username, String oldPass, String newPass) throws HostelException, IOException {
        String[] u = users.find("username", username.toLowerCase());
        if (u == null || !hash(u[1], oldPass).equals(u[2])) throw new HostelException("Old password is wrong");
        if (newPass == null || newPass.length() < 6) throw new HostelException("New password must have at least 6 characters");
        String salt = newSalt();
        users.set(u, "salt", salt);
        users.set(u, "hash", hash(salt, newPass));
    }

    private void addUserRow(String username, String password, String role, String usn) throws IOException {
        String salt = newSalt();
        users.insert(username.toLowerCase(), salt, hash(salt, password), role, usn);
    }

    private static String newSalt() {
        byte[] b = new byte[8];
        new SecureRandom().nextBytes(b);
        return hex(b);
    }

    private static String hash(String salt, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return hex(md.digest((salt + password).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    private static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format("%02x", x));
        return s.toString();
    }

    // ================================================================ validation helpers

    private static String req(String v, String label) throws HostelException {
        if (v == null || v.trim().isEmpty()) throw new HostelException(label + " is required");
        return v.trim();
    }

    private static int num(String v, String label, int lo, int hi) throws HostelException {
        try {
            int n = Integer.parseInt(req(v, label));
            if (n < lo || n > hi) throw new HostelException(label + " must be between " + lo + " and " + hi);
            return n;
        } catch (NumberFormatException e) { throw new HostelException(label + " must be a number"); }
    }

    private static String oneOf(String v, String label, String[] allowed) throws HostelException {
        for (String a : allowed) if (a.equalsIgnoreCase(v == null ? "" : v.trim())) return a;
        throw new HostelException(label + " must be one of " + Arrays.toString(allowed));
    }

    private static String phone(String v, String label) throws HostelException {
        v = req(v, label);
        if (!v.matches("\\d{10}")) throw new HostelException(label + " must be 10 digits");
        return v;
    }

    private String[] student(String usn) throws HostelException {
        String[] s = students.find("usn", req(usn, "USN").toUpperCase());
        if (s == null) throw new HostelException("No student with USN " + usn.trim().toUpperCase());
        return s;
    }

    private String[] room(String roomNo) throws HostelException {
        String[] r = rooms.find("roomNo", req(roomNo, "Room number").toUpperCase());
        if (r == null) throw new HostelException("No room " + roomNo.trim().toUpperCase());
        return r;
    }

    private int occupied(String roomNo) { return students.findAll("room", roomNo).size(); }

    private static String today() { return LocalDate.now().toString(); }

    // ================================================================ students

    public synchronized void addStudent(String usn, String name, String phone, String course, String year,
                                        String guardian, String guardianPhone) throws HostelException, IOException {
        usn = req(usn, "USN").toUpperCase();
        if (!usn.matches("[A-Z0-9]{5,15}")) throw new HostelException("USN must be 5-15 letters/digits");
        if (students.find("usn", usn) != null) throw new HostelException("Student " + usn + " already exists");
        name = req(name, "Name");
        phone = phone(phone, "Phone");
        course = req(course, "Course");
        int y = num(year, "Year", 1, 4);
        guardian = req(guardian, "Guardian name");
        guardianPhone = phone(guardianPhone, "Guardian phone");
        students.insert(usn, name, phone, course, String.valueOf(y), guardian, guardianPhone, "", "");
        addUserRow(usn, DEFAULT_STUDENT_PASSWORD, STUDENT, usn);
    }

    public synchronized void updateStudent(String usn, String name, String phone, String course, String year,
                                           String guardian, String guardianPhone) throws HostelException, IOException {
        String[] s = student(usn);
        students.set(s, "name", req(name, "Name"));
        students.set(s, "phone", phone(phone, "Phone"));
        students.set(s, "course", req(course, "Course"));
        students.set(s, "year", String.valueOf(num(year, "Year", 1, 4)));
        students.set(s, "guardian", req(guardian, "Guardian name"));
        students.set(s, "guardianPhone", phone(guardianPhone, "Guardian phone"));
    }

    public synchronized void deleteStudent(String usn) throws HostelException, IOException {
        String[] s = student(usn);
        if (feeBalance(s) > 0) throw new HostelException("Clear the pending dues of Rs. " + feeBalance(s) + " first");
        users.delete("username", s[0].toLowerCase());
        students.delete("usn", s[0]);
    }

    /** rows: usn, name, phone, course, year, guardian, guardianPhone, room */
    public synchronized List<String[]> listStudents(String filter) {
        String f = filter == null ? "" : filter.trim().toLowerCase();
        List<String[]> out = new ArrayList<>();
        for (String[] s : students.all()) {
            String hay = (s[0] + " " + s[1] + " " + s[3] + " " + s[7]).toLowerCase();
            if (f.isEmpty() || hay.contains(f)) out.add(Arrays.copyOfRange(s, 0, 8));
        }
        Collections.sort(out, (a, b) -> a[0].compareTo(b[0]));
        return out;
    }

    /** rows: key, value */
    public synchronized List<String[]> myProfile(String usn) throws HostelException {
        String[] s = student(usn);
        List<String[]> out = new ArrayList<>();
        out.add(new String[] {"USN", s[0]});
        out.add(new String[] {"Name", s[1]});
        out.add(new String[] {"Phone", s[2]});
        out.add(new String[] {"Course", s[3]});
        out.add(new String[] {"Year", s[4]});
        out.add(new String[] {"Guardian", s[5] + " (" + s[6] + ")"});
        if (s[7].isEmpty()) {
            out.add(new String[] {"Room", "Not allotted yet"});
        } else {
            String[] r = room(s[7]);
            out.add(new String[] {"Room", s[7] + " - " + r[2] + ", floor " + r[4]});
            out.add(new String[] {"Monthly fee", "Rs. " + r[3]});
            out.add(new String[] {"Allotted on", s[8]});
        }
        return out;
    }

    // ================================================================ rooms

    public synchronized void addRoom(String roomNo, String capacity, String type, String fee, String floor) throws HostelException, IOException {
        roomNo = req(roomNo, "Room number").toUpperCase();
        if (rooms.find("roomNo", roomNo) != null) throw new HostelException("Room " + roomNo + " already exists");
        int cap = num(capacity, "Capacity", 1, 6);
        type = oneOf(type, "Type", ROOM_TYPES);
        int f = num(fee, "Monthly fee", 0, 1000000);
        int fl = num(floor, "Floor", 0, 20);
        rooms.insert(roomNo, String.valueOf(cap), type, String.valueOf(f), String.valueOf(fl));
    }

    public synchronized void updateRoom(String roomNo, String capacity, String type, String fee, String floor) throws HostelException, IOException {
        String[] r = room(roomNo);
        int cap = num(capacity, "Capacity", 1, 6);
        if (cap < occupied(r[0])) throw new HostelException("Capacity cannot be less than the " + occupied(r[0]) + " students living there");
        rooms.set(r, "capacity", String.valueOf(cap));
        rooms.set(r, "type", oneOf(type, "Type", ROOM_TYPES));
        rooms.set(r, "fee", String.valueOf(num(fee, "Monthly fee", 0, 1000000)));
        rooms.set(r, "floor", String.valueOf(num(floor, "Floor", 0, 20)));
    }

    public synchronized void deleteRoom(String roomNo) throws HostelException, IOException {
        String[] r = room(roomNo);
        if (occupied(r[0]) > 0) throw new HostelException("Room " + r[0] + " still has students, vacate them first");
        rooms.delete("roomNo", r[0]);
    }

    /** rows: roomNo, type, capacity, occupied, fee, floor */
    public synchronized List<String[]> listRooms() {
        List<String[]> out = new ArrayList<>();
        for (String[] r : rooms.all())
            out.add(new String[] {r[0], r[2], r[1], String.valueOf(occupied(r[0])), r[3], r[4]});
        Collections.sort(out, (a, b) -> a[0].compareTo(b[0]));
        return out;
    }

    // ================================================================ allotment

    public synchronized void allot(String usn, String roomNo) throws HostelException, IOException {
        String[] s = student(usn);
        if (!s[7].isEmpty()) throw new HostelException(s[0] + " already has room " + s[7] + ", vacate first");
        String[] r = room(roomNo);
        if (occupied(r[0]) >= Integer.parseInt(r[1])) throw new HostelException("Room " + r[0] + " is full");
        students.set(s, "room", r[0]);
        students.set(s, "allotDate", today());
    }

    public synchronized void vacate(String usn) throws HostelException, IOException {
        String[] s = student(usn);
        if (s[7].isEmpty()) throw new HostelException(s[0] + " has no room");
        long due = feeBalance(s);
        if (due > 0) throw new HostelException("Clear the pending dues of Rs. " + due + " before vacating");
        students.set(s, "room", "");
        students.set(s, "allotDate", "");
    }

    /** rows: usn, name, room, allotDate */
    public synchronized List<String[]> listAllotments() {
        List<String[]> out = new ArrayList<>();
        for (String[] s : students.all()) if (!s[7].isEmpty()) out.add(new String[] {s[0], s[1], s[7], s[8]});
        Collections.sort(out, (a, b) -> a[2].compareTo(b[2]));
        return out;
    }

    // ================================================================ fees

    private long monthlyFee(String[] s) {
        if (s[7].isEmpty()) return 0;
        String[] r = rooms.find("roomNo", s[7]);
        return r == null ? 0 : Long.parseLong(r[3]);
    }

    private int monthsDue(String[] s) {
        if (s[8].isEmpty()) return 0;
        LocalDate a = LocalDate.parse(s[8]), n = LocalDate.now();
        return (n.getYear() - a.getYear()) * 12 + n.getMonthValue() - a.getMonthValue() + 1;
    }

    private long paid(String usn) {
        long sum = 0;
        for (String[] p : payments.findAll("usn", usn)) sum += Long.parseLong(p[3]);
        return sum;
    }

    private long feeBalance(String[] s) { return monthlyFee(s) * monthsDue(s) - paid(s[0]); }

    public synchronized String payFee(String usn, String month, String amount, String mode) throws HostelException, IOException {
        String[] s = student(usn);
        month = req(month, "Month");
        if (!month.matches("\\d{4}-(0[1-9]|1[0-2])")) throw new HostelException("Month must look like 2026-12");
        int amt = num(amount, "Amount", 1, 10000000);
        mode = oneOf(mode, "Payment mode", PAY_MODES);
        return payments.insertAuto(s[0], month, String.valueOf(amt), today(), mode);
    }

    /** rows: id, usn, name, month, amount, date, mode  (newest first). usn == null means everybody. */
    public synchronized List<String[]> listPayments(String usn) {
        List<String[]> out = new ArrayList<>();
        for (String[] p : payments.all()) {
            if (usn != null && !p[1].equals(usn)) continue;
            String[] s = students.find("usn", p[1]);
            out.add(new String[] {p[0], p[1], s == null ? "(left)" : s[1], p[2], p[3], p[4], p[5]});
        }
        Collections.sort(out, (a, b) -> Integer.parseInt(b[0]) - Integer.parseInt(a[0]));
        return out;
    }

    /** rows: key, value */
    public synchronized List<String[]> feeStatus(String usn) throws HostelException {
        String[] s = student(usn);
        long fee = monthlyFee(s);
        int months = monthsDue(s);
        long paid = paid(s[0]);
        long bal = fee * months - paid;
        List<String[]> out = new ArrayList<>();
        out.add(new String[] {"Student", s[0] + " - " + s[1]});
        out.add(new String[] {"Room", s[7].isEmpty() ? "Not allotted" : s[7]});
        out.add(new String[] {"Monthly fee", "Rs. " + fee});
        out.add(new String[] {"Months billed", String.valueOf(months)});
        out.add(new String[] {"Total billed", "Rs. " + fee * months});
        out.add(new String[] {"Total paid", "Rs. " + paid});
        out.add(new String[] {bal > 0 ? "Balance due" : "Advance / settled", "Rs. " + Math.abs(bal)});
        return out;
    }

    /** rows: usn, name, room, monthlyFee, monthsBilled, paid, balance  (only students who owe money) */
    public synchronized List<String[]> listDues() {
        List<String[]> out = new ArrayList<>();
        for (String[] s : students.all()) {
            long bal = feeBalance(s);
            if (bal > 0) out.add(new String[] {s[0], s[1], s[7], String.valueOf(monthlyFee(s)), String.valueOf(monthsDue(s)),
                    String.valueOf(paid(s[0])), String.valueOf(bal)});
        }
        Collections.sort(out, (a, b) -> a[0].compareTo(b[0]));
        return out;
    }

    // ================================================================ complaints

    public synchronized String addComplaint(String usn, String category, String description) throws HostelException, IOException {
        String[] s = student(usn);
        category = oneOf(category, "Category", COMPLAINT_CATEGORIES);
        description = req(description, "Description");
        if (description.length() > 300) throw new HostelException("Description is too long (max 300 characters)");
        return complaints.insertAuto(s[0], category, description, "OPEN", today(), "");
    }

    /** rows: id, usn, name, category, description, status, date, remark (newest first). usn == null means all. */
    public synchronized List<String[]> listComplaints(String usn) {
        List<String[]> out = new ArrayList<>();
        for (String[] c : complaints.all()) {
            if (usn != null && !c[1].equals(usn)) continue;
            String[] s = students.find("usn", c[1]);
            out.add(new String[] {c[0], c[1], s == null ? "(left)" : s[1], c[2], c[3], c[4], c[5], c[6]});
        }
        Collections.sort(out, (a, b) -> Integer.parseInt(b[0]) - Integer.parseInt(a[0]));
        return out;
    }

    public synchronized void updateComplaint(String id, String status, String remark) throws HostelException, IOException {
        String[] c = complaints.find("id", req(id, "Complaint id"));
        if (c == null) throw new HostelException("No complaint with id " + id);
        complaints.set(c, "status", oneOf(status, "Status", COMPLAINT_STATUS));
        complaints.set(c, "remark", remark == null ? "" : remark.trim());
    }

    // ================================================================ visitors

    public synchronized String addVisitor(String usn, String visitor, String relation, String purpose) throws HostelException, IOException {
        String[] s = student(usn);
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        return visitors.insertAuto(s[0], req(visitor, "Visitor name"), req(relation, "Relation"), req(purpose, "Purpose"), now, "");
    }

    public synchronized void visitorOut(String id) throws HostelException, IOException {
        String[] v = visitors.find("id", req(id, "Visitor id"));
        if (v == null) throw new HostelException("No visitor entry " + id);
        if (!v[6].isEmpty()) throw new HostelException("Visitor already marked out");
        visitors.set(v, "timeOut", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
    }

    /** rows: id, usn, studentName, visitor, relation, purpose, timeIn, timeOut (newest first) */
    public synchronized List<String[]> listVisitors() {
        List<String[]> out = new ArrayList<>();
        for (String[] v : visitors.all()) {
            String[] s = students.find("usn", v[1]);
            out.add(new String[] {v[0], v[1], s == null ? "(left)" : s[1], v[2], v[3], v[4], v[5], v[6]});
        }
        Collections.sort(out, (a, b) -> Integer.parseInt(b[0]) - Integer.parseInt(a[0]));
        return out;
    }

    // ================================================================ notices

    public synchronized String addNotice(String title, String body, String by) throws HostelException, IOException {
        return notices.insertAuto(req(title, "Title"), req(body, "Body"), today(), by);
    }

    public synchronized void deleteNotice(String id) throws HostelException, IOException {
        if (!notices.delete("id", req(id, "Notice id"))) throw new HostelException("No notice with id " + id);
    }

    /** rows: id, title, body, date, postedBy (newest first) */
    public synchronized List<String[]> listNotices() {
        List<String[]> out = notices.all();
        Collections.sort(out, (a, b) -> Integer.parseInt(b[0]) - Integer.parseInt(a[0]));
        return out;
    }

    // ================================================================ dashboard

    /** rows: label, value */
    public synchronized List<String[]> dashboard() {
        int beds = 0, occ = 0;
        for (String[] r : rooms.all()) { beds += Integer.parseInt(r[1]); occ += occupied(r[0]); }
        int open = 0;
        for (String[] c : complaints.all()) if (!c[4].equals("RESOLVED")) open++;
        long collected = 0;
        for (String[] p : payments.all()) collected += Long.parseLong(p[3]);
        long pending = 0;
        for (String[] s : students.all()) pending += Math.max(0, feeBalance(s));
        int inside = 0;
        for (String[] v : visitors.all()) if (v[6].isEmpty()) inside++;
        List<String[]> out = new ArrayList<>();
        out.add(new String[] {"Students", String.valueOf(students.size())});
        out.add(new String[] {"Rooms", String.valueOf(rooms.size())});
        out.add(new String[] {"Total beds", String.valueOf(beds)});
        out.add(new String[] {"Occupied beds", String.valueOf(occ)});
        out.add(new String[] {"Free beds", String.valueOf(beds - occ)});
        out.add(new String[] {"Open complaints", String.valueOf(open)});
        out.add(new String[] {"Fees collected", "Rs. " + collected});
        out.add(new String[] {"Fees pending", "Rs. " + pending});
        out.add(new String[] {"Visitors inside", String.valueOf(inside)});
        out.add(new String[] {"Notices", String.valueOf(notices.size())});
        return out;
    }
}
