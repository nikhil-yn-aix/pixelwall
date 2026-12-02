package dev.pixelwall.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    UserRepository users;

    TokenService tokens = new TokenService(new AuthProperties("test-secret-test-secret-test-secret-123", 5));
    AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, tokens);
    }

    @Test
    void registersWithHashedPassword() {
        when(users.create(eq("nikhil"), anyString())).thenReturn(true);

        service.register(new Credentials(" nikhil ", "secret1"));

        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(users).create(eq("nikhil"), hash.capture());
        assertThat(hash.getValue()).isNotEqualTo("secret1");
        assertThat(new BCryptPasswordEncoder().matches("secret1", hash.getValue())).isTrue();
    }

    @Test
    void rejectsTakenUsername() {
        when(users.create(eq("nikhil"), anyString())).thenReturn(false);

        assertThatThrownBy(() -> service.register(new Credentials("nikhil", "secret1")))
                .isInstanceOf(UsernameTakenException.class);
    }

    @Test
    void rejectsBadUsernamesAndPasswords() {
        assertThatThrownBy(() -> service.register(new Credentials("ab", "secret1"))).isInstanceOf(InvalidRegistrationException.class);
        assertThatThrownBy(() -> service.register(new Credentials("has space", "secret1"))).isInstanceOf(InvalidRegistrationException.class);
        assertThatThrownBy(() -> service.register(new Credentials("x".repeat(21), "secret1"))).isInstanceOf(InvalidRegistrationException.class);
        assertThatThrownBy(() -> service.register(new Credentials("nikhil", "short"))).isInstanceOf(InvalidRegistrationException.class);
        assertThatThrownBy(() -> service.register(new Credentials("nikhil", "x".repeat(73)))).isInstanceOf(InvalidRegistrationException.class);
        assertThatThrownBy(() -> service.register(new Credentials(null, null))).isInstanceOf(InvalidRegistrationException.class);
        assertThatThrownBy(() -> service.register(null)).isInstanceOf(InvalidRegistrationException.class);
        verify(users, never()).create(anyString(), anyString());
    }

    @Test
    void loginReturnsTokenForCorrectPassword() {
        String hash = new BCryptPasswordEncoder().encode("secret1");
        when(users.find("nikhil")).thenReturn(Optional.of(new UserRepository.User("Nikhil", hash)));

        TokenResponse response = service.login(new Credentials("nikhil", "secret1"));

        assertThat(response.username()).isEqualTo("Nikhil");
        assertThat(response.token()).isNotBlank();
        assertThat(response.expiresInSeconds()).isEqualTo(300);
    }

    @Test
    void loginRejectsWrongPassword() {
        String hash = new BCryptPasswordEncoder().encode("secret1");
        when(users.find("nikhil")).thenReturn(Optional.of(new UserRepository.User("nikhil", hash)));

        assertThatThrownBy(() -> service.login(new Credentials("nikhil", "wrong-password")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void loginRejectsUnknownUser() {
        when(users.find("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new Credentials("ghost", "secret1")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void loginRejectsMissingFields() {
        assertThatThrownBy(() -> service.login(new Credentials(null, "x"))).isInstanceOf(InvalidCredentialsException.class);
        assertThatThrownBy(() -> service.login(null)).isInstanceOf(InvalidCredentialsException.class);
    }
}
