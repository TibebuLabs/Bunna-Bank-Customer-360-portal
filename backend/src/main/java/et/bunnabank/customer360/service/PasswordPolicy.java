package et.bunnabank.customer360.service;

import et.bunnabank.customer360.exception.ApiException;
import org.springframework.http.HttpStatus;

/**
 * Password rules used whenever a user chooses a password through the API.
 * Seeded demo passwords are written directly and do not pass through here.
 */
public final class PasswordPolicy {

    private PasswordPolicy() {
    }

    public static void validate(String password) {
        if (password == null || password.length() < 8) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must be at least 8 characters long");
        }
        boolean upper = password.chars().anyMatch(Character::isUpperCase);
        boolean lower = password.chars().anyMatch(Character::isLowerCase);
        boolean digit = password.chars().anyMatch(Character::isDigit);

        if (!upper || !lower || !digit) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Password must include an upper case letter, a lower case letter and a number"
            );
        }
    }
}
