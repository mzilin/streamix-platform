package com.mariuszilinskas.streamix.comms.email.service;

import com.mariuszilinskas.streamix.events.rabbitmq.WelcomeEmailRequested;
import com.mariuszilinskas.streamix.events.rabbitmq.PasswordResetEmailRequested;
import com.mariuszilinskas.streamix.events.rabbitmq.VerificationEmailRequested;

/**
 * Defines the contract for sending transactional emails to users.
 */
public interface EmailService {

    void sendVerifyAccountEmail(VerificationEmailRequested request);

    void sendWelcomeEmail(WelcomeEmailRequested request);

    void sendResetPasswordEmail(PasswordResetEmailRequested request);

}
