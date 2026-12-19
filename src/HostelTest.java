import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Integration test: starts a real server on a free port and talks to it through real TCP sockets. */
public class HostelTest {
    static int pass = 0, fail = 0;

    static void check(String what, boolean cond) {
        System.out.println((cond ? "[PASS] " : "[FAIL] ") + what);
        if (cond) pass++; else fail++;
    }

    static HostelClient connect(int port) throws IOException {
        HostelClient c = new HostelClient();
        c.connect("127.0.0.1", port);
        return c;
    }

    static HostelClient login(int port, String u, String p) throws IOException {
        HostelClient c = connect(port);
        HostelClient.Response r = c.login(u, p);
        if (!r.ok) throw new IOException("login failed for " + u + ": " + r.message);
        return c;
    }

    static boolean ok(HostelClient c, String cmd, String... args) throws IOException { return c.request(cmd, args).ok; }
    static boolean err(HostelClient c, String cmd, String... args) throws IOException { return !c.request(cmd, args).ok; }
    static String msg(HostelClient c, String cmd, String... args) throws IOException { return c.request(cmd, args).message; }

    static String row(HostelClient c, int index, String cmd, String... args) throws IOException {
        HostelClient.Response r = c.request(cmd, args);
        return r.rows.size() > index ? String.join("|", r.rows.get(index)) : "";
    }

