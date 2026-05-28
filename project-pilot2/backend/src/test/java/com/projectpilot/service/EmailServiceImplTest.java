package com.projectpilot.service;

import com.projectpilot.service.impl.EmailServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class EmailServiceImplTest {

    @Mock
    private JavaMailSender mailSender;

    @Test
    void sendSimple_mailNotConfigured_noThrow() {
        EmailServiceImpl svc = new EmailServiceImpl();
        setField(svc, "from", "");
        assertDoesNotThrow(() -> svc.sendSimple("a@b.com", "sub", "text"));
    }

    @Test
    void sendSimple_sendsMail_whenConfigured() {
        EmailServiceImpl svc = new EmailServiceImpl();
        setField(svc, "mailSender", mailSender);
        setField(svc, "from", "noreply@example.com");

        svc.sendSimple("a@b.com", "sub", "text");

        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    private static void setField(Object target, String fieldName, Object value) {
        try {
            java.lang.reflect.Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}

