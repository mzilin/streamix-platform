package com.mariuszilinskas.streamix.comms.email.service;

import com.amazonaws.services.simpleemail.AmazonSimpleEmailService;
import com.amazonaws.services.simpleemail.model.AmazonSimpleEmailServiceException;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EmailServiceImplTest {

    @Mock
    private AmazonSimpleEmailService sesClient;

    @Mock
    private TemplateEngine templateEngine;

    @Mock
    private EmailProperties emailProperties;

    @Mock
    private EmailLogRepository emailLogRepository;

    @Mock
    private FieldEncryptionService fieldEncryptionService;

    @InjectMocks
    private EmailServiceImpl emailService;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String FIRST_NAME = "encrypted-first-name";
    private static final String EMAIL = "encrypted-email";
    private static final String VERIFICATION_TOKEN = "encrypted-verification-token";
    private static final String RESET_TOKEN = "encrypted-reset-token";
    private static final String FRONTEND_URL = "https://website.com";
    private static final String VERIFY_ACCOUNT_PATH = "/accounts/verification";
    private static final String RESET_PASSWORD_PATH = "/passwords/resets";

    @BeforeEach
    void setup() {
        when(emailProperties.fromEmail()).thenReturn("noreply@example.com");
        when(templateEngine.process(anyString(), any(Context.class))).thenReturn("Mock template content");
        when(fieldEncryptionService.decrypt(anyString()))
                .thenAnswer(invocation -> "decrypted-" + invocation.getArgument(0));
    }

    private VerificationEmailRequested createVerificationRequest() {
        return new VerificationEmailRequested(
                USER_ID,
                FIRST_NAME,
                EMAIL,
                VERIFICATION_TOKEN
        );
    }

    private WelcomeEmailRequested createWelcomeRequest() {
        return new WelcomeEmailRequested(
                USER_ID,
                FIRST_NAME,
                EMAIL
        );
    }

    private PasswordResetEmailRequested createPasswordResetRequest() {
        return new PasswordResetEmailRequested(
                USER_ID,
                FIRST_NAME,
                EMAIL,
                RESET_TOKEN
        );
    }

    @Test
    void sendVerifyAccountEmail_sendsEmailAndRendersVerificationTemplate() {
        // Arrange
        VerificationEmailRequested request = createVerificationRequest();
        when(emailProperties.frontendBaseUrl()).thenReturn(FRONTEND_URL);

        // Act
        emailService.sendVerifyAccountEmail(request);

        // Assert
        verify(sesClient, times(1)).sendEmail(any(SendEmailRequest.class));
        verify(templateEngine, times(1)).process(
                eq(EmailTemplate.VERIFY_ACCOUNT.getTemplate()),
                any(Context.class)
        );
        verify(emailLogRepository, times(1)).save(any(EmailLog.class));
    }

    @Test
    void sendVerifyAccountEmail_includesDecryptedDetailsAndVerificationUrlInTemplateContext() {
        // Arrange
        VerificationEmailRequested request = createVerificationRequest();
        when(emailProperties.frontendBaseUrl()).thenReturn(FRONTEND_URL);

        // Act
        emailService.sendVerifyAccountEmail(request);

        // Assert
        ArgumentCaptor<Context> contextCaptor = ArgumentCaptor.forClass(Context.class);

        verify(templateEngine, times(1)).process(
                eq(EmailTemplate.VERIFY_ACCOUNT.getTemplate()),
                contextCaptor.capture()
        );

        Context context = contextCaptor.getValue();

        assertEquals("decrypted-" + FIRST_NAME, context.getVariable("firstName"));
        assertEquals("decrypted-" + EMAIL, context.getVariable("email"));
        assertEquals(
                FRONTEND_URL + VERIFY_ACCOUNT_PATH + "?token=decrypted-" + VERIFICATION_TOKEN,
                context.getVariable("verificationUrl")
        );
    }

    @Test
    void sendVerifyAccountEmail_persistsEmailLogUsingEventClassName() {
        // Arrange
        VerificationEmailRequested request = createVerificationRequest();
        when(emailProperties.frontendBaseUrl()).thenReturn(FRONTEND_URL);

        // Act
        emailService.sendVerifyAccountEmail(request);

        // Arrange
        ArgumentCaptor<EmailLog> logCaptor = ArgumentCaptor.forClass(EmailLog.class);

        verify(emailLogRepository, times(1)).save(logCaptor.capture());

        EmailLog savedLog = logCaptor.getValue();

        assertEquals(USER_ID, savedLog.getUserId());
        assertEquals(
                VerificationEmailRequested.class.getSimpleName(),
                savedLog.getType()
        );
        assertEquals(EmailLogStatus.SENT, savedLog.getStatus());
        assertNotNull(savedLog.getCreatedAt());
    }

    @Test
    void sendWelcomeEmail_sendsEmailAndRendersWelcomeTemplate() {
        // Arrange
        WelcomeEmailRequested request = createWelcomeRequest();

        // Act
        emailService.sendWelcomeEmail(request);

        // Assert
        verify(sesClient, times(1)).sendEmail(any(SendEmailRequest.class));
        verify(templateEngine, times(1)).process(
                eq(EmailTemplate.WELCOME.getTemplate()),
                any(Context.class)
        );
        verify(emailLogRepository, times(1)).save(any(EmailLog.class));
    }

    @Test
    void sendWelcomeEmail_includesDecryptedDetailsInTemplateContext() {
        // Arrange
        WelcomeEmailRequested request = createWelcomeRequest();

        // Act
        emailService.sendWelcomeEmail(request);

        // Assert
        ArgumentCaptor<Context> contextCaptor = ArgumentCaptor.forClass(Context.class);

        verify(templateEngine, times(1)).process(
                eq(EmailTemplate.WELCOME.getTemplate()),
                contextCaptor.capture()
        );

        Context context = contextCaptor.getValue();

        assertEquals("decrypted-" + FIRST_NAME, context.getVariable("firstName"));
        assertEquals("decrypted-" + EMAIL, context.getVariable("email"));
    }

    @Test
    void sendWelcomeEmail_persistsEmailLogUsingEventClassName() {
        // Arrange
        WelcomeEmailRequested request = createWelcomeRequest();

        // Act
        emailService.sendWelcomeEmail(request);

        // Assert
        ArgumentCaptor<EmailLog> logCaptor = ArgumentCaptor.forClass(EmailLog.class);

        verify(emailLogRepository, times(1)).save(logCaptor.capture());

        EmailLog savedLog = logCaptor.getValue();

        assertEquals(USER_ID, savedLog.getUserId());
        assertEquals(
                WelcomeEmailRequested.class.getSimpleName(),
                savedLog.getType()
        );
        assertEquals(EmailLogStatus.SENT, savedLog.getStatus());
    }

    @Test
    void sendWelcomeEmail_whenSesFails_throwsEmailSendException() {
        // Arrange
        WelcomeEmailRequested request = createWelcomeRequest();
        AmazonSimpleEmailServiceException sesFailure = new AmazonSimpleEmailServiceException("AWS SES Failure");

        doThrow(sesFailure).when(sesClient).sendEmail(any(SendEmailRequest.class));

        // Act & Assert
        EmailSendException exception = assertThrows(
                EmailSendException.class,
                () -> emailService.sendWelcomeEmail(request)
        );

        assertTrue(exception.getMessage().contains(WelcomeEmailRequested.class.getSimpleName()));
        assertEquals(sesFailure, exception.getCause());

        verify(sesClient, times(1)).sendEmail(any(SendEmailRequest.class));
    }

    @Test
    void sendWelcomeEmail_whenSesFails_persistsFailedLog() {
        // Arrange
        WelcomeEmailRequested request = createWelcomeRequest();
        doThrow(new AmazonSimpleEmailServiceException("AWS SES Failure")).when(sesClient).sendEmail(any(SendEmailRequest.class));

        // Act
        assertThrows(EmailSendException.class, () -> emailService.sendWelcomeEmail(request));

        // Assert
        ArgumentCaptor<EmailLog> logCaptor = ArgumentCaptor.forClass(EmailLog.class);
        verify(emailLogRepository, times(1)).save(logCaptor.capture());

        EmailLog savedLog = logCaptor.getValue();
        assertEquals(USER_ID, savedLog.getUserId());
        assertEquals(
                WelcomeEmailRequested.class.getSimpleName(),
                savedLog.getType()
        );
        assertEquals(EmailLogStatus.FAILED, savedLog.getStatus());
        assertNotNull(savedLog.getCreatedAt());
    }

    @Test
    void sendResetPasswordEmail_sendsEmailAndRendersResetTemplate() {
        // Arrange
        PasswordResetEmailRequested request = createPasswordResetRequest();

        when(emailProperties.frontendBaseUrl()).thenReturn(FRONTEND_URL);

        emailService.sendResetPasswordEmail(request);

        verify(sesClient, times(1)).sendEmail(any(SendEmailRequest.class));
        verify(templateEngine, times(1)).process(
                eq(EmailTemplate.RESET_PASSWORD.getTemplate()),
                any(Context.class)
        );
        verify(emailLogRepository, times(1)).save(any(EmailLog.class));
    }

    @Test
    void sendResetPasswordEmail_includesDecryptedDetailsAndResetLinkInTemplateContext() {
        // Arrange
        PasswordResetEmailRequested request = createPasswordResetRequest();

        when(emailProperties.frontendBaseUrl()).thenReturn(FRONTEND_URL);

        // Act
        emailService.sendResetPasswordEmail(request);

        // Assert
        ArgumentCaptor<Context> contextCaptor = ArgumentCaptor.forClass(Context.class);

        verify(templateEngine, times(1)).process(
                eq(EmailTemplate.RESET_PASSWORD.getTemplate()),
                contextCaptor.capture()
        );

        Context context = contextCaptor.getValue();

        assertEquals("decrypted-" + FIRST_NAME, context.getVariable("firstName"));
        assertEquals("decrypted-" + EMAIL, context.getVariable("email"));
        assertEquals(
                FRONTEND_URL + RESET_PASSWORD_PATH + "?token=decrypted-" + RESET_TOKEN,
                context.getVariable("resetLink")
        );
    }

    @Test
    void sendResetPasswordEmail_persistsEmailLogUsingEventClassName() {
        // Arrange
        PasswordResetEmailRequested request = createPasswordResetRequest();

        when(emailProperties.frontendBaseUrl()).thenReturn(FRONTEND_URL);

        // Act
        emailService.sendResetPasswordEmail(request);

        // Assert
        ArgumentCaptor<EmailLog> logCaptor = ArgumentCaptor.forClass(EmailLog.class);

        verify(emailLogRepository, times(1)).save(logCaptor.capture());

        EmailLog savedLog = logCaptor.getValue();

        assertEquals(USER_ID, savedLog.getUserId());
        assertEquals(
                PasswordResetEmailRequested.class.getSimpleName(),
                savedLog.getType()
        );
        assertEquals(EmailLogStatus.SENT, savedLog.getStatus());
    }

}
