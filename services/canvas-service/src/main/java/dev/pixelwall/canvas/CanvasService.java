package dev.pixelwall.canvas;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class CanvasService {

    static final List<String> PALETTE = List.of(
            "#FFFFFF", "#E4E4E4", "#888888", "#222222",
            "#FFA7D1", "#E50000", "#E59500", "#A06A42",
            "#E5D900", "#94E044", "#02BE01", "#00D3DD",
            "#0083C7", "#0000EA", "#CF6EE4", "#820080");

    private final CanvasRepository repository;
    private final LeaderboardClient leaderboard;
    private final PixelEventPublisher events;
    private final CanvasProperties properties;

    public CanvasService(CanvasRepository repository, LeaderboardClient leaderboard,
                         PixelEventPublisher events, CanvasProperties properties) {
        this.repository = repository;
        this.leaderboard = leaderboard;
        this.events = events;
        this.properties = properties;
    }

    public CanvasView view() {
        return new CanvasView(properties.gridSize(), properties.cooldownSeconds(), PALETTE, repository.pixels());
    }

    /** The user comes from the gateway, which has already verified the token. */
    public PaintResult paint(PixelRequest request, String user) {
        if (user == null || user.isBlank()) {
            throw new MissingUserException();
        }
        validate(request);
        String color = request.color().toUpperCase();
        String cooldownKey = user.toLowerCase();
        if (!repository.startCooldown(cooldownKey, properties.cooldownSeconds())) {
            throw new CooldownException(Math.max(1, repository.cooldownRemaining(cooldownKey)));
        }
        repository.paint(request.x(), request.y(), color);
        boolean scored = events.publish(new PixelPainted(user, request.x(), request.y(), color, Instant.now()));
        Standing standing = leaderboard.standing(user).orElse(null);
        return new PaintResult(request.x(), request.y(), color, scored, standing);
    }

    private void validate(PixelRequest request) {
        if (request == null || request.x() == null || request.y() == null) {
            throw new InvalidPixelException("x and y are required");
        }
        int size = properties.gridSize();
        if (request.x() < 0 || request.x() >= size || request.y() < 0 || request.y() >= size) {
            throw new InvalidPixelException("x and y must be between 0 and " + (size - 1));
        }
        if (request.color() == null || !PALETTE.contains(request.color().toUpperCase())) {
            throw new InvalidPixelException("color must be one of the palette colors");
        }
    }
}
