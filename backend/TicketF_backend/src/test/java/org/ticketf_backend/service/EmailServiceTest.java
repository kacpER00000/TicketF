package org.ticketf_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.ticketf_backend.model.Ticket;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private EmailService emailService;

    @Test
    public void shouldSendTicketEmailSuccessfully() {
        String userEmail = "testuser@example.com";
        List<Ticket> tickets = List.of(new Ticket());

        assertDoesNotThrow(() -> emailService.sendTicketEmail(userEmail, tickets));

        ArgumentCaptor<SimpleMailMessage> messageCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(messageCaptor.capture());

        SimpleMailMessage sentMessage = messageCaptor.getValue();
        assertNotNull(sentMessage);
        assertArrayEquals(new String[]{userEmail}, sentMessage.getTo());
        assertEquals("Payment confirmation", sentMessage.getSubject());
        assertTrue(sentMessage.getText().contains("Thank you for ticket purchase"));
    }

    @Test
    public void shouldRethrowExceptionWhenMailSendingFails() {
        String userEmail = "testuser@example.com";
        doThrow(new MailSendException("SMTP error")).when(mailSender).send(any(SimpleMailMessage.class));

        assertThrows(MailSendException.class, () -> emailService.sendTicketEmail(userEmail, Collections.emptyList()));
    }
}
