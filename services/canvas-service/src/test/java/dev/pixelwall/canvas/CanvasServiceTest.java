package dev.pixelwall.canvas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CanvasServiceTest {

    @Mock
    CanvasRepository repository;

    @Mock
    LeaderboardClient leaderboard;

    @Mock
    PixelEventPublisher events;

    CanvasService service;

    @BeforeEach
    void setUp() {
        service = new CanvasService(repository, leaderboard, events, new CanvasProperties(32, 5, "http://unused"));
    }

    @Test
    void paintsPixelPublishesEventAndReturnsStanding() {
        when(repository.startCooldown("nikhil", 5)).thenReturn(true);
        when(events.publish(any())).thenReturn(true);
        when(leaderboard.standing("Nikhil")).thenReturn(Optional.of(new Standing(2, 9)));

        PaintResult result = service.paint(new PixelRequest(3, 4, "#e50000"), "Nikhil");

        assertThat(result).isEqualTo(new PaintResult(3, 4, "#E50000", true, new Standing(2, 9)));
        verify(repository).paint(3, 4, "#E50000");
        ArgumentCaptor<PixelPainted> event = ArgumentCaptor.forClass(PixelPainted.class);
        verify(events).publish(event.capture());
        assertThat(event.getValue().user()).isEqualTo("Nikhil");
        assertThat(event.getValue().x()).isEqualTo(3);
        assertThat(event.getValue().color()).isEqualTo("#E50000");
    }

    @Test
    void keepsPixelWhenLeaderboardIsDown() {
        when(repository.startCooldown("praneel", 5)).thenReturn(true);
        when(events.publish(any())).thenReturn(true);
        when(leaderboard.standing("Praneel")).thenReturn(Optional.empty());

        PaintResult result = service.paint(new PixelRequest(0, 0, "#FFFFFF"), "Praneel");

        assertThat(result.standing()).isNull();
        assertThat(result.scored()).isTrue();
        verify(repository).paint(0, 0, "#FFFFFF");
    }

    @Test
    void keepsPixelWhenBrokerIsDown() {
        when(repository.startCooldown("praneel", 5)).thenReturn(true);
        when(events.publish(any())).thenReturn(false);
        when(leaderboard.standing("Praneel")).thenReturn(Optional.empty());

        PaintResult result = service.paint(new PixelRequest(0, 0, "#FFFFFF"), "Praneel");

        assertThat(result.scored()).isFalse();
        verify(repository).paint(0, 0, "#FFFFFF");
    }

    @Test
    void rejectsPaintDuringCooldown() {
        when(repository.startCooldown("nikhil", 5)).thenReturn(false);
        when(repository.cooldownRemaining("nikhil")).thenReturn(3L);

        assertThatThrownBy(() -> service.paint(new PixelRequest(1, 1, "#E50000"), "Nikhil"))
                .isInstanceOfSatisfying(CooldownException.class, e -> assertThat(e.getRetryAfterSeconds()).isEqualTo(3));
        verify(repository, never()).paint(anyInt(), anyInt(), anyString());
        verify(events, never()).publish(any());
    }

    @Test
    void cooldownIsCaseInsensitive() {
        when(repository.startCooldown("nikhil", 5)).thenReturn(false);
        when(repository.cooldownRemaining("nikhil")).thenReturn(0L);

        assertThatThrownBy(() -> service.paint(new PixelRequest(1, 1, "#E50000"), "NIKHIL"))
                .isInstanceOfSatisfying(CooldownException.class, e -> assertThat(e.getRetryAfterSeconds()).isEqualTo(1));
    }

    @Test
    void rejectsMissingUser() {
        assertThatThrownBy(() -> service.paint(new PixelRequest(1, 1, "#E50000"), null)).isInstanceOf(MissingUserException.class);
        assertThatThrownBy(() -> service.paint(new PixelRequest(1, 1, "#E50000"), "  ")).isInstanceOf(MissingUserException.class);
        verify(repository, never()).startCooldown(anyString(), anyInt());
    }

    @Test
    void rejectsOutOfBoundsPixel() {
        assertThatThrownBy(() -> service.paint(new PixelRequest(32, 0, "#E50000"), "Nikhil"))
                .isInstanceOf(InvalidPixelException.class);
        assertThatThrownBy(() -> service.paint(new PixelRequest(0, -1, "#E50000"), "Nikhil"))
                .isInstanceOf(InvalidPixelException.class);
    }

    @Test
    void rejectsMissingCoordinates() {
        assertThatThrownBy(() -> service.paint(new PixelRequest(null, 0, "#E50000"), "Nikhil"))
                .isInstanceOf(InvalidPixelException.class);
        assertThatThrownBy(() -> service.paint(null, "Nikhil")).isInstanceOf(InvalidPixelException.class);
    }

    @Test
    void rejectsColorOutsidePalette() {
        assertThatThrownBy(() -> service.paint(new PixelRequest(1, 1, "#123456"), "Nikhil"))
                .isInstanceOf(InvalidPixelException.class);
        assertThatThrownBy(() -> service.paint(new PixelRequest(1, 1, null), "Nikhil"))
                .isInstanceOf(InvalidPixelException.class);
    }

    @Test
    void viewExposesSizePaletteAndPixels() {
        when(repository.pixels()).thenReturn(Map.of("1:2", "#E50000"));

        CanvasView view = service.view();

        assertThat(view.size()).isEqualTo(32);
        assertThat(view.palette()).hasSize(16);
        assertThat(view.pixels()).containsEntry("1:2", "#E50000");
    }
}
