package org.ticketf_backend.mapper;

import org.ticketf_backend.dto.*;
import org.ticketf_backend.model.*;
import org.ticketf_backend.status.EventSeatStatus;

import java.math.BigDecimal;
import java.util.*;

public final class DTOMapper {

    private DTOMapper() {
        // Utility class
    }

    public static ArtistDTO toArtistDTO(Artist artist) {
        if (artist == null) {
            return null;
        }
        return new ArtistDTO(
                artist.getArtistId(),
                artist.getFirstName(),
                artist.getLastName(),
                artist.getBirthDate(),
                artist.getBirthplace(),
                artist.getDescription(),
                artist.getImgId(),
                artist.getImgUrl(),
                artist.getEventArtists() != null ? artist.getEventArtists().stream().map(DTOMapper::toEventSummaryDTO).toList() : Collections.emptyList()
        );
    }

    public static ArtistSummaryDTO toArtistSummaryDTO(Artist artist) {
        if (artist == null) {
            return null;
        }
        return new ArtistSummaryDTO(
                artist.getArtistId(),
                artist.getFirstName(),
                artist.getLastName(),
                artist.getBirthDate(),
                artist.getBirthplace(),
                artist.getDescription(),
                artist.getImgId(),
                artist.getImgUrl()
        );
    }

    public static ArtistSummaryDTO toArtistSummaryDTO(EventArtist eventArtist) {
        if (eventArtist == null) {
            return null;
        }
        return toArtistSummaryDTO(eventArtist.getArtist());
    }

    public static CityDTO toCityDTO(City city, List<Location> locations, List<Event> trendingEvents) {
        if (city == null) {
            return null;
        }
        return new CityDTO(
                city.getCityId(),
                city.getCityCode(),
                city.getCityName(),
                city.getImgUrl(),
                city.getImgId(),
                city.getDescription(),
                locations.stream().map(DTOMapper::toLocationSummaryDTO).toList(),
                trendingEvents.stream().map(DTOMapper::toEventSummaryDTO).toList()
        );
    }

    public static CitySummaryDTO toCitySummaryDTO(City city) {
        if (city == null) {
            return null;
        }
        return new CitySummaryDTO(
                city.getCityId(),
                city.getCityCode(),
                city.getCityName(),
                city.getImgUrl(),
                city.getImgId()
        );
    }

    public static EventDTO toEventDTO(Event event) {
        if (event == null) {
            return null;
        }
        return new EventDTO(
                event.getEventId(),
                event.getName(),
                event.getStartDate(),
                event.getEndDate(),
                event.getImgId(),
                event.getImgUrl(),
                toLocationSummaryDTO(event.getLocation()),
                toOrganizerSummaryDTO(event.getOrganizer()),
                event.getEventStatus(),
                event.getDescription(),
                event.getEventArtists() != null ? event.getEventArtists().stream().map(DTOMapper::toArtistSummaryDTO).toList() : Collections.emptyList()
        );
    }

    public static EventSummaryDTO toEventSummaryDTO(Event event) {
        if (event == null) {
            return null;
        }
        return new EventSummaryDTO(
                event.getEventId(),
                event.getName(),
                event.getStartDate(),
                event.getEndDate(),
                event.getImgId(),
                event.getImgUrl(),
                toLocationSummaryDTO(event.getLocation()),
                event.getEventStatus(),
                event.getDescription()
        );
    }

    public static EventSummaryDTO toEventSummaryDTO(EventArtist eventArtist) {
        if (eventArtist == null) {
            return null;
        }
        return toEventSummaryDTO(eventArtist.getEvent());
    }

    public static EventSeatDTO toEventSeatDTO(EventSeat eventSeat, EventSeatStatus dynamicStatus) {
        if (eventSeat == null) {
            return null;
        }
        Seat seat = eventSeat.getSeat();
        return new EventSeatDTO(
                eventSeat.getId(),
                dynamicStatus,
                seat != null ? seat.getRowNumber() : null,
                seat != null ? seat.getSeatNumber() : null
        );
    }

