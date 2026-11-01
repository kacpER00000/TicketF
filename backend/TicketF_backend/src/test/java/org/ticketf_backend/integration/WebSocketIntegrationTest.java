package org.ticketf_backend.integration;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.ticketf_backend.dto.SeatStatusDTO;
import org.ticketf_backend.event.SeatLockedEvent;
import org.ticketf_backend.event.SeatUnlockedEvent;
import org.ticketf_backend.service.CustomUserDetailsService;
import org.ticketf_backend.service.JwtService;
import org.ticketf_backend.service.EventPlaceNotificationService;
import org.ticketf_backend.status.EventSeatStatus;

import java.lang.reflect.Type;
import java.util.Collections;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import org.springframework.context.annotation.Import;
import org.ticketf_backend.config.RedisTestConfig;
import org.ticketf_backend.config.RabbitMQTestConfig;
import java.util.concurrent.TimeoutException;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import({RedisTestConfig.class, RabbitMQTestConfig.class})
public class WebSocketIntegrationTest {

    @Autowired
    private EventPlaceNotificationService eventPlaceNotificationService;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @LocalServerPort
    private int port;

    private WebSocketStompClient stompClient;

    @BeforeEach
    void setUp() {
        this.stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        this.stompClient.setMessageConverter(new MappingJackson2MessageConverter());
    }

    private CompletableFuture<SeatStatusDTO> getResultKeeper() throws ExecutionException, InterruptedException, TimeoutException {
        String testEmail = "test@example.com";
        UserDetails testUser = org.springframework.security.core.userdetails.User
                .withUsername(testEmail)
                .password("password")
                .authorities("ROLE_USER")
                .build();

        when(customUserDetailsService.loadUserByUsername(testEmail)).thenReturn(testUser);

        String jwt = jwtService.generateToken(Collections.emptyMap(), testUser);

        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.setLogin("admin");
        connectHeaders.setPasscode("admin");

        WebSocketHttpHeaders webSocketHttpHeaders = new WebSocketHttpHeaders();
        webSocketHttpHeaders.add(HttpHeaders.COOKIE, "access-token="+jwt);

        CompletableFuture<SeatStatusDTO> resultKeeper = new CompletableFuture<>();

        String wsUrl = "ws://localhost:" + port + "/ws";
        StompSession stompSession = stompClient
                .connectAsync(
                        wsUrl,
                        webSocketHttpHeaders,
                        connectHeaders,
                        new StompSessionHandlerAdapter() {}
                )
                .get(5, TimeUnit.SECONDS);

        stompSession.subscribe("/topic/event.1", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return SeatStatusDTO.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, @Nullable Object payload) {
                resultKeeper.complete((SeatStatusDTO) payload);
            }
        });
        return resultKeeper;
    }

    @Test
    void shouldReceiveMessageOnSeatLockTopic() throws Exception {
        CompletableFuture<SeatStatusDTO> resultKeeper = getResultKeeper();

        Thread.sleep(200);

        SeatLockedEvent seatLockedEvent = new SeatLockedEvent(1L, 10L);
        eventPlaceNotificationService.handleSeatLocked(seatLockedEvent);

        SeatStatusDTO seatStatus = resultKeeper.get(5, TimeUnit.SECONDS);
        assertNotNull(seatStatus);
        assertEquals(10L, seatStatus.getSeatId());
        assertEquals(EventSeatStatus.RESERVED, seatStatus.getStatus());
    }

    @Test
    void shouldReceiveMessageOnSeatUnlockTopic() throws Exception {
        CompletableFuture<SeatStatusDTO> resultKeeper = getResultKeeper();

        Thread.sleep(200);

        SeatUnlockedEvent seatUnlockedEvent = new SeatUnlockedEvent(1L, 10L);
        eventPlaceNotificationService.handleSeatUnlocked(seatUnlockedEvent);

        SeatStatusDTO seatStatus = resultKeeper.get(5, TimeUnit.SECONDS);
        assertNotNull(seatStatus);
        assertEquals(10L, seatStatus.getSeatId());
        assertEquals(EventSeatStatus.FREE, seatStatus.getStatus());
    }

    @Test
    void shouldRejectConnectionWhenJwtIsInvalid() {
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.setLogin("admin");
        connectHeaders.setPasscode("admin");

        WebSocketHttpHeaders invalidWebSocketHttpHeaders = new WebSocketHttpHeaders();
        invalidWebSocketHttpHeaders.add(HttpHeaders.COOKIE, "access-token="+"invalid");

        assertThrows(ExecutionException.class, () ->
                stompClient.connectAsync("ws://localhost:" + port + "/ws", invalidWebSocketHttpHeaders, connectHeaders, new StompSessionHandlerAdapter() {})
                        .get(5, TimeUnit.SECONDS)
        );
    }
}
