package com.subtrack.service.impl;

import com.subtrack.dto.response.RenewalReminderEmailItem;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailServiceImplTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private EmailServiceImpl emailService;

    private MimeMessage mimeMessage;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(emailService, "frontendUrl", "https://subtrack.example/");
        ReflectionTestUtils.setField(emailService, "fromAddress", "noreply@subtrack.example");
        mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
    }

    @Test
    void testSendVerificationEmailSucceeds() throws Exception {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        emailService.sendVerificationEmail("person@example.com", "verification-token");

        assertSentMessage(
                "Verify your SubTrack account",
                "https://subtrack.example/verify-email?token=verification-token");
    }

    @Test
    void testSendPasswordResetEmailSucceeds() throws Exception {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        emailService.sendPasswordResetEmail("person@example.com", "reset-token");

        assertSentMessage(
                "Reset your SubTrack password",
                "https://subtrack.example/reset-password?token=reset-token");
    }

    @Test
    void testSendRenewalDigestEmailSucceeds() throws Exception {
        LocalDate billingDate = LocalDate.of(2026, 12, 31);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        emailService.sendRenewalDigestEmail("person@example.com", List.of(
                new RenewalReminderEmailItem("Streaming", new BigDecimal("12.50"), "EUR", billingDate)));

        String content = getMessageContent();
        assertMessageHeaders("Your upcoming subscription renewals");
        assertTrue(content.contains("A payment is coming up"));
        assertTrue(content.contains("Streaming"));
        assertTrue(content.contains("12.50 EUR"));
        assertTrue(content.contains("2026-12-31"));
        assertTrue(content.contains("https://subtrack.example/"));
    }

    @Test
    void testSendRenewalDigestEmailEscapesNamesAndRemovesNewlines() throws Exception {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        emailService.sendRenewalDigestEmail("person@example.com", List.of(
                new RenewalReminderEmailItem(
                        "  <Video & Music>\nPremium",
                        new BigDecimal("9.99"),
                        "USD",
                        LocalDate.of(2026, 12, 31)),
                new RenewalReminderEmailItem(
                        "Cloud",
                        new BigDecimal("2.00"),
                        "EUR",
                        LocalDate.of(2027, 1, 1))));

        String content = getMessageContent();
        assertTrue(content.contains("Your upcoming payments"));
        assertTrue(content.contains("&lt;Video &amp; Music&gt; Premium"));
        assertTrue(content.contains("9.99 USD"));
        assertTrue(content.contains("2.00 EUR"));
        assertTrue(content.contains("<Video & Music> Premium"));
    }

    @Test
    void testSendRenewalDigestEmailWithEmptyListDoesNotSendEmail() {
        emailService.sendRenewalDigestEmail("person@example.com", List.of());

        verify(mailSender, never()).createMimeMessage();
        verify(mailSender, never()).send(mimeMessage);
    }

    @Test
    void testSendVerificationEmailWithoutSenderThrows() {
        ReflectionTestUtils.setField(emailService, "fromAddress", " ");

        assertThrows(IllegalStateException.class,
                () -> emailService.sendVerificationEmail("person@example.com", "verification-token"));

        verify(mailSender, never()).createMimeMessage();
    }

    @Test
    void testSendEmailFailureThrowsIllegalStateException() {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new MailSendException("Mail server unavailable")).when(mailSender).send(mimeMessage);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> emailService.sendPasswordResetEmail("person@example.com", "reset-token"));

        assertEquals("Could not send email", exception.getMessage());
        assertTrue(exception.getCause() instanceof MailSendException);
    }

    private void assertSentMessage(String subject, String expectedContent) throws Exception {
        assertMessageHeaders(subject);
        assertTrue(getMessageContent().contains(expectedContent));
    }

    private void assertMessageHeaders(String subject) throws Exception {
        assertEquals(subject, mimeMessage.getSubject());
        assertEquals("noreply@subtrack.example", mimeMessage.getFrom()[0].toString());
        assertEquals("person@example.com", mimeMessage.getAllRecipients()[0].toString());
        verify(mailSender).send(mimeMessage);
    }

    private String getMessageContent() throws Exception {
        Object content = mimeMessage.getContent();
        StringBuilder text = new StringBuilder();
        appendTextContent(content, text);
        return text.toString();
    }

    private void appendTextContent(Object content, StringBuilder text)
            throws IOException, jakarta.mail.MessagingException {
        if (content instanceof String stringContent) {
            text.append(stringContent);
        } else if (content instanceof jakarta.mail.Multipart multipart) {
            for (int index = 0; index < multipart.getCount(); index++) {
                appendTextContent(multipart.getBodyPart(index).getContent(), text);
            }
        }
    }
}
