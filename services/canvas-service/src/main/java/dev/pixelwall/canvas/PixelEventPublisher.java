package dev.pixelwall.canvas;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class PixelEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(PixelEventPublisher.class);

    private final RabbitTemplate rabbit;

    public PixelEventPublisher(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    /** Fire and forget. Returns false when the broker could not take the event, the pixel is kept either way. */
    public boolean publish(PixelPainted event) {
        try {
            rabbit.convertAndSend(MessagingConfig.EXCHANGE, MessagingConfig.ROUTING_KEY, event);
            return true;
        } catch (AmqpException e) {
            log.warn("Message broker unavailable, pixel kept without a score: {}", e.getMessage());
            return false;
        }
    }
}
