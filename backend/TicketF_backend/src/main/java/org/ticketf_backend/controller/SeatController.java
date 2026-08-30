package org.ticketf_backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.ticketf_backend.dto.SeatDTO;
import org.ticketf_backend.request.AddSeatsRequest;
import org.ticketf_backend.service.SeatService;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SeatController {
    private final SeatService seatService;

    @GetMapping("/locations/{locationId}/seats")
    public ResponseEntity<List<SeatDTO>> getSeats(
            @PathVariable Long locationId,
            @RequestParam(required = false) String sector,
            @RequestParam(name = "row_number", required = false) Integer rowNumber) {

        List<SeatDTO> seats = seatService.getSeats(locationId, sector, rowNumber);
        return ResponseEntity.ok(seats);
    }

    @GetMapping("/seats/{seatId}")
    public ResponseEntity<SeatDTO> getSeatById(@PathVariable Long seatId) {
        return ResponseEntity.ok(seatService.getSeatById(seatId));
    }

    @PostMapping("/seats")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<List<SeatDTO>> addSeats(@RequestBody @Valid AddSeatsRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(seatService.addSeats(request));
    }

    @DeleteMapping("/seats")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<Void> deleteSeatsByIds(@RequestParam List<Long> seatIds) {
        seatService.removeSeats(seatIds);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/locations/{locationId}/seats")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<Void> deleteSeatsBySectorOrRowNumber(@PathVariable Long locationId, @RequestParam String sector, @RequestParam(name="row_number", required = false) Integer rowNumber) {
        seatService.removeSeats(locationId,sector,rowNumber);
        return ResponseEntity.noContent().build();
    }
}
