package dev.pixelwall.canvas;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The exchange, queue and binding are declared here and in leaderboard-service. Declaring is idempotent,
 * and it means events are kept even if canvas-service starts before leaderboard-service ever has.
 */
@Configuration
public class MessagingConfig {

    public static final String EXCHANGE = "pixelwall.events";
    public static final String ROUTING_KEY = "pixel.painted";
    public static final String LEADERBOARD_QUEUE = "leaderboard.pixel-painted";

    @Bean
    TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    Queue leaderboardQueue() {
        return QueueBuilder.durable(LEADERBOARD_QUEUE).build();
    }

    @Bean
    Binding leaderboardBinding(Queue leaderboardQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(leaderboardQueue).to(eventsExchange).with(ROUTING_KEY);
    }

    @Bean
    MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
