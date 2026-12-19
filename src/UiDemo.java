import javax.swing.*;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.List;

/**
 * Drives the real Swing screens WITHOUT opening a window (headless): it types into the fields, clicks the
 * buttons and checks the results against a real server, then saves a picture of every screen.
 * Usage: java UiDemo [outputFolder]
 */
public class UiDemo {
    static int pass = 0, fail = 0;
    static File outDir;

    static void check(String what, boolean cond) {
        System.out.println((cond ? "[PASS] " : "[FAIL] ") + what);
        if (cond) pass++; else fail++;
    }

    static Component find(Container c, String name) {
        for (Component ch : c.getComponents()) {
            if (name.equals(ch.getName())) return ch;
            if (ch instanceof Container) { Component r = find((Container) ch, name); if (r != null) return r; }
        }
        return null;
    }

    static Component need(Container root, String name) {
        Component c = find(root, name);
        if (c == null) throw new IllegalStateException("component not found: " + name);
        return c;
    }

    static void type(Container root, String name, String text) { ((JTextComponent) need(root, name)).setText(text); }
    static void click(Container root, String name) { ((AbstractButton) need(root, name)).doClick(); }
    static String text(Container root, String name) { return ((JLabel) need(root, name)).getText(); }

    @SuppressWarnings("unchecked")
    static void pick(Container root, String name, String prefix) {
        JComboBox<String> b = (JComboBox<String>) need(root, name);
        for (int i = 0; i < b.getItemCount(); i++) if (b.getItemAt(i).startsWith(prefix)) { b.setSelectedIndex(i); return; }
        throw new IllegalStateException(prefix + " not in " + name);
    }

    static int rows(Container root, String tableName) { return ((JTable) need(root, tableName)).getRowCount(); }

    static void layoutTree(Component c) {
        if (c instanceof Container) {
            Container k = (Container) c;
            k.doLayout();
            for (Component ch : k.getComponents()) layoutTree(ch);
        }
    }

    static void snap(JComponent root, String file) throws Exception {
        root.setSize(1180, 760);
        layoutTree(root);
        layoutTree(root);
        BufferedImage im = new BufferedImage(root.getWidth(), root.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, im.getWidth(), im.getHeight());
        root.paint(g);
        g.dispose();
        javax.imageio.ImageIO.write(im, "png", new File(outDir, file));
        System.out.println("       saved " + file);
    }

