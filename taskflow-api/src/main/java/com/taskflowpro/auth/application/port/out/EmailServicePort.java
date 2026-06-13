package com.taskflowpro.auth.application.port.out;

public interface EmailServicePort {

    void sendEmailVerification(String toEmail, String firstName, String verificationToken);

    void sendPasswordReset(String toEmail, String firstName, String resetToken);

    void sendInvitation(String toEmail, String organizationName, String inviteLink);

    void sendWelcome(String toEmail, String firstName);

    void sendTrialWillEnd(String toEmail, String firstName, int daysLeft, String billingUrl);

    void sendPaymentFailed(String toEmail, String firstName, String updatePaymentUrl);

    void sendSubscriptionCanceled(String toEmail, String firstName, String orgName);

    void sendSubscriptionActivated(String toEmail, String firstName, String planName);

    void sendTaskAssigned(String toEmail, String firstName, String taskTitle, String projectName, String taskUrl);

    void sendDueDateReminder(
            String toEmail, String firstName, String taskTitle,
            java.time.LocalDate dueDate, String taskUrl);
}
