package com.mariuszilinskas.streamix.comms.email.service;

import com.amazonaws.services.simpleemail.AmazonSimpleEmailService;
import com.amazonaws.services.simpleemail.model.AmazonSimpleEmailServiceException;
import com.amazonaws.services.simpleemail.model.Body;
import com.amazonaws.services.simpleemail.model.Content;
import com.amazonaws.services.simpleemail.model.Destination;
import com.amazonaws.services.simpleemail.model.Message;
import com.amazonaws.services.simpleemail.model.SendEmailRequest;
import com.mariuszilinskas.streamix.comms.email.exception.EmailSendException;
import com.mariuszilinskas.streamix.comms.email.model.EmailLog;
import com.mariuszilinskas.streamix.comms.email.model.EmailLogStatus;
import com.mariuszilinskas.streamix.comms.email.model.EmailTemplate;
import com.mariuszilinskas.streamix.comms.email.properties.EmailProperties;
import com.mariuszilinskas.streamix.comms.email.repository.EmailLogRepository;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.PasswordResetEmailRequested;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.VerificationEmailRequested;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.WelcomeEmailRequested;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private static final String VERIFY_ACCOUNT_PATH = "/accounts/verification";
    private static final String RESET_PASSWORD_PATH = "/passwords/resets";

    private final AmazonSimpleEmailService sesClient;
    private final TemplateEngine templateEngine;
    private final EmailProperties emailProperties;
    private final EmailLogRepository emailLogRepository;
    private final FieldEncryptionService fieldEncryptionService;

    @Override
    public void sendVerifyAccountEmail(VerificationEmailRequested request) {
        EmailDetails details = decryptEmailDetails(request.firstName(), request.email());
        String verificationToken = fieldEncryptionService.decrypt(request.verificationToken());

        String verificationUrl = UriComponentsBuilder
                .fromUriString(emailProperties.frontendBaseUrl())
                .path(VERIFY_ACCOUNT_PATH)
                .queryParam("token", verificationToken)
                .build()
                .encode()
                .toUriString();

        Map<String, Object> model = Map.of(
                "firstName", details.firstName(),
                "email", details.email(),
                "verificationUrl", verificationUrl
        );

        String body = buildEmail(EmailTemplate.VERIFY_ACCOUNT, model);

        sendEmail(
                request.userId(),
                VerificationEmailRequested.class.getSimpleName(),
                details.email(),
                EmailTemplate.VERIFY_ACCOUNT,
                body
        );
    }

    @Override
    public void sendWelcomeEmail(WelcomeEmailRequested request) {
        EmailDetails details = decryptEmailDetails(request.firstName(), request.email());

        Map<String, Object> model = Map.of(
                "firstName", details.firstName(),
                "email", details.email()
        );

        String body = buildEmail(EmailTemplate.WELCOME, model);

        sendEmail(
                request.userId(),
                WelcomeEmailRequested.class.getSimpleName(),
                details.email(),
                EmailTemplate.WELCOME,
                body
        );
    }

    @Override
    public void sendResetPasswordEmail(PasswordResetEmailRequested request) {
        EmailDetails details = decryptEmailDetails(request.firstName(), request.email());
        String resetToken = fieldEncryptionService.decrypt(request.resetToken());

        String resetLink = UriComponentsBuilder
                .fromUriString(emailProperties.frontendBaseUrl())
                .path(RESET_PASSWORD_PATH)
                .queryParam("token", resetToken)
                .build()
                .encode()
                .toUriString();

        Map<String, Object> model = Map.of(
                "firstName", details.firstName(),
                "email", details.email(),
                "resetLink", resetLink
        );

        String body = buildEmail(EmailTemplate.RESET_PASSWORD, model);

        sendEmail(
                request.userId(),
                PasswordResetEmailRequested.class.getSimpleName(),
                details.email(),
                EmailTemplate.RESET_PASSWORD,
                body
        );
    }

    private EmailDetails decryptEmailDetails(String firstName, String email) {
        return new EmailDetails(
                fieldEncryptionService.decrypt(firstName),
                fieldEncryptionService.decrypt(email)
        );
    }

    private String buildEmail(EmailTemplate emailTemplate, Map<String, Object> model) {
        Context context = new Context();
        context.setVariables(model);
        return templateEngine.process(emailTemplate.getTemplate(), context);
    }

    /**
     * Dispatches the rendered email via SES and persists a delivery log entry.
     * Log persistence failures are swallowed so they never mask or override the SES outcome.
     */
    private void sendEmail(
            UUID userId,
            String type,
            String recipient,
            EmailTemplate emailTemplate,
            String body
    ) {
        String fromFormatted = "Streamix <" + emailProperties.fromEmail() + ">";

        Destination destination = new Destination()
                .withToAddresses(recipient);

        Content subjectContent = new Content()
                .withCharset("UTF-8")
                .withData(emailTemplate.getSubject());

        Content htmlBodyContent = new Content()
                .withCharset("UTF-8")
                .withData(body);

        Message message = new Message()
                .withBody(new Body().withHtml(htmlBodyContent))
                .withSubject(subjectContent);

        SendEmailRequest sendEmailRequest = new SendEmailRequest()
                .withDestination(destination)
                .withMessage(message)
                .withSource(fromFormatted);

        try {
            sesClient.sendEmail(sendEmailRequest);
        } catch (AmazonSimpleEmailServiceException ex) {
            log.error("{} email rejected by SES [userId: {}]", type, userId, ex);
            persistLogSafely(userId, type, EmailLogStatus.FAILED);
            throw new EmailSendException("Failed to send " + type + " email", ex);
        }

        log.info("{} email submitted successfully [userId: {}]", type, userId);
        persistLogSafely(userId, type, EmailLogStatus.SENT);
    }

    private void persistLogSafely(UUID userId, String type, EmailLogStatus status) {
        try {
            emailLogRepository.save(new EmailLog(userId, type, status));
        } catch (Exception ex) {
            log.error(
                    "Failed to persist {} email log [userId: {}]",
                    status,
                    userId,
                    ex
            );
        }
    }

    private record EmailDetails(String firstName, String email) {}

}
