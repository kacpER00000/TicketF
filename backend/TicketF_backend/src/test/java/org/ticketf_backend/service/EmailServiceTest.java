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
import org.ticketf_backend.model.Order;
import org.ticketf_backend.model.User;
import org.ticketf_backend.rabbitmq.message.SendEmailMessage;
import org.ticketf_backend.repository.OrderRepository;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private EmailService emailService;

    @Test
    public void shouldSendTicketEmailSuccessfully() {
        String userEmail = "testuser@example.com";
        UUID orderId = UUID.randomUUID();
        SendEmailMessage sendEmailMessage = new SendEmailMessage(orderId);

        User user = new User();
        user.setEmail(userEmail);
        Order order = new Order();
        order.setUser(user);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertDoesNotThrow(() -> emailService.sendTicketEmail(sendEmailMessage));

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
        UUID orderId = UUID.randomUUID();
        SendEmailMessage sendEmailMessage = new SendEmailMessage(orderId);

        User user = new User();
        user.setEmail("test@example.com");
        Order order = new Order();
        order.setUser(user);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        doThrow(new MailSendException("SMTP error")).when(mailSender).send(any(SimpleMailMessage.class));
        assertThrows(MailSendException.class, () -> emailService.sendTicketEmail(sendEmailMessage));
    }
}
