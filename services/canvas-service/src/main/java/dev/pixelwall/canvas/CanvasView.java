package dev.pixelwall.canvas;

import java.util.List;
import java.util.Map;

public record CanvasView(int size, int cooldownSeconds, List<String> palette, Map<String, String> pixels) {
}
