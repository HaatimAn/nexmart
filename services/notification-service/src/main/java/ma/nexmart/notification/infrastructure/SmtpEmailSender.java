package ma.nexmart.notification.infrastructure;

import ma.nexmart.notification.application.EmailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
class SmtpEmailSender implements EmailSender {

  private final JavaMailSender mailer;
  private final String from;

  SmtpEmailSender(JavaMailSender mailer, @Value("${nexmart.mail.from}") String from) {
    this.mailer = mailer;
    this.from = from;
  }

  @Override
  public void send(String to, String subject, String text) {
    var message = new SimpleMailMessage();
    message.setFrom(from);
    message.setTo(to);
    message.setSubject(subject);
    message.setText(text);
    mailer.send(message);
  }
}
