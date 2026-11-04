package org.ticketf_backend.rabbitmq.worker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.event.SeatUnlockedEvent;
import org.ticketf_backend.event.SectorStandingBookedEvent;
import org.ticketf_backend.model.*;
import org.ticketf_backend.rabbitmq.message.RefundPaymentMessage;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.repository.TicketRepository;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.OrderStatus;
import org.ticketf_backend.status.TicketStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RefundWorkerTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private ApplicationEventPublisher applicationEventPublisher;

    @InjectMocks
    private RefundWorker refundWorker;

    @Test
    public void shouldProcessRefundForSeatedAndStandingItemsSuccessfully() {
        UUID orderId = UUID.randomUUID();
        Long eventId = 10L;
        Long seatedSectorId = 20L;
        Long standingSectorId = 30L;
        Long eventSeatId = 100L;
        String availableTicketsKey = "event:" + eventId + ":eventSectorId:" + standingSectorId + ":availableTickets";

        Event event = new Event();
        event.setEventId(eventId);

        EventSector seatedSector = new EventSector();
        seatedSector.setEventSectorId(seatedSectorId);
        seatedSector.setAvailableTickets(50);

        EventSeat eventSeat = new EventSeat();
        eventSeat.setId(eventSeatId);
        eventSeat.setStatus(EventSeatStatus.SOLD);
        eventSeat.setEventSector(seatedSector);

        EventSector standingSector = new EventSector();
        standingSector.setEventSectorId(standingSectorId);
        standingSector.setAvailableTickets(80);

        Order order = new Order();
        order.setOrderId(orderId);
        order.setEvent(event);
        order.setStatus(OrderStatus.PAID);

        OrderItem seatedItem = new OrderItem(order, eventSeat, BigDecimal.valueOf(150));
        OrderItem standingItem = new OrderItem(order, standingSector, 3, BigDecimal.valueOf(100));
        ReflectionTestUtils.setField(order, "orderItems", List.of(seatedItem, standingItem));

        Ticket ticket1 = new Ticket(order, eventSeat);
        ticket1.setStatus(TicketStatus.VALID);
        Ticket ticket2 = new Ticket(order, standingSector);
        ticket2.setStatus(TicketStatus.VALID);

        when(orderRepository.findByIdWithEventAndItems(orderId)).thenReturn(Optional.of(order));
        when(ticketRepository.findAllByOrder_OrderId(orderId)).thenReturn(List.of(ticket1, ticket2));
        when(redisTemplate.hasKey(availableTicketsKey)).thenReturn(true);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(availableTicketsKey, 3)).thenReturn(83L);

        refundWorker.processRefund(new RefundPaymentMessage(orderId));

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertEquals(TicketStatus.INVALID, ticket1.getStatus());
        assertEquals(TicketStatus.INVALID, ticket2.getStatus());
        assertEquals(EventSeatStatus.FREE, eventSeat.getStatus());
        assertEquals(51, seatedSector.getAvailableTickets());
        assertEquals(83, standingSector.getAvailableTickets());

        ArgumentCaptor<Object> eventCaptor = ArgumentCaptor.forClass(Object.class);
        verify(applicationEventPublisher, times(2)).publishEvent(eventCaptor.capture());

        List<Object> publishedEvents = eventCaptor.getAllValues();
        assertInstanceOf(SeatUnlockedEvent.class, publishedEvents.get(0));
        SeatUnlockedEvent unlockedEvent = (SeatUnlockedEvent) publishedEvents.get(0);
        assertEquals(eventId, unlockedEvent.getEventId());
        assertEquals(eventSeatId, unlockedEvent.getEventSeatId());

        assertInstanceOf(SectorStandingBookedEvent.class, publishedEvents.get(1));
        SectorStandingBookedEvent standingEvent = (SectorStandingBookedEvent) publishedEvents.get(1);
        assertEquals(eventId, standingEvent.getEventId());
        assertEquals(standingSectorId, standingEvent.getEventSectorId());
        assertEquals(83, standingEvent.getQuantity());
    }

    @Test
    public void shouldSkipRefundWhenOrderIsAlreadyCancelled() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();
        order.setOrderId(orderId);
        order.setStatus(OrderStatus.CANCELLED);

        when(orderRepository.findByIdWithEventAndItems(orderId)).thenReturn(Optional.of(order));

        refundWorker.processRefund(new RefundPaymentMessage(orderId));

        verifyNoInteractions(ticketRepository, redisTemplate, applicationEventPublisher);
    }

    @Test
    public void shouldThrowExceptionWhenOrderNotFound() {
        UUID orderId = UUID.randomUUID();
        when(orderRepository.findByIdWithEventAndItems(orderId)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> refundWorker.processRefund(new RefundPaymentMessage(orderId)));
        verifyNoInteractions(ticketRepository, redisTemplate, applicationEventPublisher);
    }

    @Test
    public void shouldThrowExceptionWhenStandingTicketsKeyNotInRedis() {
        UUID orderId = UUID.randomUUID();
        Long eventId = 10L;
        Long standingSectorId = 30L;
        String availableTicketsKey = "event:" + eventId + ":eventSectorId:" + standingSectorId + ":availableTickets";

        Event event = new Event();
        event.setEventId(eventId);

        EventSector standingSector = new EventSector();
        standingSector.setEventSectorId(standingSectorId);
        standingSector.setAvailableTickets(80);

        Order order = new Order();
        order.setOrderId(orderId);
        order.setEvent(event);
        order.setStatus(OrderStatus.PAID);

        OrderItem standingItem = new OrderItem(order, standingSector, 2, BigDecimal.valueOf(100));
        ReflectionTestUtils.setField(order, "orderItems", List.of(standingItem));

        when(orderRepository.findByIdWithEventAndItems(orderId)).thenReturn(Optional.of(order));
        when(ticketRepository.findAllByOrder_OrderId(orderId)).thenReturn(List.of());
        when(redisTemplate.hasKey(availableTicketsKey)).thenReturn(false);

        assertThrows(RuntimeException.class, () -> refundWorker.processRefund(new RefundPaymentMessage(orderId)));
        verify(redisTemplate, never()).opsForValue();
        verifyNoInteractions(applicationEventPublisher);
    }
}
