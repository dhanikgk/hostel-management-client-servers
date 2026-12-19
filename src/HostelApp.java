import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

/**
 * HOSTEL MANAGEMENT SYSTEM - Swing client (login screen + warden / student screens).
 * The app has NO data of its own: every button sends a command to HostelServer over a TCP socket
 * (through HostelClient) and shows the answer.
 *
 * Run:  java HostelApp
 */
public class HostelApp {

    static final Color NAVY = new Color(0x1F3A5F), GREEN = new Color(0x2E7D32), RED = new Color(0xC62828),
            GREY = new Color(0x666666), PALE = new Color(0xF3F6FA);

    private JFrame frame;

    public static void main(String[] args) {
        try { UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel"); } catch (Exception ignored) { }
        SwingUtilities.invokeLater(() -> new HostelApp().show());
    }

    void show() {
        frame = new JFrame("Hostel Management System");
        frame.setSize(1180, 760);
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        showLogin();
        frame.setVisible(true);
    }

    void showLogin() {
        frame.setContentPane(new LoginPanel(client -> showMain(client)));
        frame.revalidate();
        frame.repaint();
    }

    void showMain(HostelClient client) {
        frame.setContentPane(new MainPanel(client, () -> { client.close(); showLogin(); }));
        frame.revalidate();
        frame.repaint();
    }

    // =============================================================================== small UI helpers

    static class Ui {
        static JTextField tf(String name, int cols) {
            JTextField t = new JTextField(cols);
            t.setName(name);
            return t;
        }

        static JButton btn(String text, String name, ActionListener a) {
            JButton b = new JButton(text);
            b.setName(name);
            b.addActionListener(a);
            return b;
        }

        static DefaultTableModel model(String... cols) {
            return new DefaultTableModel(cols, 0) {
                private static final long serialVersionUID = 1L;
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
        }

        static JTable table(String name, DefaultTableModel m) {
            JTable t = new JTable(m);
            t.setName(name);
            t.setRowHeight(24);
            t.setFillsViewportHeight(true);
            t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            return t;
        }

        static JScrollPane scroll(JTable t, String title) {
            JScrollPane sp = new JScrollPane(t);
            sp.setColumnHeaderView(t.getTableHeader());
            if (title != null) sp.setBorder(BorderFactory.createTitledBorder(title));
            return sp;
        }

        static void fill(DefaultTableModel m, List<String[]> rows) {
            m.setRowCount(0);
            for (String[] r : rows) m.addRow(r);
        }

        /** A form: pass label, component, label, component ... */
        static JPanel form(String title, Object... lc) {
            JPanel p = new JPanel(new GridBagLayout());
            p.setBorder(BorderFactory.createTitledBorder(title));
            GridBagConstraints g = new GridBagConstraints();
            g.insets = new Insets(3, 5, 3, 5);
            g.anchor = GridBagConstraints.WEST;
            g.fill = GridBagConstraints.HORIZONTAL;
            for (int i = 0; i < lc.length; i += 2) {
                g.gridx = 0; g.gridy = i / 2; g.weightx = 0;
                p.add(new JLabel((String) lc[i]), g);
                g.gridx = 1; g.weightx = 1;
                p.add((Component) lc[i + 1], g);
            }
            return p;
        }

        static JPanel buttons(JButton... bs) {
            JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
            for (JButton b : bs) p.add(b);
            return p;
        }

        static String selected(JTable t, int col) {
            int r = t.getSelectedRow();
            return r < 0 ? "" : String.valueOf(t.getValueAt(r, col));
        }

        static String usnOf(JComboBox<String> box) {
            Object o = box.getSelectedItem();
            if (o == null) return "";
            String s = o.toString();
            int i = s.indexOf(" - ");
            return i < 0 ? s : s.substring(0, i);
        }

        static boolean confirm(String message) {
            if (GraphicsEnvironment.isHeadless()) return true;
            return JOptionPane.showConfirmDialog(null, message, "Please confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
        }
    }

    // =============================================================================== login screen

    interface OnLogin { void loggedIn(HostelClient client); }

    static class LoginPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        final JTextField host = Ui.tf("host", 16), port = Ui.tf("port", 16), user = Ui.tf("user", 16);
        final JPasswordField pass = new JPasswordField(16);
        final JLabel status = new JLabel(" ");

        LoginPanel(OnLogin cb) {
            super(new GridBagLayout());
            setBackground(PALE);
            host.setText("localhost");
            port.setText(String.valueOf(Protocol.DEFAULT_PORT));
            pass.setName("pass");
            status.setName("status");

            JPanel card = new JPanel(new GridBagLayout());
            card.setBackground(Color.WHITE);
            card.setBorder(new CompoundBorder(new LineBorder(new Color(0xCFD8E3)), new EmptyBorder(24, 32, 24, 32)));
            GridBagConstraints g = new GridBagConstraints();
            g.gridx = 0; g.gridwidth = 2; g.insets = new Insets(2, 4, 2, 4); g.fill = GridBagConstraints.HORIZONTAL;

            JLabel title = new JLabel("Hostel Management System", SwingConstants.CENTER);
            title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
            title.setForeground(NAVY);
            JLabel sub = new JLabel("Client-server application using TCP sockets", SwingConstants.CENTER);
            sub.setForeground(GREY);
            g.gridy = 0; card.add(title, g);
            g.gridy = 1; g.insets = new Insets(0, 4, 16, 4); card.add(sub, g);

            g.gridwidth = 1; g.insets = new Insets(5, 4, 5, 4);
            String[] labels = {"Server host", "Server port", "Username", "Password"};
            JComponent[] fields = {host, port, user, pass};
            for (int i = 0; i < 4; i++) {
                g.gridy = 2 + i; g.gridx = 0; g.weightx = 0; card.add(new JLabel(labels[i]), g);
                g.gridx = 1; g.weightx = 1; card.add(fields[i], g);
            }
            JButton login = Ui.btn("Login", "login", e -> doLogin(cb));
            g.gridx = 0; g.gridy = 6; g.gridwidth = 2; g.insets = new Insets(14, 4, 4, 4); card.add(login, g);
            g.gridy = 7; g.insets = new Insets(4, 4, 4, 4); card.add(status, g);
            JLabel hint = new JLabel("<html><center>Warden: admin / admin123<br>Student: your USN / welcome123</center></html>", SwingConstants.CENTER);
            hint.setForeground(GREY);
            g.gridy = 8; card.add(hint, g);
            add(card);
            pass.addActionListener(e -> doLogin(cb));
            user.addActionListener(e -> pass.requestFocus());
        }

        void doLogin(OnLogin cb) {
            HostelClient c = new HostelClient();
            try {
                status.setForeground(GREY);
                status.setText("Connecting ...");
                c.connect(host.getText().trim(), Integer.parseInt(port.getText().trim()));    // TCP connect
                HostelClient.Response r = c.login(user.getText(), new String(pass.getPassword()));
                if (r.ok) { cb.loggedIn(c); return; }
                status.setForeground(RED);
                status.setText(r.message);
                c.close();
            } catch (NumberFormatException e) {
                status.setForeground(RED);
                status.setText("Port must be a number");
            } catch (IOException e) {
                status.setForeground(RED);
                status.setText("Cannot reach the server: " + e.getMessage());
                c.close();
            }
        }
    }

    // =============================================================================== main screen

    @SuppressWarnings("serial")
    static class MainPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        final HostelClient client;
        final JTabbedPane tabs = new JTabbedPane();
        final JLabel status = new JLabel(" ");
        final List<Tab> tabList = new ArrayList<>();

        abstract class Tab extends JPanel {
            private static final long serialVersionUID = 1L;
            Tab() { super(new BorderLayout(8, 8)); setBorder(new EmptyBorder(8, 8, 8, 8)); }
            abstract void refresh();
        }

        MainPanel(HostelClient c, Runnable onLogout) {
            super(new BorderLayout());
            this.client = c;
            boolean admin = "ADMIN".equals(c.role);

            JPanel head = new JPanel(new BorderLayout());
            head.setBackground(NAVY);
            head.setBorder(new EmptyBorder(10, 14, 10, 14));
            JLabel t = new JLabel("Hostel Management System");
            t.setForeground(Color.WHITE);
            t.setFont(t.getFont().deriveFont(Font.BOLD, 20f));
            JLabel who = new JLabel((admin ? "Warden: " : "Student: ") + c.name + (admin ? "" : "  (" + c.usn + ")") + "   ");
            who.setForeground(Color.WHITE);
            who.setName("who");
            JButton out = Ui.btn("Logout", "logout", e -> { c.request0("LOGOUT"); onLogout.run(); });
            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            right.setOpaque(false);
            right.add(who);
            right.add(out);
            head.add(t, BorderLayout.WEST);
            head.add(right, BorderLayout.EAST);
            add(head, BorderLayout.NORTH);

            if (admin) {
                addTab("Dashboard", new DashboardTab());
                addTab("Students", new StudentsTab());
                addTab("Rooms", new RoomsTab());
                addTab("Allotment", new AllotTab());
                addTab("Fees", new FeesTab());
                addTab("Complaints", new AdminComplaintsTab());
                addTab("Visitors", new VisitorsTab());
                addTab("Notices", new NoticesTab(true));
            } else {
                addTab("My Profile", new ProfileTab());
                addTab("My Fees", new MyFeesTab());
                addTab("Complaints", new StudentComplaintsTab());
                addTab("Notices", new NoticesTab(false));
            }
            addTab("Account", new AccountTab());
            tabs.addChangeListener(e -> { int i = tabs.getSelectedIndex(); if (i >= 0) tabList.get(i).refresh(); });
            add(tabs, BorderLayout.CENTER);

            status.setName("status");
            status.setBorder(new EmptyBorder(6, 12, 6, 12));
            add(status, BorderLayout.SOUTH);
            tabList.get(0).refresh();
        }

        private void addTab(String title, Tab tab) {
            tabs.addTab(title, tab);
            tabList.add(tab);
        }

        void say(boolean ok, String msg) {
            status.setForeground(ok ? GREEN : RED);
            status.setText(msg == null || msg.isEmpty() ? " " : msg);
        }

        /** Sends one command to the server. Returns the response, or null (error already shown). */
        HostelClient.Response call(String cmd, String... args) {
            try {
                HostelClient.Response r = client.request(cmd, args);
                if (!r.ok) { say(false, r.message); return null; }
                if (!r.message.isEmpty()) say(true, r.message);
                return r;
            } catch (IOException e) {
                say(false, "Connection problem: " + e.getMessage());
                return null;
            }
        }

        void loadStudents(JComboBox<String> box) {
            Object keep = box.getSelectedItem();
            box.removeAllItems();
            HostelClient.Response r = call("STUDENT_LIST", "");
            if (r == null) return;
            for (String[] s : r.rows) box.addItem(s[0] + " - " + s[1] + (s[7].isEmpty() ? "" : " (room " + s[7] + ")"));
            if (keep != null) box.setSelectedItem(keep);
        }

        // ---------------------------------------------------------------------------- dashboard

        class DashboardTab extends Tab {
            private static final long serialVersionUID = 1L;
            final JPanel grid = new JPanel(new GridLayout(2, 5, 12, 12));
            DashboardTab() {
                add(Ui.buttons(Ui.btn("Refresh", "refresh", e -> refresh())), BorderLayout.NORTH);
                grid.setBorder(new EmptyBorder(10, 4, 10, 4));
                add(grid, BorderLayout.CENTER);
            }
            @Override void refresh() {
                HostelClient.Response r = call("DASHBOARD");
                if (r == null) return;
                grid.removeAll();
                for (String[] row : r.rows) {
                    JPanel card = new JPanel(new GridLayout(2, 1));
                    card.setBackground(PALE);
                    card.setBorder(new CompoundBorder(new LineBorder(new Color(0xCFD8E3)), new EmptyBorder(14, 14, 14, 14)));
                    JLabel v = new JLabel(row[1]);
                    v.setFont(v.getFont().deriveFont(Font.BOLD, 24f));
                    v.setForeground(NAVY);
                    JLabel l = new JLabel(row[0]);
                    l.setForeground(GREY);
                    card.add(v);
                    card.add(l);
                    grid.add(card);
                }
                grid.revalidate();
                grid.repaint();
            }
        }

        // ---------------------------------------------------------------------------- students

        class StudentsTab extends Tab {
            private static final long serialVersionUID = 1L;
            final DefaultTableModel m = Ui.model("USN", "Name", "Phone", "Course", "Year", "Guardian", "Guardian phone", "Room");
            final JTable table = Ui.table("students.table", m);
            final JTextField search = Ui.tf("students.search", 18), usn = Ui.tf("students.usn", 14), name = Ui.tf("students.name", 14),
                    phone = Ui.tf("students.phone", 14), course = Ui.tf("students.course", 14), year = Ui.tf("students.year", 14),
                    guardian = Ui.tf("students.guardian", 14), gphone = Ui.tf("students.gphone", 14);

            StudentsTab() {
                JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
                top.add(new JLabel("Search"));
                top.add(search);
                top.add(Ui.btn("Search", "students.searchBtn", e -> refresh()));
                add(top, BorderLayout.NORTH);
                add(Ui.scroll(table, "Registered students"), BorderLayout.CENTER);
                JPanel right = new JPanel(new BorderLayout());
                right.add(Ui.form("Student details", "USN", usn, "Name", name, "Phone", phone, "Course", course, "Year (1-4)", year,
                        "Guardian", guardian, "Guardian phone", gphone), BorderLayout.NORTH);
                right.add(Ui.buttons(Ui.btn("Add", "students.add", e -> add()), Ui.btn("Update", "students.update", e -> update()),
                        Ui.btn("Delete", "students.delete", e -> delete()), Ui.btn("Clear", "students.clear", e -> clear())), BorderLayout.CENTER);
                JLabel note = new JLabel("<html>New students get the login<br>USN / welcome123</html>");
                note.setForeground(GREY);
                right.add(note, BorderLayout.SOUTH);
                right.setPreferredSize(new Dimension(340, 400));
                add(right, BorderLayout.EAST);
                table.getSelectionModel().addListSelectionListener(e -> {
                    int r = table.getSelectedRow();
                    if (r < 0) return;
                    JTextField[] f = {usn, name, phone, course, year, guardian, gphone};
                    for (int i = 0; i < f.length; i++) f[i].setText(String.valueOf(table.getValueAt(r, i)));
                });
            }
            void clear() { for (JTextField f : new JTextField[] {usn, name, phone, course, year, guardian, gphone}) f.setText(""); table.clearSelection(); }
            String[] values() { return new String[] {usn.getText(), name.getText(), phone.getText(), course.getText(), year.getText(), guardian.getText(), gphone.getText()}; }
            void add() { if (call("STUDENT_ADD", values()) != null) { clear(); refresh(); } }
            void update() { if (call("STUDENT_UPDATE", values()) != null) refresh(); }
            void delete() { if (usn.getText().trim().isEmpty() || !Ui.confirm("Remove student " + usn.getText() + "?")) return;
                if (call("STUDENT_DELETE", usn.getText()) != null) { clear(); refresh(); } }
            @Override void refresh() {
                HostelClient.Response r = call("STUDENT_LIST", search.getText());
                if (r != null) Ui.fill(m, r.rows);
            }
        }

        // ---------------------------------------------------------------------------- rooms

        class RoomsTab extends Tab {
            private static final long serialVersionUID = 1L;
            final DefaultTableModel m = Ui.model("Room", "Type", "Capacity", "Occupied", "Monthly fee (Rs.)", "Floor");
            final JTable table = Ui.table("rooms.table", m);
            final JTextField roomNo = Ui.tf("rooms.roomNo", 12), capacity = Ui.tf("rooms.capacity", 12), fee = Ui.tf("rooms.fee", 12), floor = Ui.tf("rooms.floor", 12);
            final JComboBox<String> type = new JComboBox<>(HostelData.ROOM_TYPES);

            RoomsTab() {
                type.setName("rooms.type");
                add(Ui.scroll(table, "Rooms"), BorderLayout.CENTER);
                JPanel right = new JPanel(new BorderLayout());
                right.add(Ui.form("Room details", "Room no.", roomNo, "Type", type, "Capacity (1-6)", capacity, "Monthly fee (Rs.)", fee, "Floor", floor), BorderLayout.NORTH);
                right.add(Ui.buttons(Ui.btn("Add", "rooms.add", e -> save("ROOM_ADD")), Ui.btn("Update", "rooms.update", e -> save("ROOM_UPDATE")),
                        Ui.btn("Delete", "rooms.delete", e -> delete()), Ui.btn("Clear", "rooms.clear", e -> clear())), BorderLayout.CENTER);
                right.setPreferredSize(new Dimension(340, 300));
                add(right, BorderLayout.EAST);
                table.getSelectionModel().addListSelectionListener(e -> {
                    int r = table.getSelectedRow();
                    if (r < 0) return;
                    roomNo.setText(String.valueOf(table.getValueAt(r, 0)));
                    type.setSelectedItem(String.valueOf(table.getValueAt(r, 1)));
                    capacity.setText(String.valueOf(table.getValueAt(r, 2)));
                    fee.setText(String.valueOf(table.getValueAt(r, 4)));
                    floor.setText(String.valueOf(table.getValueAt(r, 5)));
                });
            }
            void clear() { roomNo.setText(""); capacity.setText(""); fee.setText(""); floor.setText(""); table.clearSelection(); }
            void save(String cmd) { if (call(cmd, roomNo.getText(), capacity.getText(), String.valueOf(type.getSelectedItem()), fee.getText(), floor.getText()) != null) refresh(); }
            void delete() { if (roomNo.getText().trim().isEmpty() || !Ui.confirm("Delete room " + roomNo.getText() + "?")) return;
                if (call("ROOM_DELETE", roomNo.getText()) != null) { clear(); refresh(); } }
            @Override void refresh() {
                HostelClient.Response r = call("ROOM_LIST");
                if (r != null) Ui.fill(m, r.rows);
            }
        }

        // ---------------------------------------------------------------------------- allotment

        class AllotTab extends Tab {
            private static final long serialVersionUID = 1L;
            final DefaultTableModel m = Ui.model("USN", "Student", "Room", "Allotted on");
            final JTable table = Ui.table("allot.table", m);
            final JComboBox<String> studentBox = new JComboBox<>(), roomBox = new JComboBox<>();

            AllotTab() {
                studentBox.setName("allot.student");
                roomBox.setName("allot.room");
                JPanel top = Ui.form("Allot or vacate a room", "Student", studentBox, "Room (with free beds)", roomBox);
                JPanel box = new JPanel(new BorderLayout());
                box.add(top, BorderLayout.CENTER);
                box.add(Ui.buttons(Ui.btn("Allot room", "allot.allot", e -> allot()), Ui.btn("Vacate student's room", "allot.vacate", e -> vacate())), BorderLayout.SOUTH);
                add(box, BorderLayout.NORTH);
                add(Ui.scroll(table, "Current allotments"), BorderLayout.CENTER);
                table.getSelectionModel().addListSelectionListener(e -> {
                    String u = Ui.selected(table, 0);
                    for (int i = 0; i < studentBox.getItemCount(); i++)
                        if (studentBox.getItemAt(i).startsWith(u + " - ")) studentBox.setSelectedIndex(i);
                });
            }
            void allot() { if (call("ALLOT", Ui.usnOf(studentBox), roomNoOf()) != null) refresh(); }
            void vacate() { if (call("VACATE", Ui.usnOf(studentBox)) != null) refresh(); }
            String roomNoOf() { Object o = roomBox.getSelectedItem(); return o == null ? "" : o.toString().split(" - ")[0]; }
            @Override void refresh() {
                loadStudents(studentBox);
                roomBox.removeAllItems();
                HostelClient.Response rooms = call("ROOM_LIST");
                if (rooms != null) for (String[] r : rooms.rows) {
                    int free = Integer.parseInt(r[2]) - Integer.parseInt(r[3]);
                    if (free > 0) roomBox.addItem(r[0] + " - " + r[1] + ", " + free + " free");
                }
                HostelClient.Response a = call("ALLOT_LIST");
                if (a != null) Ui.fill(m, a.rows);
            }
        }

        // ---------------------------------------------------------------------------- fees

        class FeesTab extends Tab {
            private static final long serialVersionUID = 1L;
            final DefaultTableModel pm = Ui.model("Receipt", "USN", "Student", "Month", "Amount (Rs.)", "Date", "Mode");
            final DefaultTableModel dm = Ui.model("USN", "Student", "Room", "Monthly fee", "Months billed", "Paid", "Balance due (Rs.)");
            final JTable payTable = Ui.table("fees.payments", pm), dueTable = Ui.table("fees.dues", dm);
            final JComboBox<String> studentBox = new JComboBox<>();
            final JComboBox<String> mode = new JComboBox<>(HostelData.PAY_MODES);
            final JTextField month = Ui.tf("fees.month", 10), amount = Ui.tf("fees.amount", 10);
            final JLabel balance = new JLabel(" ");

            FeesTab() {
                studentBox.setName("fees.student");
                mode.setName("fees.mode");
                balance.setName("fees.balance");
                month.setText(LocalDate.now().toString().substring(0, 7));
                JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
                top.setBorder(BorderFactory.createTitledBorder("Record a payment"));
                top.add(new JLabel("Student")); top.add(studentBox);
                top.add(new JLabel("Month")); top.add(month);
                top.add(new JLabel("Amount")); top.add(amount);
                top.add(mode);
                top.add(Ui.btn("Record payment", "fees.pay", e -> pay()));
                top.add(Ui.btn("Check balance", "fees.check", e -> check()));
                JPanel north = new JPanel(new BorderLayout());
                north.add(top, BorderLayout.CENTER);
                north.add(balance, BorderLayout.SOUTH);
                add(north, BorderLayout.NORTH);
                JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, Ui.scroll(payTable, "All payments (latest first)"), Ui.scroll(dueTable, "Students with pending dues"));
                split.setResizeWeight(0.5);
                add(split, BorderLayout.CENTER);
            }
            void pay() { if (call("FEE_PAY", Ui.usnOf(studentBox), month.getText(), amount.getText(), String.valueOf(mode.getSelectedItem())) != null) { amount.setText(""); refresh(); check(); } }
            void check() {
                HostelClient.Response r = call("FEE_STATUS", Ui.usnOf(studentBox));
                if (r == null) return;
                StringBuilder sb = new StringBuilder("   ");
                for (String[] row : r.rows) sb.append(row[0]).append(": ").append(row[1]).append("     ");
                balance.setText(sb.toString());
            }
            @Override void refresh() {
                loadStudents(studentBox);
                HostelClient.Response p = call("FEE_LIST", "");
                if (p != null) Ui.fill(pm, p.rows);
                HostelClient.Response d = call("FEE_DUES");
                if (d != null) Ui.fill(dm, d.rows);
            }
        }

        // ---------------------------------------------------------------------------- complaints

        class AdminComplaintsTab extends Tab {
            private static final long serialVersionUID = 1L;
            final DefaultTableModel m = Ui.model("ID", "USN", "Student", "Category", "Description", "Status", "Date", "Remark");
            final JTable table = Ui.table("complaints.table", m);
            final JComboBox<String> status = new JComboBox<>(HostelData.COMPLAINT_STATUS);
            final JTextField remark = Ui.tf("complaints.remark", 28);

            AdminComplaintsTab() {
                status.setName("complaints.status");
                add(Ui.scroll(table, "Complaints (latest first)"), BorderLayout.CENTER);
                JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
                bottom.setBorder(BorderFactory.createTitledBorder("Update the selected complaint"));
                bottom.add(new JLabel("Status")); bottom.add(status);
                bottom.add(new JLabel("Remark")); bottom.add(remark);
                bottom.add(Ui.btn("Update", "complaints.update", e -> update()));
                add(bottom, BorderLayout.SOUTH);
            }
            void update() {
                String id = Ui.selected(table, 0);
                if (id.isEmpty()) { say(false, "Select a complaint first"); return; }
                if (call("COMPLAINT_UPDATE", id, String.valueOf(status.getSelectedItem()), remark.getText()) != null) refresh();
            }
            @Override void refresh() {
                HostelClient.Response r = call("COMPLAINT_LIST");
                if (r != null) Ui.fill(m, r.rows);
            }
        }

        class StudentComplaintsTab extends Tab {
            private static final long serialVersionUID = 1L;
            final DefaultTableModel m = Ui.model("ID", "Category", "Description", "Status", "Date", "Warden's remark");
            final JTable table = Ui.table("mycomplaints.table", m);
            final JComboBox<String> category = new JComboBox<>(HostelData.COMPLAINT_CATEGORIES);
            final JTextArea text = new JTextArea(3, 40);

            StudentComplaintsTab() {
                category.setName("mycomplaints.category");
                text.setName("mycomplaints.text");
                text.setLineWrap(true);
                JPanel form = new JPanel(new BorderLayout(6, 6));
                form.setBorder(BorderFactory.createTitledBorder("Raise a new complaint"));
                JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
                row.add(new JLabel("Category")); row.add(category);
                row.add(Ui.btn("Submit complaint", "mycomplaints.submit", e -> submit()));
                form.add(row, BorderLayout.NORTH);
                form.add(new JScrollPane(text), BorderLayout.CENTER);
                add(form, BorderLayout.NORTH);
                add(Ui.scroll(table, "My complaints"), BorderLayout.CENTER);
            }
            void submit() { if (call("COMPLAINT_ADD", String.valueOf(category.getSelectedItem()), text.getText()) != null) { text.setText(""); refresh(); } }
            @Override void refresh() {
                HostelClient.Response r = call("COMPLAINT_LIST");
                if (r == null) return;
                m.setRowCount(0);
                for (String[] c : r.rows) m.addRow(new Object[] {c[0], c[3], c[4], c[5], c[6], c[7]});
            }
        }

        // ---------------------------------------------------------------------------- visitors

        class VisitorsTab extends Tab {
            private static final long serialVersionUID = 1L;
            final DefaultTableModel m = Ui.model("ID", "USN", "Student", "Visitor", "Relation", "Purpose", "Time in", "Time out");
            final JTable table = Ui.table("visitors.table", m);
            final JComboBox<String> studentBox = new JComboBox<>();
            final JTextField visitor = Ui.tf("visitors.visitor", 16), relation = Ui.tf("visitors.relation", 12), purpose = Ui.tf("visitors.purpose", 18);

            VisitorsTab() {
                studentBox.setName("visitors.student");
                JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
                top.setBorder(BorderFactory.createTitledBorder("Visitor entry"));
                top.add(new JLabel("Visiting")); top.add(studentBox);
                top.add(new JLabel("Visitor")); top.add(visitor);
                top.add(new JLabel("Relation")); top.add(relation);
                top.add(new JLabel("Purpose")); top.add(purpose);
                top.add(Ui.btn("Add entry", "visitors.add", e -> addEntry()));
                top.add(Ui.btn("Mark selected as out", "visitors.out", e -> out()));
                add(top, BorderLayout.NORTH);
                add(Ui.scroll(table, "Visitor log (latest first)"), BorderLayout.CENTER);
            }
            void addEntry() { if (call("VISITOR_ADD", Ui.usnOf(studentBox), visitor.getText(), relation.getText(), purpose.getText()) != null) { visitor.setText(""); relation.setText(""); purpose.setText(""); refresh(); } }
            void out() {
                String id = Ui.selected(table, 0);
                if (id.isEmpty()) { say(false, "Select a visitor entry first"); return; }
                if (call("VISITOR_OUT", id) != null) refresh();
            }
            @Override void refresh() {
                loadStudents(studentBox);
                HostelClient.Response r = call("VISITOR_LIST");
                if (r != null) Ui.fill(m, r.rows);
            }
        }

        // ---------------------------------------------------------------------------- notices

        class NoticesTab extends Tab {
            private static final long serialVersionUID = 1L;
            final DefaultTableModel m = Ui.model("ID", "Title", "Notice", "Date", "Posted by");
            final JTable table = Ui.table("notices.table", m);
            final JTextField title = Ui.tf("notices.title", 30);
            final JTextArea body = new JTextArea(3, 40);

            NoticesTab(boolean canEdit) {
                body.setName("notices.body");
                body.setLineWrap(true);
                add(Ui.scroll(table, "Notice board (latest first)"), BorderLayout.CENTER);
                if (canEdit) {
                    JPanel form = new JPanel(new BorderLayout(6, 6));
                    form.setBorder(BorderFactory.createTitledBorder("Post a notice"));
                    JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
                    row.add(new JLabel("Title")); row.add(title);
                    row.add(Ui.btn("Post notice", "notices.post", e -> post()));
                    row.add(Ui.btn("Delete selected", "notices.delete", e -> delete()));
                    form.add(row, BorderLayout.NORTH);
                    form.add(new JScrollPane(body), BorderLayout.CENTER);
                    add(form, BorderLayout.SOUTH);
                }
            }
            void post() { if (call("NOTICE_ADD", title.getText(), body.getText()) != null) { title.setText(""); body.setText(""); refresh(); } }
            void delete() {
                String id = Ui.selected(table, 0);
                if (id.isEmpty()) { say(false, "Select a notice first"); return; }
                if (call("NOTICE_DELETE", id) != null) refresh();
            }
            @Override void refresh() {
                HostelClient.Response r = call("NOTICE_LIST");
                if (r != null) Ui.fill(m, r.rows);
            }
        }

        // ---------------------------------------------------------------------------- student-only tabs

        class ProfileTab extends Tab {
            private static final long serialVersionUID = 1L;
            final DefaultTableModel m = Ui.model("Detail", "Value");
            final JTable table = Ui.table("profile.table", m);
            ProfileTab() { add(Ui.scroll(table, "My profile and room"), BorderLayout.CENTER); }
            @Override void refresh() {
                HostelClient.Response r = call("MYPROFILE");
                if (r != null) Ui.fill(m, r.rows);
            }
        }

        class MyFeesTab extends Tab {
            private static final long serialVersionUID = 1L;
            final DefaultTableModel sm = Ui.model("Item", "Amount"), pm = Ui.model("Receipt", "USN", "Student", "Month", "Amount (Rs.)", "Date", "Mode");
            final JTable summary = Ui.table("myfees.summary", sm), payments = Ui.table("myfees.payments", pm);
            MyFeesTab() {
                JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, Ui.scroll(summary, "Fee summary"), Ui.scroll(payments, "My payments"));
                split.setResizeWeight(0.45);
                add(split, BorderLayout.CENTER);
            }
            @Override void refresh() {
                HostelClient.Response s = call("FEE_STATUS", "");
                if (s != null) Ui.fill(sm, s.rows);
                HostelClient.Response p = call("FEE_LIST", "");
                if (p != null) Ui.fill(pm, p.rows);
            }
        }

