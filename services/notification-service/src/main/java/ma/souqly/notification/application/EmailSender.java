package ma.souqly.notification.application;

public interface EmailSender {
  void send(String to, String subject, String text);
}
