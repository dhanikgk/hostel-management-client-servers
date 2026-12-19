import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * TCP SERVER PROGRAM - Hostel Management System
 *
 * The server owns all the data (HostelData). Clients (the Swing app or the console client) connect over
 * TCP, log in and then send one text command per line. The server answers every command with one
 * response (see Protocol.java).
 *
 * Socket steps (same as the lab sample, written in Java):
 *     1. create the socket   -> new ServerSocket()
 *     2. bind to a port      -> serverSocket.bind(new InetSocketAddress(port), backlog)
 *     3. listen              -> done by bind(); "backlog" is the length of the waiting queue
 *     4. accept a client     -> serverSocket.accept()   (blocks until a client connects)
 *     5. read / write        -> BufferedReader.readLine()  and  BufferedWriter.write()
 *     6. close               -> socket.close()
 * Every accepted client gets its OWN thread, so many clients can use the hostel system at the same time.
 *
 * Run:  java HostelServer [port] [dataFolder]        (default: 6000 data)
 */
public class HostelServer {

    private final int requestedPort;
    private final HostelData data;
    private ServerSocket serverSocket;
    private Thread acceptThread;
    private volatile boolean running;
    private final AtomicInteger clientNumber = new AtomicInteger();
    private final AtomicInteger requestCount = new AtomicInteger();
    private final SimpleDateFormat time = new SimpleDateFormat("HH:mm:ss");

    public volatile Consumer<String> logger = System.out::println;

    public HostelServer(int port, File dataDir) throws IOException {
        this.requestedPort = port;
        this.data = new HostelData(dataDir);
    }

    public int getPort() { return serverSocket.getLocalPort(); }
    public int getRequestCount() { return requestCount.get(); }

    private synchronized void log(String msg) {
        Consumer<String> l = logger;
        if (l != null) l.accept("[" + time.format(new Date()) + "] " + msg);
    }

    // ===================================================================== server socket steps

    public void start() throws IOException {
        // Step 1: create the TCP socket
        serverSocket = new ServerSocket();
        serverSocket.setReuseAddress(true);               // allows a quick restart on the same port

        // Step 2 + 3: bind to the port (0 = any free port) and start listening (queue of 50 waiting clients)
        serverSocket.bind(new InetSocketAddress(requestedPort), 50);
        running = true;
        log("HOSTEL SERVER waiting for the CLIENTS on TCP port " + getPort() + " ...");

        acceptThread = new Thread(this::acceptLoop, "hostel-accept");
        acceptThread.start();
    }

    /** Step 4: accept() in a loop. For every client start a new thread (ClientHandler). */
    private void acceptLoop() {
        while (running) {
            try {
                Socket client = serverSocket.accept();
                int no = clientNumber.incrementAndGet();
                log("client C" + no + " connected from " + client.getRemoteSocketAddress());
                Thread t = new Thread(new ClientHandler(client, no), "client-C" + no);
                t.setDaemon(true);
                t.start();
            } catch (IOException e) {
                if (running) log("accept failed: " + e.getMessage());
            }
        }
    }

    public void awaitTermination() throws InterruptedException { acceptThread.join(); }

    public void stop() {
        running = false;
        try { serverSocket.close(); } catch (IOException ignored) { }
    }

    // ===================================================================== one thread per client

    private class ClientHandler implements Runnable {
        private final Socket socket;
        private final String tag;
        private BufferedWriter out;
        // the "session": filled in after a successful LOGIN, lives as long as this TCP connection
        private String user, role = "", name = "", usn = "";

        ClientHandler(Socket socket, int no) {
            this.socket = socket;
            this.tag = "C" + no;
        }

