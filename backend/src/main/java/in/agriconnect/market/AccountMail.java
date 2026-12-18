package in.agriconnect.market;

import in.agriconnect.config.WebProperties;
import in.agriconnect.security.RuntimeMode;
import java.nio.file.*;
import java.util.UUID;
import java.util.concurrent.*;
import org.springframework.core.env.Environment;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class AccountMail {
    record Letter(String email, String purpose, String token) {
        @Override public String toString() { return "[account message]"; }
    }
    private final Path mailbox;
    private final String origin;
    private final String from;
    private final JavaMailSenderImpl sender = new JavaMailSenderImpl();
    private final ThreadPoolExecutor queue = new ThreadPoolExecutor(1,2,30,TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(100), Thread.ofPlatform().daemon().factory());
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AccountMail.class);

    AccountMail(RuntimeMode mode, Environment env, WebProperties web) {
        mailbox = mode.development() ? Path.of(env.getProperty("MAIL_DIR","../.local/mail")) : null;
        origin = web.origins().isEmpty() ? "" : web.origins().getFirst();
        from = env.getProperty("MAIL_FROM","");
        if (mailbox == null) {
            if (origin.isBlank() || from.isBlank() || from.contains("\r") || from.contains("\n"))
                throw new IllegalStateException("Configure a trusted HTTPS origin and mail sender.");
            sender.setHost(required(env,"SMTP_HOST"));
            sender.setPort(env.getProperty("SMTP_PORT",Integer.class,587));
            sender.setUsername(required(env,"SMTP_USER"));
            sender.setPassword(required(env,"SMTP_PASSWORD"));
            var props = sender.getJavaMailProperties();
            for (String key : new String[]{"auth","starttls.enable","starttls.required","ssl.checkserveridentity"})
                props.setProperty("mail.smtp."+key,"true");
            for (String key : new String[]{"connectiontimeout","timeout","writetimeout"})
                props.setProperty("mail.smtp."+key,"5000");
        }
    }

    private String required(Environment env, String key) {
        var value = env.getRequiredProperty(key);
        if (value.isBlank()) throw new IllegalStateException("Missing mail setting " + key);
        return value;
    }

    // Only deliver committed links. Never use the caller's Host header or log message contents.
    @TransactionalEventListener
    public void deliver(Letter letter) {
        String subject = letter.purpose().equals("reset") ? "Reset your AgriConnect password" : "Verify your AgriConnect email";
        String body = subject+" within 30 minutes. Ignore this message if you did not request it.\n"
                +origin+"/#"+letter.purpose()+"?token="+letter.token()+"\n";
        try {
            if (mailbox != null) {
                Files.createDirectories(mailbox);
                Files.writeString(mailbox.resolve(UUID.randomUUID()+".txt"),"To: "+letter.email()+"\n"+body,
                        StandardOpenOption.CREATE_NEW);
            } else {
                queue.execute(() -> {
                    try {
                        if (sender.getHost()==null) throw new IllegalStateException();
                        var mail = new SimpleMailMessage();
                        mail.setFrom(from);
                        mail.setTo(letter.email());
                        mail.setSubject(subject);
                        mail.setText(body);
                        sender.send(mail);
                    } catch (Exception ignored) { log.error("Account mail delivery failed"); }
                });
            }
        } catch (Exception ignored) { log.error("Account mail queue unavailable"); }
    }
    @jakarta.annotation.PreDestroy void close() { queue.shutdown(); }
}
