package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.dto.TicketInfoDTO;
import org.ticketf_backend.mapper.DTOMapper;
import org.ticketf_backend.model.*;
import org.ticketf_backend.rabbitmq.publisher.EmailEventPublisher;
import org.ticketf_backend.repository.*;
import org.ticketf_backend.request.TicketAttendeesInfo;
import org.ticketf_backend.request.UpdateTicketAttendees;
import org.ticketf_backend.status.TicketStatus;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TicketService {
    private final TicketRepository ticketRepository;
    private final OrderRepository orderRepository;
    private final EventSeatRepository eventSeatRepository;
    private final EventSectorRepository eventSectorRepository;
    private final EmailEventPublisher emailEventPublisher;

    @Transactional
    public long createTicket(UUID userId, UUID orderId, Map<Long, Integer> eventSectorQuantities, List<Long> eventSeatIds){
        Order order = getOrderEntity(userId, orderId);
        List<Ticket> tickets = new ArrayList<>();
        if(eventSectorQuantities.isEmpty() && eventSeatIds.isEmpty()){
            throw new IllegalStateException("Event sector ids and event seat ids are empty");
        }
        List<EventSector> eventSectors = eventSectorRepository.findAllById(eventSectorQuantities.keySet());
        for(EventSector eventSector : eventSectors){
            int quantity = eventSectorQuantities.getOrDefault(eventSector.getEventSectorId(), 0);
            for(int i = 0; i < quantity; i++){
                tickets.add(new Ticket(order, eventSector));
            }
        }
        List<EventSeat> eventSeats = eventSeatRepository.findAllById(eventSeatIds);
        for(EventSeat eventSeat : eventSeats){
            tickets.add(new Ticket(order, eventSeat));
        }
        return ticketRepository.saveAll(tickets).size();
    }

    public List<TicketInfoDTO> getTickets(UUID loggedUserId, UUID orderId){
        Order order = getOrderEntity(loggedUserId, orderId);
        List<Ticket> tickets = ticketRepository.findAllByOrder_OrderId(orderId);
        return tickets.stream().map(DTOMapper::toTicketInfoDTO).toList();
    }

    @Transactional
    public List<TicketInfoDTO> updateTicketsAttendees(UUID loggedUserId, UUID orderId,UpdateTicketAttendees updateTicketAttendees){
        Order order = getOrderEntity(loggedUserId, orderId);
        Event event = order.getEvent();
        List<UUID> ticketIds = updateTicketAttendees.getTicketAttendees().stream().map(TicketAttendeesInfo::getTicketId).toList();
        List<Ticket> tickets = ticketRepository.findAllByOrder_OrderIdAndTicketIdIn(orderId,ticketIds);
        for(Ticket ticket : tickets){
            TicketAttendeesInfo attendeeInfo = updateTicketAttendees.getTicketAttendeeInfo(ticket.getTicketId());
            if(attendeeInfo == null){
                throw new IllegalStateException("Ticket attendee info not found");
            }
            Period period = Period.between(attendeeInfo.getAttendeeBirthdate(), LocalDate.now());
            if(period.getYears() < event.getMinAge()){
                throw new IllegalStateException("Ticket attendee is less than event min age");
            }
            ticket.setAttendeeFirstName(attendeeInfo.getAttendeeFirstName());
            ticket.setAttendeeLastName(attendeeInfo.getAttendeeLastName());
            ticket.setAttendeeBirthdate(attendeeInfo.getAttendeeBirthdate());
            ticket.setIsPersonalized(true);
            ticket.setStatus(TicketStatus.VALID);
        }
        emailEventPublisher.sendEmailEvent(order.getOrderId());
        return ticketRepository.saveAll(tickets).stream().map(DTOMapper::toTicketInfoDTO).toList();
    }

    private Order getOrderEntity(UUID loggedUserId, UUID orderId){
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new NoSuchElementException("Order not found"));
        if(!order.getUser().getUserId().equals(loggedUserId)){
            throw new AccessDeniedException("You don't have permission to access this resource");
        }
        return order;
    }




}
