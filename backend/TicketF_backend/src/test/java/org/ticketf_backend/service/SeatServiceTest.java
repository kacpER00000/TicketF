package org.ticketf_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.dto.SeatDTO;
import org.ticketf_backend.model.City;
import org.ticketf_backend.model.Location;
import org.ticketf_backend.model.Seat;
import org.ticketf_backend.model.Sector;
import org.ticketf_backend.repository.LocationRepository;
import org.ticketf_backend.repository.SeatRepository;
import org.ticketf_backend.request.AddSeatsRequest;

import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SeatServiceTest {

    @Mock
    private SeatRepository seatRepository;

    @Mock
    private LocationRepository locationRepository;

    @InjectMocks
    private SeatService seatService;

    private Location createMockLocation(Long locationId) {
        City city = new City("00-001", "Warsaw");
        ReflectionTestUtils.setField(city, "cityId", 1L);
        Location location = new Location(city, "Street 1", "Arena", "http://img", "img1");
        location.setLocationId(locationId);
        return location;
    }

    private Sector createMockSector(String name) {
        Sector sector = new Sector();
        sector.setName(name);
        return sector;
    }

    @Test
    public void shouldGetSeatsByLocationOnly() {
        Long locationId = 1L;
        Location location = createMockLocation(locationId);

        Seat seat1 = new Seat();
        seat1.setSeatId(10L);
        seat1.setLocation(location);
        seat1.setSector(createMockSector("A"));
        seat1.setRowNumber(1);
        seat1.setSeatNumber(1);

        when(locationRepository.existsById(locationId)).thenReturn(true);
        when(seatRepository.findByLocation_LocationId(locationId)).thenReturn(List.of(seat1));

        List<SeatDTO> seats = seatService.getSeats(locationId, null, null);

        assertEquals(1, seats.size());
        assertEquals("A", seats.get(0).getSector());
        assertEquals(1, seats.get(0).getSeatNumber());
    }

    @Test
    public void shouldGetSeatsByLocationAndSector() {
        Long locationId = 1L;
        String sector = "A";
        Location location = createMockLocation(locationId);

        Seat seat1 = new Seat();
        seat1.setSeatId(10L);
        seat1.setLocation(location);
        seat1.setSector(createMockSector(sector));

        when(locationRepository.existsById(locationId)).thenReturn(true);
        when(seatRepository.findByLocation_LocationIdAndSector(locationId, sector)).thenReturn(List.of(seat1));

        List<SeatDTO> seats = seatService.getSeats(locationId, sector, null);

        assertEquals(1, seats.size());
        assertEquals("A", seats.get(0).getSector());
    }

    @Test
    public void shouldGetSeatsByLocationSectorAndRow() {
        Long locationId = 1L;
        String sector = "A";
        Integer rowNumber = 2;
        Location location = createMockLocation(locationId);

        Seat seat1 = new Seat();
        seat1.setSeatId(10L);
        seat1.setLocation(location);
        seat1.setSector(createMockSector(sector));
        seat1.setRowNumber(rowNumber);

        when(locationRepository.existsById(locationId)).thenReturn(true);
        when(seatRepository.findByLocation_LocationIdAndSectorAndRowNumber(locationId, sector, rowNumber)).thenReturn(List.of(seat1));

        List<SeatDTO> seats = seatService.getSeats(locationId, sector, rowNumber);

        assertEquals(1, seats.size());
        assertEquals(2, seats.get(0).getRowNumber());
    }

    @Test
    public void shouldThrowExceptionWhenLocationDoesNotExistWhenGettingSeats() {
        Long locationId = 99L;
        when(locationRepository.existsById(locationId)).thenReturn(false);

        assertThrows(NoSuchElementException.class, () -> seatService.getSeats(locationId, null, null));
    }

    @Test
    public void shouldGetSeatByIdSuccessfully() {
        Long seatId = 10L;
        Location location = createMockLocation(1L);

        Seat seat = new Seat();
        seat.setSeatId(seatId);
        seat.setLocation(location);
        seat.setSector(createMockSector("B"));

        when(seatRepository.findById(seatId)).thenReturn(Optional.of(seat));

        SeatDTO dto = seatService.getSeatById(seatId);

        assertNotNull(dto);
        assertEquals(seatId, dto.getSeatId());
        assertEquals("B", dto.getSector());
    }

    @Test
    public void shouldThrowExceptionWhenSeatNotFoundById() {
        Long seatId = 99L;
        when(seatRepository.findById(seatId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> seatService.getSeatById(seatId));
    }

    @Test
    public void shouldAddSeatsSuccessfully() {
        Long locationId = 1L;
        Location location = createMockLocation(locationId);
        AddSeatsRequest request = new AddSeatsRequest(locationId, "A", 1, List.of(1, 2));

        Seat savedSeat1 = new Seat();
        savedSeat1.setSeatId(10L);
        savedSeat1.setLocation(location);
        savedSeat1.setSector(createMockSector("A"));
        savedSeat1.setRowNumber(1);
        savedSeat1.setSeatNumber(1);

        Seat savedSeat2 = new Seat();
        savedSeat2.setSeatId(11L);
        savedSeat2.setLocation(location);
        savedSeat2.setSector(createMockSector("A"));
        savedSeat2.setRowNumber(1);
        savedSeat2.setSeatNumber(2);

        when(locationRepository.findById(locationId)).thenReturn(Optional.of(location));
        when(seatRepository.existsByLocation_LocationIdAndSectorAndRowNumberAndSeatNumberIn(locationId, "A", 1, List.of(1, 2))).thenReturn(false);
        when(seatRepository.saveAll(any())).thenReturn(List.of(savedSeat1, savedSeat2));

        List<SeatDTO> result = seatService.addSeats(request);

        assertEquals(2, result.size());
        assertEquals(10L, result.get(0).getSeatId());
        assertEquals(11L, result.get(1).getSeatId());
    }

    @Test
    public void shouldThrowExceptionWhenAddingSeatsToNonExistentLocation() {
        AddSeatsRequest request = new AddSeatsRequest(99L, "A", 1, List.of(1));
        when(locationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> seatService.addSeats(request));
    }

    @Test
    public void shouldThrowExceptionWhenAddingDuplicateSeats() {
        Long locationId = 1L;
        Location location = createMockLocation(locationId);
        AddSeatsRequest request = new AddSeatsRequest(locationId, "A", 1, List.of(1, 2));

        when(locationRepository.findById(locationId)).thenReturn(Optional.of(location));
        when(seatRepository.existsByLocation_LocationIdAndSectorAndRowNumberAndSeatNumberIn(locationId, "A", 1, List.of(1, 2))).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> seatService.addSeats(request));
    }

    @Test
    public void shouldRemoveSeatsByLocationSectorAndRow() {
        Long locationId = 1L;
        String sector = "A";
        Integer rowNumber = 1;

        when(seatRepository.deleteByLocationIdAndSectorAndRowNumber(locationId, sector, rowNumber)).thenReturn(2L);

        assertDoesNotThrow(() -> seatService.removeSeats(locationId, sector, rowNumber));
    }

    @Test
    public void shouldRemoveSeatsByLocationAndSector() {
        Long locationId = 1L;
        String sector = "A";

        when(seatRepository.deleteByLocationIdAndSector(locationId, sector)).thenReturn(5L);

        assertDoesNotThrow(() -> seatService.removeSeats(locationId, sector, null));
    }

    @Test
    public void shouldThrowExceptionWhenNoSeatsDeleted() {
        Long locationId = 1L;
        String sector = "A";

        when(seatRepository.deleteByLocationIdAndSector(locationId, sector)).thenReturn(0L);

        assertThrows(NoSuchElementException.class, () -> seatService.removeSeats(locationId, sector, null));
    }

    @Test
    public void shouldRemoveSeatsByIdList() {
        List<Long> seatIds = List.of(10L, 11L);

        assertDoesNotThrow(() -> seatService.removeSeats(seatIds));
        verify(seatRepository, times(1)).softDeleteAllByIdInBatch(seatIds);
    }

    @Test
    public void shouldThrowExceptionWhenSeatIdsListNullOrEmpty() {
        assertThrows(IllegalArgumentException.class, () -> seatService.removeSeats((List<Long>) null));
        assertThrows(IllegalArgumentException.class, () -> seatService.removeSeats(Collections.emptyList()));
    }
}
