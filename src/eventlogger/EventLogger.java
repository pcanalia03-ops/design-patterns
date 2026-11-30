package eventlogger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Timer;
import java.util.TimerTask;

public final class EventLogger {
    //Every part of the program gets the same logger and the same history. (User story 1)
    private static EventLogger uniqueInstance;
    private final List<Entry> history;
    private LogOutput output;
    private Timer archiveTimer;

    private EventLogger() {
        history = new ArrayList<>();
        output = new ConsoleOutput();
    }

    //Verbatim just the code from the slides to get the logger instance (User story 1)
    public static synchronized EventLogger getInstance() {
        if (uniqueInstance == null) {
            System.out.println("Creating unique instance of Event Logger");
            uniqueInstance = new EventLogger();
        }
        System.out.println("Returning instance of Event Logger");
        return uniqueInstance;
    }

    //Allows different tags on the logs (User story 2)
    public enum  Tag{
        DEBUG, INFO, ERROR
    }


    //Creates the default items for the log lines
    private static class Entry {
        private final Tag tag;
        private final String line;

        //Formats the log with the time plus the type of tag it is (User story 10).
        private Entry(Tag tag, String message) {
            this.tag = Objects.requireNonNull(tag);
            this.line = "[" + Instant.now() + "] [" + tag + "] " + Objects.requireNonNull(message);
        }
    }

    //Makes sure that users can either output to a file or to the console
    public interface LogOutput {
        void write(String line) throws IOException;

        //Destinations that buffer messages can override this method.
        default void flush() throws IOException {
        }
    }

    //Override to print to console if the user desires (User story 4 & 8)
    public static class ConsoleOutput implements LogOutput {
        @Override
        public void write(String line) {
            System.out.println(line);
        }

        @Override
        public void flush() {
            System.out.flush();
        }
    }

    //Override to write to an actual file if the user desires (User story 5 & 8)
    public static class FileOutput implements LogOutput {
        private final Path file;

        public FileOutput(Path file) {
            this.file = Objects.requireNonNull(file);
        }

        @Override
        public void write(String line) throws IOException {
            Files.writeString(file, line + System.lineSeparator(),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
    }

    //Using synchronized satisfies User story 6 and the extra credit.
    public synchronized void setOutput(LogOutput nextOutput) throws IOException {
        Objects.requireNonNull(nextOutput);
        output.flush();
        output = nextOutput;
    }

    /*Keep entries in the same order to preserve history, it also formats the log message so it's
    a consistent format across the tags (User story 10)
     */
    public synchronized void log(Tag tag, String message) throws IOException {
        Entry entry = new Entry(tag, message);
        history.add(entry);
        output.write(entry.line);
    }

    //Prints out every log message (Satisfies User story 4)
    public synchronized List<String> getHistory() {
        List<String> lines = new ArrayList<>();
        for (Entry entry : history) {
            lines.add(entry.line);
        }
        return lines;
    }

    //Prints out every log with a specific tag on it
    public synchronized List<String> getHistory(Tag tag) {
        List<String> lines = new ArrayList<>();
        for (Entry entry : history) {
            if (entry.tag == tag) {
                lines.add(entry.line);
            }
        }
        return lines;
    }

    //Clears the log to avoid data getting overwritten/added to the wrong logs
    public synchronized void flush() throws IOException {
        output.flush();
    }

    //Creates a new file of the history of all the logs
    public void archive(Path file) throws IOException {
        Files.write(file, getHistory(), StandardOpenOption.CREATE_NEW);
    }

    /*Automatically adds a log every 60 seconds (User story 7), I referenced a stack overflow forum and
    javacodegeeks.com to figure out how to make this work correctly. The files are named from 1 on to help
    with organization.
     */
    public synchronized void Periodic(Path directory, long intervalSeconds) throws IOException {
        if (intervalSeconds <= 0) {
            throw new IllegalArgumentException("The archive interval must be positive.");
        }
        int logID = 1;
        long intervalMillis = Math.multiplyExact(intervalSeconds, 1000L);
        Files.createDirectories(directory);
        archiveTimer = new Timer("Event Logger archives", true);
        //Was having issues with getting the logID to work intelliJ auto recommended this to fix it.
        int finalLogID = logID;
        archiveTimer.schedule(new TimerTask() {
            @Override
            public void run() {
                Path file = directory.resolve("auto-" + finalLogID + ".log");
                try {
                    archive(file);
                } catch (IOException e) {
                    System.err.println("Could not save scheduled archive: " + e.getMessage());
                }
            }
        }, intervalMillis, intervalMillis);
        logID = logID + 1;
    }


    public static void main(String[] args) {
        EventLogger logger = EventLogger.getInstance();
        try {
            //Satisfies User story 7 of periodic archives
            logger.Periodic(Path.of("archives"), 60);
            logger.log(Tag.INFO, "Application started.");
            //Satisfies User story 8 and 5, you can change where the logs go, and it writes logs to a file.
            logger.setOutput(new FileOutput(Path.of("events.log")));
            logger.log(Tag.DEBUG, "Checking for the settings file.");
            logger.log(Tag.ERROR, "Example error: settings file missing.");
            logger.flush();

            //Outputs to terminal how many errors happened while the code was running
            System.out.println("Errors from this run:");
            for (String line : logger.getHistory(Tag.ERROR)) {
                System.out.println(line);
            }

            /*Satisfies User story 5, it writes logs to a specifically named file which is numbered to prevent
            duplicate file names and to make for easier organization.
             */
            int logID = 1;
            Path archive = Path.of("events-" + logID + ".log");
            logID = logID + 1;
            logger.archive(archive);
            System.out.println("Saved this run's history to " + archive);
        } catch (IOException e) {
            System.out.println("Could not write the log: " + e.getMessage());
        }
    }
}
