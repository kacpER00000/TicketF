package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.ticketf_backend.config.RabbitMQConfig;
import org.ticketf_backend.model.Order;
import org.ticketf_backend.model.Ticket;
import org.ticketf_backend.model.User;
import org.ticketf_backend.rabbitmq.message.SendEmailMessage;
import org.ticketf_backend.repository.OrderRepository;

import java.util.List;
import java.util.NoSuchElementException;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {
    private final JavaMailSender mailSender;
    private final OrderRepository orderRepository;
    @RabbitListener(queues = RabbitMQConfig.EMAIL_QUEUE)
    public void sendTicketEmail(SendEmailMessage sendEmailMessage) {
        log.info("Sending ticket confirmation to user with ID {}", sendEmailMessage.getOrderId());
        Order order = orderRepository.findById(sendEmailMessage.getOrderId()).orElseThrow(() -> new NoSuchElementException("Order with this ID doesn't exist"));
        User user = order.getUser();
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(user.getEmail());
            message.setSubject("Payment confirmation");
            message.setText("Thank you for ticket purchase! Your order has been successfully processed.");
            mailSender.send(message);
            log.info("Ticket confirmation email sent successfully to: {}", user.getEmail());
        } catch (Exception e) {
            log.error("Failed to send ticket email to: {}", user.getEmail(), e);
            throw e;
        }
    }
}
