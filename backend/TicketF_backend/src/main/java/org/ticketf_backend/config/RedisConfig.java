package org.ticketf_backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.listener.KeyExpirationEventMessageListener;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.scripting.support.ResourceScriptSource;

@Configuration
public class RedisConfig {
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());
        return template;
    }

    @Bean
    public KeyExpirationEventMessageListener redisKeyExpirationListener(RedisMessageListenerContainer listenerContainer) {
        return new KeyExpirationEventMessageListener(listenerContainer);
    }

    @Bean
    public RedisScript<String> addToCartScript() {
        ResourceScriptSource scriptSource = new ResourceScriptSource(new ClassPathResource("scripts/addtocart.lua"));
        return RedisScript.of(scriptSource.getResource(), String.class);
    }

    @Bean
    public RedisScript<String> removeSeatFromCartScript(){
        ResourceScriptSource scriptSource = new ResourceScriptSource(new ClassPathResource("scripts/removeSeatFromCart.lua"));
        return RedisScript.of(scriptSource.getResource(), String.class);
    }

    @Bean
    public RedisScript<String> removeStandingFromCartScript(){
        ResourceScriptSource scriptSource = new ResourceScriptSource(new ClassPathResource("scripts/removeStandingFromCart.lua"));
        return RedisScript.of(scriptSource.getResource(), String.class);
    }
}
