import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Scanner;

public class TextFormatter {
    //Creates the new document and automatically makes the default style in plaintext
    private String text = "";
    private FormatS style = new PlainText();

    //Allows the user to input their text in markdown they want converted
    public void setText(String text) {
        this.text = text;
    }

    //Allows the user to determine how they want their text formatted (satisfying user story 4)
    public void setStyle(FormatS style) {
        this.style = style;
    }

    //Prints out what the text will look like in the different style
    public String preview() {
        return style.format(text);
    }

    //Interface allows for the strategy method to take place
    public interface FormatS {
        String format(String source);
        String extension();
    }

    //Default template to check where the asterisks for markdown are for bold(**) and italic(*)
    private static String docFormatter(String source, boolean Html) {
        StringBuilder result = new StringBuilder();
        int index = 0;

        //Parses through and checks for '*'
        while (index < source.length()) {
            if (source.charAt(index) != '*') {
                result.append(source.charAt(index));
                index++;
                continue;
            }

            //Marks whether it's bold or not by checking the number of asterisks and setting marker to '*' or '**'
            boolean bold = source.startsWith("**", index);
            String marker;
            if (bold) {
                marker = "**";
            } else {
                marker = "*";
            }
            int start = index + marker.length();
            int end = start;

            //Looks for the next asterisk while counting how long the work is, stops for new lines and the end of the string also.
            while (end < source.length()) {
                char letter = source.charAt(end);
                if (letter == '*' || letter == '\n' || letter == '\r') {
                    break;
                }
                end++;
            }

            //Checks to see that there's actually a word then adds the html code to the beginning and end if needed.
            //If there's no word then it just keeps the asterisks.
            if (end > start && source.startsWith(marker, end)) {
                String words = source.substring(start, end);
                if (Html) {
                    if (bold) {
                        words = "<strong>" + words + "</strong>";
                    } else {
                        words = "<em>" + words + "</em>";
                    }
                }
                result.append(words);
                index = end + marker.length();
            } else {
                // Keep the unmatched star and continue checking the rest.
                result.append('*');
                index++;
            }
        }
        return result.toString();
    }

    /*Plain text keeps the words between asterisks and drops the markers.
    Also determines the extensions for the file
    (User story 1)
     */
    public static class PlainText implements FormatS {
        @Override
        public String format(String source) {
            return docFormatter(source, false);
        }

        @Override
        public String extension() {
            return ".txt";
        }
    }

    /*For html formatting I used online resources for a lot of this stuff because I wasn't super familiar with how to format
    it with special characters I found a stackoverflow page that explained everything so a decent chunk of this code is from there.
    (User story 2)
     */
    public static class Html implements FormatS {
        @Override
        public String format(String source) {
            //Escapes the text if there's any special characters, because otherwise it messes with html formatting.
            String escaped = source.replace("&", "&amp;")
                                   .replace("<", "&lt;")
                                   .replace(">", "&gt;");
            //Changes the line endings so it counts as one break
            String lines = docFormatter(escaped, true).replaceAll("\\R", "\n");
            //Empty lines start a paragraph
            String[] paragraphs = lines.split("\n(?:[ \\t]*\n)+", -1);
            for (int index = 0; index < paragraphs.length; index++) {
                paragraphs[index] = paragraphs[index].replace("\n", "<br>\n");
            }
            //Closes one paragraph and opens the next one between each pair.
            String body = String.join("</p>\n<p>", paragraphs);
            return "<!doctype html>\n<html><head><meta charset=\"utf-8\"><title>Document</title>"
                    + "</head><body>\n<p>" + body + "</p>\n</body></html>";
        }

        @Override
        public String extension() {
            return ".html";
        }
    }

    //Since the default text is in markdown no changes are made besides adding the extension.
    //(User story 3)
    public static class Markdown implements FormatS {
        @Override
        public String format(String source) {
            return source;
        }

        @Override
        public String extension() {
            return ".md";
        }
    }

    //Add the format's extension if needed and save to a new file (copied code from prog 2 assignments and online resources)
    public Path save(String filename) throws IOException {
        String extension = style.extension();
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || !filename.substring(dot).equalsIgnoreCase(extension)) {
            filename += extension;
        }
        Path target = Path.of(filename);
        Files.writeString(target, preview(), StandardOpenOption.CREATE_NEW);
        return target;
    }

    //Allows the user to preview the file types shown in the code (User story 4)
    public static void main(String[] args) {
        TextFormatter document = new TextFormatter();
        document.setText("A **bold** word and an *italic* word.");
        System.out.println(document.preview());

        document.setStyle(new Html());
        System.out.println(document.preview());

        document.setStyle(new Markdown());
        System.out.println(document.preview());

        //Allows the user to specify what type of document they want to save it as and allows you to name it (User story 5)
        Scanner scanner = new Scanner(System.in);
                System.out.println("Save as plaintext, html, or markdown?");
                String format = scanner.nextLine().trim();

                if (format.toLowerCase().equals("plaintext")) {
                    document.setStyle(new PlainText());
                } else if (format.toLowerCase().equals("html")) {
                    document.setStyle(new Html());
                } else if (format.toLowerCase().equals("markdown")) {
                    document.setStyle(new Markdown());
                } else {
                    System.out.println("Unknown format. Try again.");
                }

                System.out.println("Enter a file name");
                if (!scanner.hasNextLine()) return;
                String filename = scanner.nextLine().trim();

                try {
                    Path saved = document.save(filename);
                    System.out.println(filename + " Saved");
                    return;
                } catch (FileAlreadyExistsException e) {
                    System.out.println("That file already exists. Choose another name.");
                } catch (IOException | InvalidPathException e) {
                    System.out.println("Could not save the file: " + e.getMessage());
                }
        }
}

