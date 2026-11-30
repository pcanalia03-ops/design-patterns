package notificationsystem;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class NotificationSystem {
    private final String user;
    private final Map<String, Channel> Channels = new LinkedHashMap<>();
    private final List<String> history = new ArrayList<>();

    // Each user has their own preferences and notification history.
    public NotificationSystem(String user) {
        this.user = user;
    }

    //New channels can be added by the channel interface (user stories 6 and 8).
    public interface Channel {
        String name();
        void deliver(String user, String message);
    }

    //Allows "delivery" via SMS (User story 2)
    public static class Sms implements Channel {
        @Override
        public String name() {
            return "SMS";
        }

        @Override
        public void deliver(String user, String message) {
            System.out.println("SMS to " + user + ": " + message);
        }
    }

    //Allows "delivery" via Email (User story 3)
    public static class Email implements Channel {
        @Override
        public String name() {
            return "Email";
        }

        @Override
        public void deliver(String user, String message) {
            System.out.println("Email to " + user + ": " + message);
        }
    }

    //Allows "delivery" via Slack (User story 4)
    public static class Slack implements Channel {
        @Override
        public String name() {
            return "Slack";
        }

        @Override
        public void deliver(String user, String message) {
            System.out.println("Slack to " + user + ": " + message);
        }
    }

    /*Allows users to enable or disable what channels they want their notifications from (User stories 5 & 10)
    I'm also not really sure what the difference between User story 5 & 10 was.
     */
    public void enableChannel(Channel channel) {
        Channels.put(channel.name(), channel);
    }

    public void disableChannel(String name) {
        Channels.remove(name);
    }

    //Sends sends the user's name, the message, and where it was delivered to.
    private interface Notification {
        void send(String user, String message, List<String> delivered);
    }

    //Basic Notification to inform users about any updates (User story 1)
    private static class BasicNotification implements Notification {
        @Override
        public void send(String user, String message, List<String> delivered) {
            System.out.println("Basic notification for " + user + ": " + message);
            delivered.add("Basic");
        }
    }



    /*Allows you to send the basic notification along with another channels and add more channels
    makes user story 7 easier as I can wrap the basic notification into another message
     */
    private static class ChannelWrapper implements Notification {
        private final Notification wrapped;
        private final Channel channel;

        private ChannelWrapper(Notification wrapped, Channel channel) {
            this.wrapped = wrapped;
            this.channel = channel;
        }

        @Override
        public void send(String user, String message, List<String> delivered) {
            wrapped.send(user, message, delivered);
            channel.deliver(user, message);
            delivered.add(channel.name());
        }
    }

    //Send out the notifications the user wants enabled + basic notifications (User story 7)
    public void send(String message) {
        Notification notification = new BasicNotification();
        for (Channel channel : Channels.values()) {
            notification = new ChannelWrapper(notification, channel);
        }

        List<String> delivered = new ArrayList<>();
        try {
            notification.send(user, message, delivered);
        } finally {
            //Keep a record of completed deliveries (user story 9).
            history.add(" [" + String.join(", ", delivered) + "]");
        }
    }

    //Gets the history of the notifications that have been sent.
    public List<String> getHistory() {
        return new ArrayList<>(history);
    }

    //Sends the actual messages, I show the add and remove features
    public static void main(String[] args) {
        NotificationSystem alerts = new NotificationSystem("Alex");
        alerts.send("Basic Notification");

        alerts.enableChannel(new Sms());
        alerts.enableChannel(new Email());
        alerts.send("Basic, SMS, and Email Notification.");

        alerts.disableChannel("SMS");
        alerts.enableChannel(new Slack());
        alerts.send("Basic, Email, and Slack Notification.");

        //Prints out the history (User story 9)
        System.out.println("\n" + "Notification history:");
        for (String entry : alerts.getHistory()) {
            System.out.println(entry);
        }
    }
}
