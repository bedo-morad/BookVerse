package com.bookverse.BookVerse.email;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.util.HashMap;
import java.util.Map;

import static java.nio.charset.StandardCharsets.*;
import static org.springframework.mail.javamail.MimeMessageHelper.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final SpringTemplateEngine templateEngine;

    @Async
    public void sendEmail(
            String to,
            String username,
            EmailTemplateName emailTemple,
            String confirmationUrl,
            String  activationCode,
            String  subject
    ) throws MessagingException {
        sendEmailInternal(to, username, emailTemple, confirmationUrl, activationCode, subject, Map.of());
    }

    /**
     * Notifies a book owner that someone requested to borrow their book.
     * Fire-and-forget: runs asynchronously and swallows/logs any mail
     * failure so it can never fail or roll back the borrow itself.
     */
    @Async
    public void sendBorrowRequestEmail(
            String to,
            String ownerName,
            String bookTitle,
            String borrowerName,
            String borrowerEmail
    ) {
        Map<String, Object> additionalVariables = new HashMap<>();
        additionalVariables.put("bookTitle", bookTitle);
        additionalVariables.put("borrowerName", borrowerName);
        additionalVariables.put("borrowerEmail", borrowerEmail);
        String subject = bookTitle == null || bookTitle.isBlank()
                ? "New borrow request for your book"
                : "New borrow request for \"" + bookTitle + "\"";
        try {
            sendEmailInternal(to, ownerName, EmailTemplateName.BORROW_REQUEST, null, null, subject, additionalVariables);
        } catch (Exception e) {
            log.error("Failed to send borrow-request email to {} for book '{}'", to, bookTitle, e);
        }
    }

    private void sendEmailInternal(
            String to,
            String username,
            EmailTemplateName emailTemple,
            String confirmationUrl,
            String activationCode,
            String subject,
            Map<String, ?> additionalVariables
    ) throws MessagingException {
        String templateName;
        if (emailTemple == null) {
            templateName = "confirm-email";
        } else {
            templateName = emailTemple.getName();
        }

        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(
                mimeMessage,
                MULTIPART_MODE_MIXED,
                UTF_8.name()
        );
        Map<String,Object> properties = new HashMap<>();
        properties.put("username",username);
        properties.put("confirmationUrl",confirmationUrl);
        properties.put("activation_code",activationCode);
        properties.putAll(additionalVariables);

        Context context = new Context();
        context.setVariables(properties);

        helper.setFrom("contact@bookverse.com");
        helper.setTo(to);
        helper.setSubject(subject);

        String template = templateEngine.process(templateName,context);

        helper.setText(template,true);

        mailSender.send(mimeMessage);
    }
}
