package org.ticketf_backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.dto.CartDTO;
import org.ticketf_backend.request.AddToCartRequest;
import org.ticketf_backend.service.CartService;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {
    private final CartService cartService;

    @GetMapping("/my")
    public ResponseEntity<CartDTO> getMyCart(@AuthenticationPrincipal CustomUserDetails loggedUser) {
        return ResponseEntity.ok(cartService.getCart(loggedUser.getUserId()));
    }

    @PostMapping
    public ResponseEntity<Void> addToCart(@Valid @RequestBody AddToCartRequest addToCartRequest, @AuthenticationPrincipal CustomUserDetails loggedUser) {
        cartService.addSeats(addToCartRequest, loggedUser.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteFromCart(@RequestParam("eventId") Long eventId, @RequestParam("eventSeatId") Long eventSeatId, @AuthenticationPrincipal CustomUserDetails loggedUser) {
        cartService.removeSeat(eventId,eventSeatId, loggedUser.getUserId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/standing")
    public ResponseEntity<Void> deleteStandingFromCart(@RequestParam("eventId") Long eventId, @RequestParam("eventSectorId") Long eventSectorId, @AuthenticationPrincipal CustomUserDetails loggedUser) {
        cartService.removeStanding(eventId, eventSectorId, loggedUser.getUserId());
        return ResponseEntity.noContent().build();
    }
}
