package org.ticketf_backend.worker;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.ticketf_backend.model.Event;
import org.ticketf_backend.model.EventSector;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.status.SectorType;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class EventArchivingWorker {
    private final EventRepository eventRepository;
    private final StringRedisTemplate redisTemplate;

    @Scheduled(cron = "0 0 0 * * *")
    @Transactional
    void archivePastEvents() {
        log.info("Archiving past events...");
        LocalDateTime threshold = LocalDateTime.now().minusDays(1);
        List<Event> oldEvents = eventRepository.findByEndDateBefore(threshold);
        Map<Long, List<String>> oldEventsByCity = oldEvents.stream().collect(Collectors.groupingBy(
                event -> event.getLocation().getCity().getCityId(),
                Collectors.mapping(event -> String.valueOf(event.getEventId()), Collectors.toList())
        ));

        oldEventsByCity.forEach((cityId, eventIds) -> {
            redisTemplate.opsForZSet().remove("ranking:city:" + cityId + ":events", eventIds.toArray());
        });

        Object[] oldEventIds = oldEvents.stream()
                .map(event -> String.valueOf(event.getEventId()))
                .toArray();

        redisTemplate.opsForZSet().remove("ranking:events", oldEventIds);

        List<String> availableTicketsKeysToDelete = oldEvents.stream().flatMap(e ->
            e.getEventSectors().stream().filter( es ->
                es.getSectorType().equals(SectorType.STANDING)
            ).map( es ->  "event:" + es.getEvent().getEventId() + ":eventSectorId:" + es.getEventSectorId() + ":availableTickets")
        ).toList();

        redisTemplate.delete(availableTicketsKeysToDelete);

        int archived = eventRepository.archiveOldEvents(threshold);
        log.info("Finished. Archived {} events.", archived);
    }
}
