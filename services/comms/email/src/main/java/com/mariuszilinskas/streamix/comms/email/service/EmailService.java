package com.mariuszilinskas.streamix.comms.email.service;

import com.mariuszilinskas.streamix.contracts.rabbitmq.email.PasswordResetEmailRequested;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.VerificationEmailRequested;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.WelcomeEmailRequested;

/**
 * Defines the contract for sending transactional emails to users.
 */
public interface EmailService {

    void sendVerifyAccountEmail(VerificationEmailRequested request);

    void sendWelcomeEmail(WelcomeEmailRequested request);

    void sendResetPasswordEmail(PasswordResetEmailRequested request);

}
