import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * A very small file-backed table. Each row is a String[]; one row = one line in the file.
 * (The file format is the same escaped '|' format that the network protocol uses.)
 * Not thread-safe on its own: HostelData serialises all access.
 */
public class Table {
    public final String name;
    public final String[] cols;
    private final File file;
    private final List<String[]> rows = new ArrayList<>();
    private int nextId = 1;

    public Table(File dir, String name, String... cols) throws IOException {
        this.name = name;
        this.cols = cols;
        this.file = new File(dir, name + ".txt");
        if (file.exists()) load();
    }

    public int col(String c) {
        for (int i = 0; i < cols.length; i++) if (cols[i].equals(c)) return i;
        throw new IllegalArgumentException("no column " + c + " in " + name);
    }

    public List<String[]> all() {
        List<String[]> copy = new ArrayList<>();
        for (String[] r : rows) copy.add(r.clone());
        return copy;
    }

    public String[] find(String col, String value) {
        int c = col(col);
        for (String[] r : rows) if (r[c].equals(value)) return r;
        return null;
    }

    public List<String[]> findAll(String col, String value) {
        int c = col(col);
        List<String[]> out = new ArrayList<>();
        for (String[] r : rows) if (r[c].equals(value)) out.add(r);
        return out;
    }

    public void insert(String... values) throws IOException {
        if (values.length != cols.length) throw new IllegalArgumentException("wrong number of values for " + name);
        rows.add(values.clone());
        save();
    }

    /** Insert with an automatic numeric id in the FIRST column. Returns the new id. */
    public String insertAuto(String... valuesWithoutId) throws IOException {
        String[] row = new String[cols.length];
        row[0] = String.valueOf(nextId++);
        System.arraycopy(valuesWithoutId, 0, row, 1, valuesWithoutId.length);
        rows.add(row);
        save();
        return row[0];
    }

    public void set(String[] row, String col, String value) throws IOException {
        row[col(col)] = value;
        save();
    }

    public boolean delete(String col, String value) throws IOException {
        int c = col(col);
        boolean removed = rows.removeIf(r -> r[c].equals(value));
        if (removed) save();
        return removed;
    }

    public int size() { return rows.size(); }

    private void load() throws IOException {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty()) continue;
                String[] f = Protocol.split(line);
                if (f.length != cols.length) continue;                 // skip damaged lines
                rows.add(f);
                if (cols[0].equals("id")) {
                    try { nextId = Math.max(nextId, Integer.parseInt(f[0]) + 1); } catch (NumberFormatException ignored) { }
                }
            }
        }
    }

    private void save() throws IOException {
        File tmp = new File(file.getPath() + ".tmp");
        try (PrintWriter w = new PrintWriter(new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8))) {
            for (String[] r : rows) w.print(Protocol.join(r) + "\n");
        }
        if (file.exists() && !file.delete()) throw new IOException("cannot replace " + file);
        if (!tmp.renameTo(file)) throw new IOException("cannot write " + file);
    }
}