        @Override public void run() {
            try (Socket s = socket;
                 BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8))) {
                out = new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8));
                s.setSoTimeout(5 * 60 * 1000);                 // close idle connections after 5 minutes

                String line;
                while ((line = in.readLine()) != null) {        // Step 5: read one request line
                    if (line.trim().isEmpty()) continue;
                    String[] f = Protocol.split(line);
                    String cmd = f[0].trim().toUpperCase();
                    requestCount.incrementAndGet();
                    log(tag + (user == null ? "" : " (" + user + ")") + " <- " + describe(cmd, f));
                    if (cmd.equals("QUIT")) { ok("Goodbye", Collections.<String[]>emptyList()); break; }
                    try {
                        dispatch(cmd, f);
                    } catch (HostelException e) {
                        err(e.getMessage());
                    } catch (IOException e) {
                        if (e instanceof SocketException) throw e;
                        err("Storage error: " + e.getMessage());
                    } catch (RuntimeException e) {
                        err("Internal server error");
                        log(tag + " internal error: " + e);
                    }
                }
            } catch (SocketTimeoutException e) {
                log(tag + " idle too long, closing");
            } catch (IOException e) {
                log(tag + " connection problem: " + e.getMessage());
            } finally {
                log(tag + " disconnected");                      // Step 6: the try-with-resources closed the socket
            }
        }

        // ------------------------------------------------------------- sending responses

        private void writeLine(String line) throws IOException { out.write(line); out.write('\n'); }

        private void ok(String message, List<String[]> rows) throws IOException {
            writeLine(Protocol.join("OK", String.valueOf(rows.size()), message));
            for (String[] r : rows) writeLine(Protocol.join(r));
            out.flush();
        }

        private void ok(String message) throws IOException { ok(message, Collections.<String[]>emptyList()); }

        private void err(String message) {
            try {
                writeLine(Protocol.join("ERR", message));
                out.flush();
            } catch (IOException ignored) { }
        }

        private String describe(String cmd, String[] f) {      // never print passwords in the log
            if (cmd.equals("LOGIN") && f.length > 1) return "LOGIN " + f[1] + " ****";
            if (cmd.equals("CHANGE_PASSWORD")) return "CHANGE_PASSWORD ****";
            return String.join("|", f);
        }

        // ------------------------------------------------------------- command handling

        private String a(String[] f, int i) { return i < f.length ? f[i] : ""; }

        private void needAdmin() throws HostelException {
            if (!HostelData.ADMIN.equals(role)) throw new HostelException("Only the warden (admin) can do this");
        }

        private void needStudent() throws HostelException {
            if (!HostelData.STUDENT.equals(role)) throw new HostelException("Only a student account can do this");
        }

        private void dispatch(String cmd, String[] f) throws HostelException, IOException {
            // commands that work before login
            if (cmd.equals("PING")) { ok("PONG"); return; }
            if (cmd.equals("LOGIN")) {
                String[] r = data.login(a(f, 1), a(f, 2));
                user = a(f, 1).trim().toLowerCase();
                role = r[0]; name = r[1]; usn = r[2];
                ok("Welcome " + name, Collections.singletonList(new String[] {role, name, usn}));
                return;
            }
            if (role.isEmpty()) throw new HostelException("Please LOGIN first");

            switch (cmd) {
                case "LOGOUT":
                    user = null; role = ""; name = ""; usn = "";
                    ok("Logged out");
                    break;
                case "CHANGE_PASSWORD":
                    data.changePassword(user, a(f, 1), a(f, 2));
                    ok("Password changed");
                    break;

                // ---- dashboard
                case "DASHBOARD":
                    needAdmin();
                    ok("", data.dashboard());
                    break;

                // ---- students
                case "STUDENT_ADD":
                    needAdmin();
                    data.addStudent(a(f, 1), a(f, 2), a(f, 3), a(f, 4), a(f, 5), a(f, 6), a(f, 7));
                    ok("Student added. Login: " + a(f, 1).trim().toUpperCase() + " / " + HostelData.DEFAULT_STUDENT_PASSWORD);
                    break;
                case "STUDENT_UPDATE":
                    needAdmin();
                    data.updateStudent(a(f, 1), a(f, 2), a(f, 3), a(f, 4), a(f, 5), a(f, 6), a(f, 7));
                    ok("Student updated");
                    break;
                case "STUDENT_DELETE":
                    needAdmin();
                    data.deleteStudent(a(f, 1));
                    ok("Student removed");
                    break;
                case "STUDENT_LIST":
                    needAdmin();
                    ok("", data.listStudents(a(f, 1)));
                    break;
                case "MYPROFILE":
                    needStudent();
                    ok("", data.myProfile(usn));
                    break;

                // ---- rooms and allotment
                case "ROOM_ADD":
                    needAdmin();
                    data.addRoom(a(f, 1), a(f, 2), a(f, 3), a(f, 4), a(f, 5));
                    ok("Room added");
                    break;
                case "ROOM_UPDATE":
                    needAdmin();
                    data.updateRoom(a(f, 1), a(f, 2), a(f, 3), a(f, 4), a(f, 5));
                    ok("Room updated");
                    break;
                case "ROOM_DELETE":
                    needAdmin();
                    data.deleteRoom(a(f, 1));
                    ok("Room deleted");
                    break;
                case "ROOM_LIST":
                    needAdmin();
                    ok("", data.listRooms());
                    break;
                case "ALLOT":
                    needAdmin();
                    data.allot(a(f, 1), a(f, 2));
                    ok("Room " + a(f, 2).trim().toUpperCase() + " allotted to " + a(f, 1).trim().toUpperCase());
                    break;
                case "VACATE":
                    needAdmin();
                    data.vacate(a(f, 1));
                    ok("Room vacated");
                    break;
                case "ALLOT_LIST":
                    needAdmin();
                    ok("", data.listAllotments());
                    break;

                // ---- fees
                case "FEE_PAY":
                    needAdmin();
                    ok("Payment recorded, receipt no. " + data.payFee(a(f, 1), a(f, 2), a(f, 3), a(f, 4)));
                    break;
                case "FEE_LIST":
                    if (HostelData.ADMIN.equals(role)) ok("", data.listPayments(a(f, 1).isEmpty() ? null : a(f, 1).toUpperCase()));
                    else ok("", data.listPayments(usn));
                    break;
                case "FEE_STATUS":
                    ok("", data.feeStatus(HostelData.ADMIN.equals(role) ? a(f, 1) : usn));
                    break;
                case "FEE_DUES":
                    needAdmin();
                    ok("", data.listDues());
                    break;

                // ---- complaints
                case "COMPLAINT_ADD":
                    needStudent();
                    ok("Complaint registered, id " + data.addComplaint(usn, a(f, 1), a(f, 2)));
                    break;
                case "COMPLAINT_LIST":
                    ok("", data.listComplaints(HostelData.ADMIN.equals(role) ? null : usn));
                    break;
                case "COMPLAINT_UPDATE":
                    needAdmin();
                    data.updateComplaint(a(f, 1), a(f, 2), a(f, 3));
                    ok("Complaint updated");
                    break;

                // ---- visitors
                case "VISITOR_ADD":
                    needAdmin();
                    ok("Visitor entry " + data.addVisitor(a(f, 1), a(f, 2), a(f, 3), a(f, 4)) + " saved");
                    break;
                case "VISITOR_OUT":
                    needAdmin();
                    data.visitorOut(a(f, 1));
                    ok("Visitor marked out");
                    break;
                case "VISITOR_LIST":
                    needAdmin();
                    ok("", data.listVisitors());
                    break;

                // ---- notices
                case "NOTICE_ADD":
                    needAdmin();
                    data.addNotice(a(f, 1), a(f, 2), name);
                    ok("Notice posted");
                    break;
                case "NOTICE_DELETE":
                    needAdmin();
                    data.deleteNotice(a(f, 1));
                    ok("Notice deleted");
                    break;
                case "NOTICE_LIST":
                    ok("", data.listNotices());
                    break;

                default:
                    throw new HostelException("Unknown command " + cmd);
            }
        }
    }

    // ===================================================================== command line

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : Protocol.DEFAULT_PORT;
        File dir = new File(args.length > 1 ? args[1] : "data");
        final HostelServer server = new HostelServer(port, dir);
        server.log("data folder: " + dir.getAbsolutePath());
        Runtime.getRuntime().addShutdownHook(new Thread(() ->
                server.log("server stopped, " + server.getRequestCount() + " requests handled")));
        server.start();
        server.awaitTermination();
    }
}
