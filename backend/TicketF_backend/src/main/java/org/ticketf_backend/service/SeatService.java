package org.ticketf_backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.CityDTO;
import org.ticketf_backend.dto.LocationSummaryDTO;
import org.ticketf_backend.dto.SeatDTO;
import org.ticketf_backend.model.City;
import org.ticketf_backend.model.Location;
import org.ticketf_backend.model.Seat;
import org.ticketf_backend.repository.LocationRepository;
import org.ticketf_backend.repository.SeatRepository;
import org.ticketf_backend.request.AddSeatsRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SeatService {
    private final SeatRepository seatRepository;
    private final LocationRepository locationRepository;

    public List<SeatDTO> getSeats(Long locationId, String sector, Integer rowNumber) {
        if(sector != null && rowNumber != null) {
            return this.getSeatsByLocationAndSectorAndRowNumber(locationId, sector, rowNumber);
        } else if(sector != null) {
            return this.getSeatsByLocationAndSector(locationId, sector);
        }
        return this.getSeatsByLocation(locationId);
    }

    private List<SeatDTO> getSeatsByLocation(Long locationId) {
        if (!locationRepository.existsById(locationId)) {
            throw new NoSuchElementException("Location with this ID doesn't exist");
        }
        return seatRepository.findByLocation_LocationId(locationId).stream()
                .map(this::mapToDTO)
                .toList();
    }

    private List<SeatDTO> getSeatsByLocationAndSector(Long locationId, String sector) {
        if (!locationRepository.existsById(locationId)) {
            throw new NoSuchElementException("Location with this ID doesn't exist");
        }
        return seatRepository.findByLocation_LocationIdAndSector(locationId, sector).stream()
                .map(this::mapToDTO)
                .toList();
    }

    private List<SeatDTO> getSeatsByLocationAndSectorAndRowNumber(Long locationId, String sector, Integer rowNumber) {
        if (!locationRepository.existsById(locationId)) {
            throw new NoSuchElementException("Location with this ID doesn't exist");
        }
        return seatRepository.findByLocation_LocationIdAndSectorAndRowNumber(locationId, sector, rowNumber).stream()
                .map(this::mapToDTO)
                .toList();
    }

    public SeatDTO getSeatById(Long seatId) {
        return seatRepository.findById(seatId)
                .map(this::mapToDTO)
                .orElseThrow(() -> new NoSuchElementException("Seat with this ID doesn't exist"));
    }

    @Transactional
    public List<SeatDTO> addSeats(AddSeatsRequest request) {
        Location location = locationRepository.findById(request.getLocationId())
                .orElseThrow(() -> new NoSuchElementException("Location with this ID doesn't exist"));

        List<Seat> seatsToSave = new ArrayList<>();

        for (Integer seatNumber : request.getSeatNumbers()) {
            if (seatRepository.existsByLocation_LocationIdAndSectorAndRowNumberAndSeatNumber(
                    request.getLocationId(), request.getSector(), request.getRowNumber(), seatNumber)) {
                throw new IllegalArgumentException("Seat " + seatNumber + " in row " + request.getRowNumber() +
                        " and sector " + request.getSector() + " already exists in this location.");
            }

            Seat seat = new Seat();
            seat.setLocation(location);
            seat.setSector(request.getSector());
            seat.setRowNumber(request.getRowNumber());
            seat.setSeatNumber(seatNumber);

            seatsToSave.add(seat);
        }

        List<Seat> savedSeats = seatRepository.saveAll(seatsToSave);
        return savedSeats.stream().map(this::mapToDTO).toList();
    }

    @Transactional
    public void removeSeats(Long locationId, String sector, Integer rowNumber){
        long deletedCount;
        if(rowNumber != null) {
            deletedCount = seatRepository.deleteByLocationIdAndSectorAndRowNumber(locationId, sector, rowNumber);
        } else {
            deletedCount = seatRepository.deleteByLocationIdAndSector(locationId, sector);
        }
        if(deletedCount == 0){
            throw new NoSuchElementException("There are no seats to delete for this location, sector and row number");
        }
    }

    @Transactional
    public void removeSeats(List<Long> seatsIds){
        if(seatsIds != null && !seatsIds.isEmpty()) {
            seatRepository.softDeleteAllByIdInBatch(seatsIds);
            return;
        }
        throw new IllegalArgumentException("Seats Ids cannot be null or empty");
    }

    private SeatDTO mapToDTO(Seat seat) {
        Location location = seat.getLocation();
        City city = location.getCity();
        return new SeatDTO(
                seat.getSeatId(),
                new LocationSummaryDTO(
                        location.getLocationId(),
                        location.getName(),
                        location.getStreet(),
                        new CityDTO(
                                city.getCityId(),
                                city.getCityCode(),
                                city.getCityName()
                        ),
                        location.getImgId(),
                        location.getImgUrl()

                ),
                seat.getSector(),
                seat.getRowNumber(),
                seat.getSeatNumber()
        );
    }
}
