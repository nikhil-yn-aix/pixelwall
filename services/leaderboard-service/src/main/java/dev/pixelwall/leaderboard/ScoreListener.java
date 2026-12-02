package dev.pixelwall.leaderboard;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** The asynchronous side: every paint event adds one point. Events queue up while this service is down. */
@Component
public class ScoreListener {

    private static final Logger log = LoggerFactory.getLogger(ScoreListener.class);
    private static final int MAX_NAME_LENGTH = 20;

    private final LeaderboardRepository repository;

    public ScoreListener(LeaderboardRepository repository) {
        this.repository = repository;
    }

    @RabbitListener(queues = MessagingConfig.QUEUE)
    public void onPixelPainted(PixelPainted event) {
        if (event == null || event.user() == null || event.user().isBlank() || event.user().length() > MAX_NAME_LENGTH) {
            log.warn("Ignoring paint event with an invalid user");
            return;
        }
        repository.increment(event.user().trim());
    }
}
