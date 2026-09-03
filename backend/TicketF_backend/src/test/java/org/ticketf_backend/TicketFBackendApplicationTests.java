package org.ticketf_backend;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import org.springframework.context.annotation.Import;
import org.ticketf_backend.config.RabbitMQTestConfig;
import org.ticketf_backend.config.RedisTestConfig;

@SpringBootTest
@ActiveProfiles("test")
@Import({RedisTestConfig.class, RabbitMQTestConfig.class})
class TicketFBackendApplicationTests {

    @Test
    void contextLoads() {
    }

}
