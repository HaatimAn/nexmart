package ma.nexmart.notification.application;

public interface EmailSender {
  void send(String to, String subject, String text);
}
