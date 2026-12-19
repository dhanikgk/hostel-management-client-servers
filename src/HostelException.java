/** A business-rule error (bad input, duplicate, not found ...). The message is sent to the client. */
public class HostelException extends Exception {
    private static final long serialVersionUID = 1L;
    public HostelException(String message) { super(message); }
}
