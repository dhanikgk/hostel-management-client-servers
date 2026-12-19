import java.io.*;

/**
 * A tiny "raw protocol" client. Type protocol lines yourself and see exactly what the server answers.
 * It is the quickest way to understand socket programming.
 *
 * Run:  java ConsoleClient [host] [port]
 * Try:  LOGIN|admin|admin123
 *       DASHBOARD
 *       STUDENT_LIST
 *       QUIT
 */
public class ConsoleClient {
    public static void main(String[] args) throws Exception {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : Protocol.DEFAULT_PORT;
        HostelClient c = new HostelClient();
        c.connect(host, port);
        System.out.println("connected to " + host + ":" + port + "   (type QUIT to leave)");
        BufferedReader kb = new BufferedReader(new InputStreamReader(System.in));
        String line;
        System.out.print("> ");
        while ((line = kb.readLine()) != null) {
            if (line.trim().isEmpty()) { System.out.print("> "); continue; }
            HostelClient.Response r = c.requestRaw(line.trim());
            System.out.println((r.ok ? "OK  " : "ERR ") + r.message);
            for (String[] row : r.rows) System.out.println("    " + String.join(" | ", row));
            if (line.trim().equalsIgnoreCase("QUIT")) break;
            System.out.print("> ");
        }
        c.close();
    }
}
