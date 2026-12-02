package dev.pixelwall.canvas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

@ExtendWith(MockitoExtension.class)
class PixelEventPublisherTest {

    static final PixelPainted EVENT = new PixelPainted("Nikhil", 3, 4, "#E50000", Instant.parse("2026-01-01T00:00:00Z"));

    @Mock
    RabbitTemplate rabbit;

    @Test
    void publishesToTheEventsExchange() {
        boolean published = new PixelEventPublisher(rabbit).publish(EVENT);

        assertThat(published).isTrue();
        verify(rabbit).convertAndSend("pixelwall.events", "pixel.painted", EVENT);
    }

    @Test
    void returnsFalseWhenTheBrokerIsDown() {
        doThrow(new AmqpConnectException(new java.net.ConnectException("refused")))
                .when(rabbit).convertAndSend(eq("pixelwall.events"), eq("pixel.painted"), any(PixelPainted.class));

        assertThat(new PixelEventPublisher(rabbit).publish(EVENT)).isFalse();
    }
}
