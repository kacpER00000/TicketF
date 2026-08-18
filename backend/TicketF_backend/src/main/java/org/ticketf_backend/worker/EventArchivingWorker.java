package org.ticketf_backend.worker;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.ticketf_backend.repository.EventRepository;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class EventArchivingWorker {
    private final EventRepository eventRepository;

    @Scheduled(cron = "0 0 0 * * *")
    @Transactional
    void archivePastEvents() {
        log.info("Archiving past events...");
        LocalDateTime threshold = LocalDateTime.now().minusDays(1);
        int archived = eventRepository.archiveOldEvents(threshold);
        log.info("Finished. Archived {} events.", archived);
    }
}
