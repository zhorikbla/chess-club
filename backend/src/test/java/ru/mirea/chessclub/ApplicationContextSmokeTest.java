package ru.mirea.chessclub;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import ru.mirea.chessclub.service.RegistrationService;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("test")
class ApplicationContextSmokeTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void springContextStartsWithRegistrationService() {
        assertNotNull(applicationContext.getBean(RegistrationService.class));
    }
}
