import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * TCP CLIENT LIBRARY - used by the Swing app (HostelApp), the console client and the tests.
 *
 * Socket steps (client side):
 *     1. create the socket  -> new Socket()
 *     2. connect to server  -> socket.connect(new InetSocketAddress(host, port), timeout)
 *     3. write a request    -> BufferedWriter.write(line)   (one line, ends with \n)
 *     4. read the response  -> BufferedReader.readLine()    (header line + N record lines)
 *     5. close              -> socket.close()
 */
public class HostelClient implements Closeable {

    /** One answer from the server. */
    public static class Response {
        public final boolean ok;
        public final String message;
        public final List<String[]> rows;
        Response(boolean ok, String message, List<String[]> rows) { this.ok = ok; this.message = message; this.rows = rows; }
    }

    private Socket socket;
    private BufferedReader in;
    private BufferedWriter out;
    public String role = "", name = "", usn = "", user = "";

    public boolean isConnected() { return socket != null && socket.isConnected() && !socket.isClosed(); }

    public void connect(String host, int port) throws IOException {
        socket = new Socket();                                                   // Step 1
        socket.connect(new InetSocketAddress(host, port), 4000);                 // Step 2 (4 s connect timeout)
        socket.setSoTimeout(15000);                                              // wait at most 15 s for a reply
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
    }

    /** Sends one request and waits for the response. */
    public synchronized Response request(String command, String... args) throws IOException {
        String[] parts = new String[args.length + 1];
        parts[0] = command;
        System.arraycopy(args, 0, parts, 1, args.length);
        return requestRaw(Protocol.join(parts));
    }

    /** Sends an already formatted protocol line (used by the console client). */
    public synchronized Response requestRaw(String line) throws IOException {
        out.write(line);                                                         // Step 3
        out.write('\n');
        out.flush();
        String header = in.readLine();                                           // Step 4
        if (header == null) throw new IOException("Server closed the connection");
        String[] h = Protocol.split(header);
        if (h[0].equals("ERR")) return new Response(false, h.length > 1 ? h[1] : "error", new ArrayList<String[]>());
        int n = Integer.parseInt(h[1]);
        List<String[]> rows = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            String r = in.readLine();
            if (r == null) throw new IOException("Server closed the connection");
            rows.add(Protocol.split(r));
        }
        return new Response(true, h.length > 2 ? h[2] : "", rows);
    }

    /** Like request(), but never throws (used for LOGOUT when the window is closing). */
    public Response request0(String command, String... args) {
        try { return request(command, args); } catch (IOException e) { return null; }
    }

    public Response login(String username, String password) throws IOException {
        Response r = request("LOGIN", username, password);
        if (r.ok) {
            user = username.trim().toLowerCase();
            role = r.rows.get(0)[0];
            name = r.rows.get(0)[1];
            usn = r.rows.get(0)[2];
        }
        return r;
    }

    @Override public void close() {
        try {
            if (isConnected()) { out.write("QUIT\n"); out.flush(); }
        } catch (IOException ignored) { }
        try { if (socket != null) socket.close(); } catch (IOException ignored) { }        // Step 5
    }
}
