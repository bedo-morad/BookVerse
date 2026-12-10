package com.bookverse.BookVerse.support;

import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Test {@link JavaMailSender} that records sent messages instead of
 * delivering them, and can be told to fail delivery on demand.
 */
public class CapturingJavaMailSender implements JavaMailSender {

    private final Session session = Session.getDefaultInstance(new Properties());
    private final List<MimeMessage> sentMessages = new CopyOnWriteArrayList<>();
    private final AtomicInteger sendAttempts = new AtomicInteger();
    private volatile boolean failOnSend;

    @Override
    public MimeMessage createMimeMessage() {
        return new MimeMessage(session);
    }

    @Override
    public MimeMessage createMimeMessage(java.io.InputStream contentStream) throws MailException {
        try {
            return new MimeMessage(session, contentStream);
        } catch (MessagingException e) {
            throw new MailSendException("Failed to create MimeMessage from stream", e);
        }
    }

    @Override
    public void send(MimeMessage mimeMessage) throws MailException {
        sendAttempts.incrementAndGet();
        if (failOnSend) {
            throw new MailSendException("Simulated mail delivery failure");
        }
        sentMessages.add(mimeMessage);
    }

    @Override
    public void send(MimeMessage... mimeMessages) throws MailException {
        for (MimeMessage mimeMessage : mimeMessages) {
            send(mimeMessage);
        }
    }

    @Override
    public void send(SimpleMailMessage simpleMessage) throws MailException {
        sendAttempts.incrementAndGet();
        if (failOnSend) {
            throw new MailSendException("Simulated mail delivery failure");
        }
    }

    @Override
    public void send(SimpleMailMessage... simpleMessages) throws MailException {
        for (SimpleMailMessage simpleMessage : simpleMessages) {
            send(simpleMessage);
        }
    }

    public List<MimeMessage> getSentMessages() {
        return new ArrayList<>(sentMessages);
    }

    public int getSendAttempts() {
        return sendAttempts.get();
    }

    public void setFailOnSend(boolean failOnSend) {
        this.failOnSend = failOnSend;
    }

    public void reset() {
        sentMessages.clear();
        sendAttempts.set(0);
        failOnSend = false;
    }

    /** Renders a captured message's body so tests can assert on its content. */
    public static String contentOf(MimeMessage message) throws MessagingException, java.io.IOException {
        return extractText(message);
    }

    private static String extractText(jakarta.mail.Part part) throws MessagingException, java.io.IOException {
        Object content = part.getContent();
        if (content instanceof jakarta.mail.Multipart multipart) {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < multipart.getCount(); i++) {
                text.append(extractText(multipart.getBodyPart(i))).append('\n');
            }
            return text.toString();
        }
        return content == null ? "" : content.toString();
    }
}
