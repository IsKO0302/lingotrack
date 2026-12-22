import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/** Measuring aid only: writes the wall time before every "PULSE" line of the JavaFX pulse logger, then starts the jar. */
public final class Stamp {
    public static void main(String[] args) throws Exception {
        PrintStream original = System.err;
        System.setErr(new PrintStream(new OutputStream() {
            private final StringBuilder line = new StringBuilder();
            @Override public synchronized void write(int b) {
                if (b == '\n') {
                    String text = line.toString();
                    original.println(text.startsWith("PULSE:") ? System.currentTimeMillis() + " " + text : text);
                    line.setLength(0);
                } else {
                    line.append((char) b);
                }
            }
        }, true, StandardCharsets.ISO_8859_1));
        Class.forName("org.springframework.boot.loader.launch.JarLauncher").getMethod("main", String[].class)
                .invoke(null, (Object) args);
    }
}