    public static void main(String[] a) throws Exception {
        File dir = Files.createTempDirectory("hostel-test").toFile();
        HostelServer server = new HostelServer(0, dir);
        server.logger = null;
        server.start();
        int port = server.getPort();
        System.out.println("test server on port " + port + ", data in " + dir);

        // ---------------------------------------------------------------- login
        HostelClient anon = connect(port);
        check("PING works before login", ok(anon, "PING"));
        check("commands need login first", err(anon, "STUDENT_LIST"));
        check("wrong password is rejected", !anon.login("admin", "nope").ok);
        check("unknown user is rejected", !anon.login("ghost", "x").ok);
        check("admin login works", anon.login("admin", "admin123").ok && anon.role.equals("ADMIN"));
        HostelClient admin = anon;

        // ---------------------------------------------------------------- rooms
        check("add room A101", ok(admin, "ROOM_ADD", "A101", "2", "Double", "4000", "1"));
        check("add room A102", ok(admin, "ROOM_ADD", "a102", "1", "Single", "6000", "1"));
        check("duplicate room rejected", err(admin, "ROOM_ADD", "A101", "2", "Double", "4000", "1"));
        check("bad room type rejected", err(admin, "ROOM_ADD", "B1", "2", "Palace", "4000", "1"));
        check("bad capacity rejected", err(admin, "ROOM_ADD", "B1", "9", "Double", "4000", "1"));
        check("room list has 2 rooms", admin.request("ROOM_LIST").rows.size() == 2);
        check("update room fee", ok(admin, "ROOM_UPDATE", "A101", "2", "Double", "4500", "1"));
        check("room list shows new fee", row(admin, 0, "ROOM_LIST").equals("A101|Double|2|0|4500|1"));

        // ---------------------------------------------------------------- students
        check("add student 1", ok(admin, "STUDENT_ADD", "1bg24cs044", "Dhanik GK K", "9876543210", "CSE", "2", "Kumar", "9123456780"));
        check("add student 2", ok(admin, "STUDENT_ADD", "1BG24CS045", "Asha R", "9876500001", "CSE", "2", "Raj", "9123400001"));
        check("add student 3", ok(admin, "STUDENT_ADD", "1BG24EC010", "Bala S", "9876500002", "ECE", "1", "Sam", "9123400002"));
        check("duplicate USN rejected", err(admin, "STUDENT_ADD", "1BG24CS044", "X", "9876543210", "CSE", "2", "K", "9123456780"));
        check("bad phone rejected", err(admin, "STUDENT_ADD", "1BG24CS099", "X", "123", "CSE", "2", "K", "9123456780"));
        check("bad year rejected", err(admin, "STUDENT_ADD", "1BG24CS099", "X", "9876543210", "CSE", "7", "K", "9123456780"));
        check("student list has 3", admin.request("STUDENT_LIST").rows.size() == 3);
        check("search by name", admin.request("STUDENT_LIST", "asha").rows.size() == 1);
        check("search by course", admin.request("STUDENT_LIST", "ECE").rows.size() == 1);
        check("update student", ok(admin, "STUDENT_UPDATE", "1BG24CS045", "Asha Rao", "9876500001", "CSE", "3", "Raj", "9123400001"));
        check("updated name visible", row(admin, 1, "STUDENT_LIST").contains("Asha Rao"));

        // ---------------------------------------------------------------- allotment
        check("allot student 1 to A101", ok(admin, "ALLOT", "1BG24CS044", "A101"));
        check("allot student 2 to A101", ok(admin, "ALLOT", "1BG24CS045", "A101"));
        check("full room rejected", err(admin, "ALLOT", "1BG24EC010", "A101"));
        check("unknown room rejected", err(admin, "ALLOT", "1BG24EC010", "Z999"));
        check("allot student 3 to A102", ok(admin, "ALLOT", "1BG24EC010", "A102"));
        check("double allotment rejected", err(admin, "ALLOT", "1BG24CS044", "A102"));
        check("allotment list has 3", admin.request("ALLOT_LIST").rows.size() == 3);
        check("occupancy shown in room list", row(admin, 0, "ROOM_LIST").startsWith("A101|Double|2|2|"));
        check("capacity below occupancy rejected", err(admin, "ROOM_UPDATE", "A101", "1", "Double", "4500", "1"));
        check("occupied room cannot be deleted", err(admin, "ROOM_DELETE", "A101"));

        // ---------------------------------------------------------------- fees
        check("fee status: 1 month billed", row(admin, 4, "FEE_STATUS", "1BG24CS044").equals("Total billed|Rs. 4500"));
        check("dues list has all 3", admin.request("FEE_DUES").rows.size() == 3);
        check("vacate with dues rejected", err(admin, "VACATE", "1BG24CS045"));
        check("delete with dues rejected", err(admin, "STUDENT_DELETE", "1BG24CS045"));
        check("pay fee", ok(admin, "FEE_PAY", "1BG24CS044", java.time.LocalDate.now().toString().substring(0, 7), "4500", "UPI"));
        check("bad month rejected", err(admin, "FEE_PAY", "1BG24CS044", "2026-13", "100", "Cash"));
        check("bad amount rejected", err(admin, "FEE_PAY", "1BG24CS044", "2026-12", "-5", "Cash"));
        check("bad pay mode rejected", err(admin, "FEE_PAY", "1BG24CS044", "2026-12", "100", "Gold"));
        check("balance settled after payment", row(admin, 6, "FEE_STATUS", "1BG24CS044").startsWith("Advance / settled|Rs. 0"));
        check("dues list now has 2", admin.request("FEE_DUES").rows.size() == 2);
        check("payment list has 1", admin.request("FEE_LIST").rows.size() == 1);
        check("pay S2 then vacate", ok(admin, "FEE_PAY", "1BG24CS045", java.time.LocalDate.now().toString().substring(0, 7), "4500", "Cash")
                && ok(admin, "VACATE", "1BG24CS045"));
        check("vacating again rejected", err(admin, "VACATE", "1BG24CS045"));

        // ---------------------------------------------------------------- student login and permissions
        HostelClient st = login(port, "1BG24CS044", "welcome123");
        check("student role", st.role.equals("STUDENT") && st.name.equals("Dhanik GK K"));
        check("student sees own profile", row(st, 1, "MYPROFILE").equals("Name|Dhanik GK K"));
        check("student cannot list students", err(st, "STUDENT_LIST"));
        check("student cannot add rooms", err(st, "ROOM_ADD", "C1", "1", "Single", "1", "1"));
        check("student cannot pay fees", err(st, "FEE_PAY", "1BG24CS044", "2026-12", "10", "Cash"));
        check("student cannot see dashboard", err(st, "DASHBOARD"));
        check("student sees own fee status", st.request("FEE_STATUS", "1BG24EC010").rows.get(0)[1].startsWith("1BG24CS044"));
        check("student sees only own payments", st.request("FEE_LIST").rows.size() == 1);

        // ---------------------------------------------------------------- complaints
        check("student raises complaint", ok(st, "COMPLAINT_ADD", "Electrical", "Fan not working in A101"));
        check("bad category rejected", err(st, "COMPLAINT_ADD", "Magic", "x"));
        check("empty description rejected", err(st, "COMPLAINT_ADD", "Plumbing", " "));
        check("admin cannot raise complaint", err(admin, "COMPLAINT_ADD", "Electrical", "x"));
        check("admin sees the complaint", admin.request("COMPLAINT_LIST").rows.size() == 1);
        check("admin updates complaint", ok(admin, "COMPLAINT_UPDATE", "1", "IN_PROGRESS", "Electrician called"));
        check("bad status rejected", err(admin, "COMPLAINT_UPDATE", "1", "DONE", ""));
        check("student sees the new status", st.request("COMPLAINT_LIST").rows.get(0)[5].equals("IN_PROGRESS"));
        check("student cannot update complaints", err(st, "COMPLAINT_UPDATE", "1", "RESOLVED", ""));

        // ---------------------------------------------------------------- visitors
        check("add visitor", ok(admin, "VISITOR_ADD", "1BG24CS044", "Mr. Kumar", "Father", "Meeting"));
        check("visitor is inside", admin.request("VISITOR_LIST").rows.get(0)[7].isEmpty());
        check("visitor out", ok(admin, "VISITOR_OUT", "1"));
        check("visitor out twice rejected", err(admin, "VISITOR_OUT", "1"));
        check("student cannot see visitors", err(st, "VISITOR_LIST"));

        // ---------------------------------------------------------------- notices (and escaping)
        String tricky = "Water cut | 10 am to 2 pm\nPlease store water.";
        check("post notice with | and new line", ok(admin, "NOTICE_ADD", "Water supply", tricky));
        check("student reads the notice unchanged", st.request("NOTICE_LIST").rows.get(0)[2].equals(tricky));
        check("student cannot post notices", err(st, "NOTICE_ADD", "x", "y"));
        check("delete notice", ok(admin, "NOTICE_DELETE", "1"));
        check("deleting again rejected", err(admin, "NOTICE_DELETE", "1"));

        // ---------------------------------------------------------------- dashboard
        List<String[]> dash = admin.request("DASHBOARD").rows;
        Map<String, String> d = new HashMap<>();
        for (String[] r : dash) d.put(r[0], r[1]);
        check("dashboard students = 3", d.get("Students").equals("3"));
        check("dashboard beds: 3 total, 2 occupied", d.get("Total beds").equals("3") && d.get("Occupied beds").equals("2"));
        check("dashboard open complaints = 1", d.get("Open complaints").equals("1"));
        check("dashboard fees collected = 9000", d.get("Fees collected").equals("Rs. 9000"));

        // ---------------------------------------------------------------- passwords
        check("short new password rejected", err(st, "CHANGE_PASSWORD", "welcome123", "abc"));
        check("wrong old password rejected", err(st, "CHANGE_PASSWORD", "wrong", "newpass1"));
        check("password changed", ok(st, "CHANGE_PASSWORD", "welcome123", "newpass1"));
        check("old password no longer works", !connectAndLogin(port, "1BG24CS044", "welcome123"));
        check("new password works", connectAndLogin(port, "1BG24CS044", "newpass1"));
        check("logout then command is rejected", ok(st, "LOGOUT") && err(st, "MYPROFILE"));
        check("unknown command rejected", err(admin, "FLY_TO_MOON"));

        // ---------------------------------------------------------------- many clients at the same time
        final int clients = 8, each = 25;
        ExecutorService pool = Executors.newFixedThreadPool(clients);
        final AtomicInteger failures = new AtomicInteger();
        List<Future<?>> fs = new ArrayList<>();
        for (int i = 0; i < clients; i++) {
            final int n = i;
            fs.add(pool.submit(() -> {
                try (HostelClient c = login(port, "admin", "admin123")) {
                    for (int k = 0; k < each; k++) {
                        if (!c.request("NOTICE_ADD", "Load " + n + "-" + k, "body").ok) failures.incrementAndGet();
                        if (!c.request("DASHBOARD").ok) failures.incrementAndGet();
                    }
                } catch (IOException e) { failures.incrementAndGet(); }
            }));
        }
        for (Future<?> f : fs) f.get();
        pool.shutdown();
        Set<String> ids = new HashSet<>();
        for (String[] r : admin.request("NOTICE_LIST").rows) ids.add(r[0]);
        check("8 clients x 25 notices, no errors", failures.get() == 0);
        check("all " + clients * each + " notices stored with unique ids", ids.size() == clients * each);

        // ---------------------------------------------------------------- delete + persistence
        check("delete student after clearing dues", ok(admin, "STUDENT_DELETE", "1BG24CS045"));
        check("deleted student cannot log in", !connectAndLogin(port, "1BG24CS045", "welcome123"));
        admin.close();
        st.close();
        server.stop();
        Thread.sleep(300);

        HostelServer again = new HostelServer(0, dir);                 // restart on the same data folder
        again.logger = null;
        again.start();
        int port2 = again.getPort();
        check("data survives a server restart (login)", connectAndLogin(port2, "1BG24CS044", "newpass1"));
        HostelClient admin2 = login(port2, "admin", "admin123");
        check("data survives a restart (students)", admin2.request("STUDENT_LIST").rows.size() == 2);
        check("data survives a restart (rooms)", admin2.request("ROOM_LIST").rows.size() == 2);
        check("data survives a restart (payments)", admin2.request("FEE_LIST").rows.size() == 2);
        admin2.close();
        again.stop();

        System.out.println("RESULT: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL TESTS PASSED");
        System.exit(fail == 0 ? 0 : 1);
    }

    static boolean connectAndLogin(int port, String u, String p) throws IOException {
        try (HostelClient c = connect(port)) { return c.login(u, p).ok; }
    }
}
