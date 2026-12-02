package dev.pixelwall.auth;

class InvalidCredentialsException extends RuntimeException {

    InvalidCredentialsException() {
        super("Wrong username or password");
    }
}

class InvalidRegistrationException extends RuntimeException {

    InvalidRegistrationException(String message) {
        super(message);
    }
}

class UsernameTakenException extends RuntimeException {

    UsernameTakenException() {
        super("That username is already taken");
    }
}
