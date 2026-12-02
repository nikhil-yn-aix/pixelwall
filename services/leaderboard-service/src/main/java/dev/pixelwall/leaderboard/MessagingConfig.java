package dev.pixelwall.leaderboard;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Same exchange, queue and binding as canvas-service declares. Declaring twice is harmless. */
@Configuration
public class MessagingConfig {

    public static final String EXCHANGE = "pixelwall.events";
    public static final String ROUTING_KEY = "pixel.painted";
    public static final String QUEUE = "leaderboard.pixel-painted";

    @Bean
    TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    Queue leaderboardQueue() {
        return QueueBuilder.durable(QUEUE).build();
    }

    @Bean
    Binding leaderboardBinding(Queue leaderboardQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(leaderboardQueue).to(eventsExchange).with(ROUTING_KEY);
    }

    @Bean
    MessageConverter messageConverter() {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        // The sender's class name is not on our classpath, so read the body as our own PixelPainted.
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}
