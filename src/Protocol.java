/**
 * The application protocol shared by the server and the client.
 *
 * Every message is ONE line of text that ends with '\n'. Fields are separated by '|'.
 *   request :  COMMAND|arg1|arg2|...
 *   response:  OK|<rowCount>|<message>        followed by <rowCount> lines (one record per line)
 *              ERR|<message>
 * A '|' or a new line inside a field is escaped so the line structure never breaks.
 */
public final class Protocol {
    private Protocol() { }

    public static final int DEFAULT_PORT = 6000;

    /** Escape one field:  \ -> \\   | -> \p   newline -> \n  */
    public static String esc(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\') b.append("\\\\");
            else if (c == '|') b.append("\\p");
            else if (c == '\n') b.append("\\n");
            else if (c == '\r') { /* dropped */ }
            else b.append(c);
        }
        return b.toString();
    }

    public static String unesc(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                if (n == 'p') b.append('|');
                else if (n == 'n') b.append('\n');
                else b.append(n);
            } else {
                b.append(c);
            }
        }
        return b.toString();
    }

    /** Build one protocol line (without the final new line). */
    public static String join(String... fields) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) b.append('|');
            b.append(esc(fields[i]));
        }
        return b.toString();
    }

    /** Split one protocol line into its (unescaped) fields. */
    public static String[] split(String line) {
        String[] parts = line.split("\\|", -1);
        for (int i = 0; i < parts.length; i++) parts[i] = unesc(parts[i]);
        return parts;
    }
}
