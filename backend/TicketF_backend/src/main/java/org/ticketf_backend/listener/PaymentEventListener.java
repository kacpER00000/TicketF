package org.ticketf_backend.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.ticketf_backend.event.PaymentCancelledEvent;
import org.ticketf_backend.repository.PaymentRepository;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventListener {
    private final PaymentRepository paymentRepository;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handlePaymentCancel(PaymentCancelledEvent event) {
        UUID orderId = event.getOrderId();
        log.info("Canceling payments for expired orderId: {}", orderId);
        paymentRepository.cancelPaymentByOrderId(orderId);
    }
}