    static void tab(HostelApp.MainPanel p, int i) { p.tabs.setSelectedIndex(i); }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        outDir = new File(args.length > 0 ? args[0] : "screenshots");
        outDir.mkdirs();
        try { UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel"); } catch (Exception ignored) { }

        File data = Files.createTempDirectory("hostel-ui").toFile();
        HostelServer server = new HostelServer(0, data);
        server.logger = null;
        server.start();
        final HostelClient[] got = new HostelClient[1];

        SwingUtilities.invokeAndWait(() -> { }); // make sure the Swing machinery is up
        // ------------------------------------------------------------------ login screen
        HostelApp.LoginPanel login = new HostelApp.LoginPanel(c -> got[0] = c);
        type(login, "port", String.valueOf(server.getPort()));
        type(login, "user", "admin");
        snap(login, "01_login.png");
        ((JPasswordField) need(login, "pass")).setText("wrong");
        click(login, "login");
        check("login with a wrong password shows an error", text(login, "status").contains("Invalid") && got[0] == null);
        snap(login, "02_login_error.png");
        ((JPasswordField) need(login, "pass")).setText("admin123");
        click(login, "login");
        check("login with the right password opens the app", got[0] != null && got[0].role.equals("ADMIN"));
        type(login, "port", "1");
        click(login, "login");
        check("unreachable server shows an error", text(login, "status").contains("Cannot reach"));

        // ------------------------------------------------------------------ warden screens
        HostelApp.MainPanel admin = new HostelApp.MainPanel(got[0], () -> { });

        tab(admin, 2);                                            // Rooms
        String[][] rooms = {{"A101", "Double", "2", "4500", "1"}, {"A102", "Single", "1", "6000", "1"}, {"B201", "Triple", "3", "3500", "2"}, {"B202", "Triple", "3", "3500", "2"}};
        for (String[] r : rooms) {
            type(admin, "rooms.roomNo", r[0]);
            ((JComboBox<?>) need(admin, "rooms.type")).setSelectedItem(r[1]);
            type(admin, "rooms.capacity", r[2]); type(admin, "rooms.fee", r[3]); type(admin, "rooms.floor", r[4]);
            click(admin, "rooms.add");
        }
        check("4 rooms added through the UI", rows(admin, "rooms.table") == 4);
        type(admin, "rooms.roomNo", "A101"); type(admin, "rooms.capacity", "9");
        click(admin, "rooms.add");
        check("invalid room shows the server's error", text(admin, "status").contains("already exists") || text(admin, "status").contains("between"));

        tab(admin, 1);                                            // Students
        String[][] st = {
            {"1BG24CS044", "Dhanik GK K", "9876543210", "CSE", "2", "Kumar", "9123456780"},
            {"1BG24CS045", "Asha Rao", "9876500001", "CSE", "2", "Raj Rao", "9123400001"},
            {"1BG24EC010", "Bala Subramani", "9876500002", "ECE", "1", "Sam", "9123400002"},
            {"1BG24ME021", "Chitra Devi", "9876500003", "Mechanical", "3", "Ravi", "9123400003"},
            {"1BG24IS007", "Imran Khan", "9876500004", "ISE", "2", "Salim", "9123400004"}};
        String[] sf = {"usn", "name", "phone", "course", "year", "guardian", "gphone"};
        for (String[] s : st) { for (int i = 0; i < 7; i++) type(admin, "students." + sf[i], s[i]); click(admin, "students.add"); }
        check("5 students added through the UI", rows(admin, "students.table") == 5);
        type(admin, "students.search", "cse");
        click(admin, "students.searchBtn");
        check("search filters the table", rows(admin, "students.table") == 2);
        type(admin, "students.search", "");
        click(admin, "students.searchBtn");

        tab(admin, 3);                                            // Allotment
        String[][] al = {{"1BG24CS044", "A101"}, {"1BG24CS045", "A101"}, {"1BG24EC010", "A102"}, {"1BG24ME021", "B201"}};
        for (String[] a : al) { pick(admin, "allot.student", a[0]); pick(admin, "allot.room", a[1]); click(admin, "allot.allot"); }
        check("4 students allotted rooms", rows(admin, "allot.table") == 4);
        pick(admin, "allot.student", "1BG24IS007");
        click(admin, "allot.vacate");
        check("vacating a student with no room is refused", text(admin, "status").contains("has no room"));
        pick(admin, "allot.student", "1BG24CS044");
        pick(admin, "allot.room", "B201");
        click(admin, "allot.allot");
        check("double allotment is refused", text(admin, "status").contains("already has room"));
        snap(admin, "06_allotment.png");
        tab(admin, 1);
        snap(admin, "04_students.png");
        tab(admin, 2);
        snap(admin, "05_rooms.png");

        tab(admin, 4);                                            // Fees
        pick(admin, "fees.student", "1BG24CS044"); type(admin, "fees.amount", "4500"); ((JComboBox<?>) need(admin, "fees.mode")).setSelectedItem("UPI"); click(admin, "fees.pay");
        pick(admin, "fees.student", "1BG24EC010"); type(admin, "fees.amount", "3000"); ((JComboBox<?>) need(admin, "fees.mode")).setSelectedItem("Cash"); click(admin, "fees.pay");
        check("payments recorded", rows(admin, "fees.payments") == 2);
        check("dues table lists the students who still owe money", rows(admin, "fees.dues") == 3);
        check("balance label shows the status", text(admin, "fees.balance").contains("Balance due"));
        snap(admin, "07_fees.png");

        // ------------------------------------------------------------------ a student uses the app
        HostelClient sc = new HostelClient();
        sc.connect("127.0.0.1", server.getPort());
        check("student can log in with USN / welcome123", sc.login("1BG24CS044", "welcome123").ok);
        HostelApp.MainPanel student = new HostelApp.MainPanel(sc, () -> { });
        check("student sees the student tabs", student.tabs.getTabCount() == 5);
        snap(student, "11_student_profile.png");
        tab(student, 2);
        ((JComboBox<?>) need(student, "mycomplaints.category")).setSelectedItem("Electrical");
        type(student, "mycomplaints.text", "Ceiling fan in room A101 is making a loud noise.");
        click(student, "mycomplaints.submit");
        ((JComboBox<?>) need(student, "mycomplaints.category")).setSelectedItem("Internet");
        type(student, "mycomplaints.text", "Wi-Fi is very slow on the first floor in the evenings.");
        click(student, "mycomplaints.submit");
        check("student raised 2 complaints", rows(student, "mycomplaints.table") == 2);
        snap(student, "13_student_complaints.png");

        tab(admin, 5);                                            // Complaints (warden)
        check("warden sees the complaints", rows(admin, "complaints.table") == 2);
        ((JTable) need(admin, "complaints.table")).setRowSelectionInterval(1, 1);
        ((JComboBox<?>) need(admin, "complaints.status")).setSelectedItem("IN_PROGRESS");
        type(admin, "complaints.remark", "Electrician will visit tomorrow");
        click(admin, "complaints.update");
        snap(admin, "08_complaints_admin.png");

        tab(admin, 6);                                            // Visitors
        pick(admin, "visitors.student", "1BG24CS044"); type(admin, "visitors.visitor", "Mr. Kumar"); type(admin, "visitors.relation", "Father"); type(admin, "visitors.purpose", "Weekend visit");
        click(admin, "visitors.add");
        pick(admin, "visitors.student", "1BG24CS045"); type(admin, "visitors.visitor", "Mrs. Rao"); type(admin, "visitors.relation", "Mother"); type(admin, "visitors.purpose", "Brought documents");
        click(admin, "visitors.add");
        ((JTable) need(admin, "visitors.table")).setRowSelectionInterval(1, 1);
        click(admin, "visitors.out");
        check("2 visitor entries, one marked out", rows(admin, "visitors.table") == 2 && !String.valueOf(((JTable) need(admin, "visitors.table")).getValueAt(1, 7)).isEmpty());
        snap(admin, "09_visitors.png");

        tab(admin, 7);                                            // Notices
        type(admin, "notices.title", "Water supply"); type(admin, "notices.body", "Water will be cut on Sunday from 10 am to 2 pm. Please store water in advance.");
        click(admin, "notices.post");
        type(admin, "notices.title", "Mess timings"); type(admin, "notices.body", "Dinner is served from 7:30 pm to 9:00 pm on all days.");
        click(admin, "notices.post");
        check("2 notices posted", rows(admin, "notices.table") == 2);
        snap(admin, "10_notices.png");

        tab(student, 3);
        check("student sees the notices", rows(student, "notices.table") == 2);
        snap(student, "14_student_notices.png");
        tab(student, 1);
        check("student sees own payment", rows(student, "myfees.payments") == 1);
        snap(student, "12_student_fees.png");
        tab(student, 0);
        check("student profile shows the allotted room", rows(student, "profile.table") >= 8);

        tab(admin, 0);                                            // Dashboard (last, shows all the numbers)
        snap(admin, "03_dashboard.png");
        tab(student, 4);
        type(student, "account.old", "welcome123");
        ((JPasswordField) need(student, "account.old")).setText("welcome123");
        ((JPasswordField) need(student, "account.new")).setText("secret99");
        ((JPasswordField) need(student, "account.confirm")).setText("different");
        click(student, "account.change");
        check("mismatching passwords are refused", text(student, "status").contains("do not match"));
        ((JPasswordField) need(student, "account.confirm")).setText("secret99");
        click(student, "account.change");
        check("password change works", text(student, "status").contains("Password changed"));
        snap(student, "15_account.png");

        sc.close();
        got[0].close();
        server.stop();
        System.out.println("RESULT: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL UI CHECKS PASSED");
        System.exit(fail == 0 ? 0 : 1);
    }
}
