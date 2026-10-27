package org.ticketf_backend.config;

import com.redis.testcontainers.RedisContainer;
import org.springframework.beans.factory.BeanFactoryInitializer;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration
public class RedisTestConfig {

    @Bean
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static BeanFactoryPostProcessor earlyDynamicPropertyRegistrarInitializer() {
        return beanFactory -> {
            String beanName = "org.springframework.test.context.support.internalDynamicPropertyRegistrarBeanInitializer";
            if (beanFactory.containsBean(beanName)) {
                BeanFactoryInitializer initializer = beanFactory.getBean(beanName, BeanFactoryInitializer.class);
                initializer.initialize(beanFactory);
            }
        };
    }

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
