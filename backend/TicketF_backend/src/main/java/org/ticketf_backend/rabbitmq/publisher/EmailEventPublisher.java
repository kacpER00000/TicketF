package org.ticketf_backend.rabbitmq.publisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.ticketf_backend.config.RabbitMQConfig;
import org.ticketf_backend.rabbitmq.message.SendEmailMessage;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailEventPublisher {
    private final RabbitTemplate rabbitTemplate;
    public void sendEmailEvent(UUID orderId){
        SendEmailMessage sendEmailMessage = new SendEmailMessage(orderId);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EMAIL_EXCHANGE_NAME,RabbitMQConfig.EMAIL_ROUTING_KEY,sendEmailMessage);
    }
}
