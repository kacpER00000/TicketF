package org.ticketf_backend.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.dto.CreateOrderDTO;
import org.ticketf_backend.dto.OrderDTO;
import org.ticketf_backend.dto.TicketInfoDTO;
import org.ticketf_backend.request.UpdateTicketAttendees;
import org.ticketf_backend.service.OrderService;
import org.ticketf_backend.service.TicketService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;
    private final TicketService ticketService;

    @PostMapping
    public ResponseEntity<CreateOrderDTO> createOrder(@AuthenticationPrincipal CustomUserDetails loggedUser){
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createOrder(loggedUser.getUserId()));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderDTO> getOrderById(@PathVariable("orderId") UUID orderId, @AuthenticationPrincipal CustomUserDetails loggedUser) {
        return ResponseEntity.ok(orderService.getOrderById(orderId, loggedUser.getUserId()));
    }

    @GetMapping("/{orderId}/tickets")
    public ResponseEntity<List<TicketInfoDTO>> getTickets(@PathVariable("orderId") UUID orderId, @AuthenticationPrincipal CustomUserDetails loggedUser) {
        return ResponseEntity.ok(ticketService.getTickets(loggedUser.getUserId(), orderId));
    }

    @PostMapping("/{orderId}/tickets")
    public ResponseEntity<List<TicketInfoDTO>> finalizeTickets(@PathVariable("orderId") UUID orderId, @RequestBody UpdateTicketAttendees updateTicketAttendees, @AuthenticationPrincipal CustomUserDetails loggedUser) {
        return ResponseEntity.ok(ticketService.updateTicketsAttendees(loggedUser.getUserId(), orderId, updateTicketAttendees));
    }

    @GetMapping("/my")
    public ResponseEntity<List<OrderDTO>> getUserOrders(@AuthenticationPrincipal CustomUserDetails loggedUser) {
        return ResponseEntity.ok(orderService.getUserOrders(loggedUser.getUserId()));
    }

    @DeleteMapping("/{orderId}")
    public ResponseEntity<Void> cancelOrder(@PathVariable("orderId") UUID orderId, @AuthenticationPrincipal CustomUserDetails loggedUser){
        orderService.cancelOrder(orderId, loggedUser.getUserId());
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

}
