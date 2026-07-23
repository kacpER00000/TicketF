package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.ticketf_backend.model.Ticket;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EmailService {
    private final JavaMailSender mailSender;
    public void sendTicketEmail(String userEmail, List<Ticket> tickets) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(userEmail);
        message.setSubject("Payment confirmation");
        message.setText("Thank you for ticket purchase! Your order has been successfully processed.");
        mailSender.send(message);
    }
}
