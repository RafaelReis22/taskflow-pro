package com.taskflowpro.auth.application.port.out;

public interface EmailServicePort {

    void sendEmailVerification(String toEmail, String firstName, String verificationToken);

    void sendPasswordReset(String toEmail, String firstName, String resetToken);

    void sendInvitation(String toEmail, String organizationName, String inviteLink);

    void sendWelcome(String toEmail, String firstName);
}
