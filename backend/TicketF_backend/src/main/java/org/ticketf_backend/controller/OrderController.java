package org.ticketf_backend.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.dto.OrderDTO;
import org.ticketf_backend.service.OrderService;

@Controller
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderDTO> createOrder(@AuthenticationPrincipal CustomUserDetails loggedUser){
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createOrder(loggedUser.getUserId()));
    }

}
