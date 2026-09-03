package org.ticketf_backend.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration
public class RabbitMQTestConfig {

    private static final String USERNAME = "admin";
    private static final String PASSWORD = "admin";

    @Bean
    public RabbitMQContainer rabbitMQContainer() {
        RabbitMQContainer rabbitMQContainer = new RabbitMQContainer(DockerImageName.parse("rabbitmq:3.7.25-management-alpine"))
                .withAdminUser(USERNAME)
                .withAdminPassword(PASSWORD)
                .withExposedPorts(5672, 61613);
        rabbitMQContainer.start();
        try {
            rabbitMQContainer.execInContainer("rabbitmq-plugins", "enable", "rabbitmq_stomp");
        } catch (Exception e) {
            throw new RuntimeException("Failed to enable rabbitmq_stomp plugin", e);
        }
        return rabbitMQContainer;
    }

    @Bean
    public DynamicPropertyRegistrar rabbitMQDynamicPropertySource(RabbitMQContainer rabbitMQContainer) {
        return registry -> {
            registry.add("spring.rabbitmq.host", rabbitMQContainer::getHost);
            registry.add("spring.rabbitmq.port", rabbitMQContainer::getAmqpPort);
            registry.add("spring.rabbitmq.username", () -> USERNAME);
            registry.add("spring.rabbitmq.password", () -> PASSWORD);
            registry.add("spring.rabbitmq.stomp.port", () -> rabbitMQContainer.getMappedPort(61613));
        };
    }
}