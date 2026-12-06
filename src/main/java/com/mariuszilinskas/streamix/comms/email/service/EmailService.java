package com.mariuszilinskas.streamix.comms.email.service;

import com.mariuszilinskas.streamix.comms.email.dto.*;

/**
 * Defines the contract for sending transactional emails to users.
 */
public interface EmailService {

    void sendVerifyAccountEmail(VerifyEmailRequest request);

    void sendWelcomeEmail(EmailRequest request);

    void sendResetPasswordEmail(ResetPasswordRequest request);

}