        // ---------------------------------------------------------------------------- account

        class AccountTab extends Tab {
            private static final long serialVersionUID = 1L;
            final JPasswordField oldP = new JPasswordField(16), newP = new JPasswordField(16), conf = new JPasswordField(16);
            AccountTab() {
                oldP.setName("account.old"); newP.setName("account.new"); conf.setName("account.confirm");
                JPanel p = new JPanel(new BorderLayout());
                p.add(Ui.form("Change password", "Old password", oldP, "New password (min 6)", newP, "Repeat new password", conf), BorderLayout.NORTH);
                p.add(Ui.buttons(Ui.btn("Change password", "account.change", e -> change())), BorderLayout.CENTER);
                JPanel wrap = new JPanel(new FlowLayout(FlowLayout.LEFT));
                p.setPreferredSize(new Dimension(420, 220));
                wrap.add(p);
                add(wrap, BorderLayout.CENTER);
            }
            void change() {
                String n = new String(newP.getPassword());
                if (!n.equals(new String(conf.getPassword()))) { say(false, "The two new passwords do not match"); return; }
                if (call("CHANGE_PASSWORD", new String(oldP.getPassword()), n) != null) { oldP.setText(""); newP.setText(""); conf.setText(""); }
            }
            @Override void refresh() { }
        }
    }
}
