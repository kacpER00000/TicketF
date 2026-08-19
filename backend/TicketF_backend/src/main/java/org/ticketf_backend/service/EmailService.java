package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.ticketf_backend.model.Ticket;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {
    private final JavaMailSender mailSender;
    public void sendTicketEmail(String userEmail, List<Ticket> tickets) {
        log.info("Sending ticket confirmation email to: {}, number of tickets: {}", userEmail, tickets.size());
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(userEmail);
            message.setSubject("Payment confirmation");
            message.setText("Thank you for ticket purchase! Your order has been successfully processed.");
            mailSender.send(message);
            log.info("Ticket confirmation email sent successfully to: {}", userEmail);
        } catch (Exception e) {
            log.error("Failed to send ticket email to: {}", userEmail, e);
            throw e;
        }
    }
}