    public static LocationDTO toLocationDTO(Location location, List<Artist> artists) {
        if (location == null) {
            return null;
        }
        return new LocationDTO(
                location.getLocationId(),
                location.getName(),
                location.getStreet(),
                toCitySummaryDTO(location.getCity()),
                location.getImgId(),
                location.getImgUrl(),
                location.getDescription(),
                artists.stream().map(DTOMapper::toArtistSummaryDTO).toList()
        );
    }

    public static LocationSummaryDTO toLocationSummaryDTO(Location location) {
        if (location == null) {
            return null;
        }
        return new LocationSummaryDTO(
                location.getLocationId(),
                location.getName(),
                location.getStreet(),
                toCitySummaryDTO(location.getCity()),
                location.getImgId(),
                location.getImgUrl()
        );
    }

    public static OrderDTO toOrderDTO(Order order) {
        if (order == null) {
            return null;
        }
        User user = order.getUser();
        UserSummaryDTO userSummary = toUserSummaryDTO(user);

        List<SeatSummaryDTO> seats = order.getOrderItems() != null ? order.getOrderItems().stream()
                .map(OrderItem::getEventSeat)
                .filter(Objects::nonNull)
                .map(DTOMapper::toSeatSummaryDTO)
                .toList() : Collections.emptyList();

        return new OrderDTO(
                order.getOrderId(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                userSummary,
                seats
        );
    }

    public static OrderSummaryDTO toOrderSummaryDTO(Order order) {
        if (order == null) {
            return null;
        }
        return new OrderSummaryDTO(
                order.getOrderId(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                toUserSummaryDTO(order.getUser()),
                toEventSummaryDTO(order.getEvent())
        );
    }

    public static TicketInfoDTO toTicketInfoDTO(Ticket ticket) {
        if (ticket == null) {
            return null;
        }
        return new TicketInfoDTO(
                ticket.getTicketId(),
                toOrderSummaryDTO(ticket.getOrder()),
                ticket.getAttendeeFirstName(),
                ticket.getAttendeeLastName(),
                ticket.getAttendeeBirthdate(),
                toEventSectorSummaryDTO(ticket.getEventSector()),
                toSeatSummaryDTO(ticket.getEventSeat()),
                ticket.getStatus(),
                Boolean.TRUE.equals(ticket.getIsPersonalized())
        );
    }

    public static OrganizerDTO toOrganizerDTO(Organizer organizer) {
        if (organizer == null) {
            return null;
        }
        return new OrganizerDTO(
                organizer.getOrganizerId(),
                organizer.getShortName(),
                organizer.getFullName(),
                organizer.getImgId(),
                organizer.getImgUrl()
        );
    }

    public static OrganizerSummaryDTO toOrganizerSummaryDTO(Organizer organizer) {
        if (organizer == null) {
            return null;
        }
        return new OrganizerSummaryDTO(
                organizer.getOrganizerId(),
                organizer.getShortName(),
                organizer.getFullName(),
                organizer.getImgId(),
                organizer.getImgUrl()
        );
    }

    public static EventSectorDTO toEventSectorDTO(EventSector eventSector, List<EventSeatDTO> seats) {
        if (eventSector == null) {
            return null;
        }
        return new EventSectorDTO(
                eventSector.getEventSectorId(),
                eventSector.getSector().getName(),
                eventSector.getPrice(),
                eventSector.getSectorType(),
                eventSector.getTotalCapacity(),
                eventSector.getAvailableTickets(),
                seats
        );
    }

    public static EventSectorDTO toEventSectorDTO(EventSector eventSector) {
        if (eventSector == null) {
            return null;
        }
        return new EventSectorDTO(
                eventSector.getEventSectorId(),
                eventSector.getSector().getName(),
                eventSector.getPrice(),
                eventSector.getSectorType(),
                eventSector.getTotalCapacity(),
                eventSector.getAvailableTickets(),
                eventSector.getEventSeats() != null
                        ? eventSector.getEventSeats().stream().map(es -> DTOMapper.toEventSeatDTO(es, EventSeatStatus.FREE)).toList()
                        : Collections.emptyList()
        );
    }

    public static EventSectorSummaryDTO toEventSectorSummaryDTO(EventSector eventSector) {
        if (eventSector == null) {
            return null;
        }
        return new EventSectorSummaryDTO(
                eventSector.getEventSectorId(),
                eventSector.getSector().getName(),
                eventSector.getPrice(),
                eventSector.getSectorType(),
                eventSector.getTotalCapacity(),
                eventSector.getAvailableTickets()
        );
    }


    public static SeatDTO toSeatDTO(Seat seat) {
        if (seat == null) {
            return null;
        }
        return new SeatDTO(
                seat.getSeatId(),
                toLocationSummaryDTO(seat.getLocation()),
                seat.getSector().getName(),
                seat.getRowNumber(),
                seat.getSeatNumber()
        );
    }

    public static SeatSummaryDTO toSeatSummaryDTO(EventSeat eventSeat) {
        if (eventSeat == null) {
            return null;
        }
        Seat seat = eventSeat.getSeat();
        return new SeatSummaryDTO(
                seat != null ? seat.getSeatId() : null,
                seat != null ? seat.getRowNumber() : null,
                seat != null ? seat.getSeatNumber() : null,
                DTOMapper.toEventSectorSummaryDTO(eventSeat.getEventSector())
        );
    }

    public static UserDTO toUserDTO(User user) {
        if (user == null) {
            return null;
        }
        Long organizerId = user.getOrganizerProfile() != null ? user.getOrganizerProfile().getOrganizerId() : null;
        return new UserDTO(
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                organizerId
        );
    }

    public static UserSummaryDTO toUserSummaryDTO(User user) {
        if (user == null) {
            return null;
        }
        return new UserSummaryDTO(
                user.getUserId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail()
        );
    }

    public static CartDTO toCartDTO(Event event, List<EventSeat> eventSeats, List<EventSector> eventSectors, Map<Long, Integer> eventSectorQuantities) {
        CartDTO cartDTO = new CartDTO();
        cartDTO.setEvent(toEventSummaryDTO(event));

        List<SeatSummaryDTO> seats = new ArrayList<>();
        BigDecimal totalPrice = BigDecimal.ZERO;

        if (eventSeats != null) {
            for (EventSeat eventSeat : eventSeats) {
                BigDecimal price = eventSeat.getEventSector().getPrice();
                if (price != null) {
                    totalPrice = totalPrice.add(price);
                }
                seats.add(toSeatSummaryDTO(eventSeat));
            }
        }

        List<CartStandingItemDTO> standings = new ArrayList<>();
        if(eventSectors != null) {
            for (EventSector eventSector : eventSectors) {
                Integer quantity = eventSectorQuantities.get(eventSector.getEventSectorId());
                BigDecimal price = eventSector.getPrice();
                totalPrice = totalPrice.add(price.multiply(BigDecimal.valueOf(quantity)));
                standings.add(
                        new CartStandingItemDTO(eventSector.getEventSectorId(), eventSector.getSector().getName(), price,quantity)
                );
            }
        }

        cartDTO.setSeats(seats);
        cartDTO.setStandings(standings);
        cartDTO.setTotalAmount(totalPrice);
        return cartDTO;
    }

    public static SearchProposedDTO toSearchProposedDTO(List<Event> events, List<Artist> artists, List<Location> locations) {
        return new SearchProposedDTO(
                events.stream().map(DTOMapper::toEventSummaryDTO).toList(),
                artists.stream().map(DTOMapper::toArtistSummaryDTO).toList(),
                locations.stream().map(DTOMapper::toLocationSummaryDTO).toList()
        );
    }
}
