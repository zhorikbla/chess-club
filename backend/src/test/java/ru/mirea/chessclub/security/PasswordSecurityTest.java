package ru.mirea.chessclub.security;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import ru.mirea.chessclub.dto.ChangePasswordRequest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordSecurityTest {

    @Test
    void changePasswordPolicyRejectsEightCharactersAndAcceptsTwelve() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            ChangePasswordRequest shortPassword = new ChangePasswordRequest(
                    "temporary",
                    "12345678"
            );
            ChangePasswordRequest allowedPassword = new ChangePasswordRequest(
                    "temporary",
                    "ChessClub2027!"
            );

            assertFalse(validator.validate(shortPassword).isEmpty());
            assertTrue(validator.validate(allowedPassword).isEmpty());
        }
    }

    @Test
    void bcryptStoresHashInsteadOfPlainTextAndCanVerifyIt() {
        String rawPassword = "ChessClub2027!";
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        String passwordHash = encoder.encode(rawPassword);

        assertNotEquals(rawPassword, passwordHash);
        assertTrue(encoder.matches(rawPassword, passwordHash));
    }
}
