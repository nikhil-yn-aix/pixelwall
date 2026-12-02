package dev.pixelwall.auth;

import java.util.regex.Pattern;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_-]{3,20}$");
    private static final int MIN_PASSWORD = 6;
    private static final int MAX_PASSWORD = 72;

    private final UserRepository users;
    private final TokenService tokens;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final String decoyHash = encoder.encode("decoy-password");

    public AuthService(UserRepository users, TokenService tokens) {
        this.users = users;
        this.tokens = tokens;
    }

    public void register(Credentials credentials) {
        String username = credentials == null || credentials.username() == null ? "" : credentials.username().trim();
        String password = credentials == null || credentials.password() == null ? "" : credentials.password();
        if (!USERNAME.matcher(username).matches()) {
            throw new InvalidRegistrationException("username must be 3 to 20 letters, numbers, dashes or underscores");
        }
        if (password.length() < MIN_PASSWORD || password.length() > MAX_PASSWORD) {
            throw new InvalidRegistrationException("password must be " + MIN_PASSWORD + " to " + MAX_PASSWORD + " characters");
        }
        if (!users.create(username, encoder.encode(password))) {
            throw new UsernameTakenException();
        }
    }

    public TokenResponse login(Credentials credentials) {
        if (credentials == null || credentials.username() == null || credentials.password() == null) {
            throw new InvalidCredentialsException();
        }
        var user = users.find(credentials.username().trim());
        // Always run one bcrypt check so an unknown user takes as long as a wrong password.
        String hash = user.map(UserRepository.User::passwordHash).orElse(decoyHash);
        boolean matches = encoder.matches(credentials.password(), hash);
        if (user.isEmpty() || !matches) {
            throw new InvalidCredentialsException();
        }
        return tokens.issue(user.get().username());
    }
}
