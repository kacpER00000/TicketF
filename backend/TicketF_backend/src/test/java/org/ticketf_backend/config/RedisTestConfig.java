package org.ticketf_backend.config;

import com.redis.testcontainers.RedisContainer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration
public class RedisTestConfig {

    @Bean
    public RedisContainer redisContainer() {
        RedisContainer redisContainer = new RedisContainer(DockerImageName.parse("redis:6.2.6"));
        redisContainer.start();
        return redisContainer;
    }

    @Bean
    public DynamicPropertyRegistrar redisProperties(RedisContainer redisContainer) {
        return registry -> {
            registry.add("spring.data.redis.host", redisContainer::getHost);
            registry.add("spring.data.redis.port", redisContainer::getFirstMappedPort);
        };
    }

}
