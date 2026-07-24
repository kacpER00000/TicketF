package org.ticketf_backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.repository.EventSeatRepository;

import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class EventSeatService {
    private final EventSeatRepository eventSeatRepository;

    @Transactional
    public void updateStatus(Long eventSeatId,String status){
        EventSeat eventSeat = eventSeatRepository.findById(eventSeatId).orElseThrow(() -> new NoSuchElementException("Event Seat not found"));
        eventSeat.setStatus(status);
    }
}
