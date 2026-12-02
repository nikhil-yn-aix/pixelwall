package dev.pixelwall.leaderboard;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ScoreListenerTest {

    @Mock
    LeaderboardRepository repository;

    ScoreListener listener;

    @BeforeEach
    void setUp() {
        listener = new ScoreListener(repository);
    }

    @Test
    void paintEventAddsOnePoint() {
        listener.onPixelPainted(new PixelPainted(" Nikhil ", 1, 2, "#E50000", Instant.now()));

        verify(repository).increment("Nikhil");
    }

    @Test
    void invalidEventsAreIgnored() {
        listener.onPixelPainted(null);
        listener.onPixelPainted(new PixelPainted(null, 1, 2, "#E50000", Instant.now()));
        listener.onPixelPainted(new PixelPainted("  ", 1, 2, "#E50000", Instant.now()));
        listener.onPixelPainted(new PixelPainted("x".repeat(21), 1, 2, "#E50000", Instant.now()));

        verify(repository, never()).increment(anyString());
    }
}
