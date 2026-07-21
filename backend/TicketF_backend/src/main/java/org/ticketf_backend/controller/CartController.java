package org.ticketf_backend.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.dto.CartDTO;
import org.ticketf_backend.request.AddToCartRequest;
import org.ticketf_backend.request.DeleteFromCardRequest;
import org.ticketf_backend.service.CartService;

@Controller
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {
    private final CartService cartService;

    @GetMapping("/my")
    public ResponseEntity<CartDTO> getMyCart(Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(cartService.getCart(userDetails.getUserId()));
    }

    @PostMapping
    public ResponseEntity<Void> addToCart(@RequestBody AddToCartRequest addToCartRequest, Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        cartService.addSeats(addToCartRequest.getEventSeatsIds(), userDetails.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteFromCart(@RequestBody DeleteFromCardRequest deleteFromCardRequest, Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        cartService.removeSeat(deleteFromCardRequest.getEventSeatId(), userDetails.getUserId());
        return ResponseEntity.noContent().build();
    }
}
