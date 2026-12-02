package dev.pixelwall.canvas;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class CanvasControllerTest {

    static final String BODY = "{\"x\":2,\"y\":3,\"color\":\"#E50000\"}";

    @Mock
    CanvasService service;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new CanvasController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .addFilters(new ServedByFilter())
                .build();
    }

    @Test
    void returnsCanvasWithServedByHeader() throws Exception {
        when(service.view()).thenReturn(new CanvasView(32, 5, List.of("#FFFFFF"), Map.of("1:1", "#E50000")));

        mvc.perform(get("/api/canvas"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Served-By"))
                .andExpect(jsonPath("$.size").value(32))
                .andExpect(jsonPath("$.pixels['1:1']").value("#E50000"));
    }

    @Test
    void paintsPixelAsTheUserFromTheGatewayHeader() throws Exception {
        when(service.paint(any(), eq("Nikhil"))).thenReturn(new PaintResult(2, 3, "#E50000", true, new Standing(1, 4)));

        mvc.perform(post("/api/pixel").header("X-User", "Nikhil").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.x").value(2))
                .andExpect(jsonPath("$.scored").value(true))
                .andExpect(jsonPath("$.standing.rank").value(1))
                .andExpect(jsonPath("$.standing.pixels").value(4));
    }

    @Test
    void missingUserHeaderReturnsUnauthorized() throws Exception {
        when(service.paint(any(), eq(null))).thenThrow(new MissingUserException());

        mvc.perform(post("/api/pixel").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Log in to paint"));
    }

    @Test
    void invalidPixelReturnsBadRequest() throws Exception {
        when(service.paint(any(), any())).thenThrow(new InvalidPixelException("bad pixel"));

        mvc.perform(post("/api/pixel").header("X-User", "Nikhil").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("bad pixel"));
    }

    @Test
    void cooldownReturnsTooManyRequests() throws Exception {
        when(service.paint(any(), any())).thenThrow(new CooldownException(4));

        mvc.perform(post("/api/pixel").header("X-User", "Nikhil").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "4"))
                .andExpect(jsonPath("$.retryAfterSeconds").value(4));
    }

    @Test
    void malformedJsonReturnsBadRequest() throws Exception {
        mvc.perform(post("/api/pixel").header("X-User", "Nikhil").contentType(MediaType.APPLICATION_JSON).content("not json"))
                .andExpect(status().isBadRequest());
    }
}
