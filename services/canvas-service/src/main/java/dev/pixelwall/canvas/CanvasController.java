package dev.pixelwall.canvas;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CanvasController {

    private final CanvasService service;

    public CanvasController(CanvasService service) {
        this.service = service;
    }

    @GetMapping("/canvas")
    public CanvasView canvas() {
        return service.view();
    }

    @PostMapping("/pixel")
    public PaintResult pixel(@RequestBody PixelRequest request,
                             @RequestHeader(value = "X-User", required = false) String user) {
        return service.paint(request, user);
    }
}
