package dev.pixelwall.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    AuthService service;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new AuthController(service)).build();
    }

    @Test
    void registerReturnsCreated() throws Exception {
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"nikhil\",\"password\":\"secret1\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void registerReturnsConflictWhenTaken() throws Exception {
        doThrow(new UsernameTakenException()).when(service).register(any());

        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"nikhil\",\"password\":\"secret1\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("That username is already taken"));
    }

    @Test
    void registerReturnsBadRequestWhenInvalid() throws Exception {
        doThrow(new InvalidRegistrationException("too short")).when(service).register(any());

        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"n\",\"password\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("too short"));
    }

    @Test
    void loginReturnsToken() throws Exception {
        when(service.login(any())).thenReturn(new TokenResponse("jwt-value", "nikhil", 7200));

        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"nikhil\",\"password\":\"secret1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-value"))
                .andExpect(jsonPath("$.username").value("nikhil"));
    }

    @Test
    void loginReturnsUnauthorizedOnBadCredentials() throws Exception {
        when(service.login(any())).thenThrow(new InvalidCredentialsException());

        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"nikhil\",\"password\":\"nope\"}"))
                .andExpect(status().isUnauthorized());
    }
}
