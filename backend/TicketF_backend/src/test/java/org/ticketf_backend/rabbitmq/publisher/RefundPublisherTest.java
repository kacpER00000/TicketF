package org.ticketf_backend.rabbitmq.publisher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.ticketf_backend.config.RabbitMQConfig;
import org.ticketf_backend.rabbitmq.message.RefundPaymentMessage;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class RefundPublisherTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private RefundPublisher refundPublisher;

    @Test
    public void shouldPublishRefundPaymentMessageToRefundExchange() {
        UUID orderId = UUID.randomUUID();

        refundPublisher.publishRefundPayment(orderId);

        ArgumentCaptor<RefundPaymentMessage> captor = ArgumentCaptor.forClass(RefundPaymentMessage.class);
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConfig.REFUND_EXCHANGE_NAME),
                eq(RabbitMQConfig.REFUND_ROUTING_KEY),
                captor.capture()
        );
        assertEquals(orderId, captor.getValue().getOrderId());
    }
}
