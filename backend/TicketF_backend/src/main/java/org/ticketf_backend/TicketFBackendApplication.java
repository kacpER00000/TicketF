package org.ticketf_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class TicketFBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(TicketFBackendApplication.class, args);
    }

}
