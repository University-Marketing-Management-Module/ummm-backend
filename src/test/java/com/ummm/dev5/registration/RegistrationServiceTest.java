package com.ummm.dev5.registration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

import com.ummm.dev4.application.api.ApplicationApi;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.registration.dto.RegistrationUpdateRequest;
import com.ummm.dev5.registration.entity.Registration;
import com.ummm.dev5.registration.repository.RegistrationRepository;
import com.ummm.dev5.registration.service.RegistrationService;
import com.ummm.shared.events.Events;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

class RegistrationServiceTest {
    // Fakes, so no database is needed
    private final RegistrationRepository repo = mock(RegistrationRepository.class);
    private final ApplicationApi applications = mock(ApplicationApi.class);
    private final AuditApi audit = mock(AuditApi.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final RegistrationService service = new RegistrationService(repo, applications, audit, events);

    @BeforeEach
    void signIn() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("staff", null));
    }

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void start_saves_a_new_registration() {
        when(applications.get(5L)).thenReturn(new ApplicationApi.ApplicationDto(5L, "ENQ-1", "PAID", "VERIFIED"));
        when(repo.save(any(Registration.class))).thenAnswer(i -> i.getArgument(0));

        service.start(5L);

        verify(repo).save(any(Registration.class));
        verify(audit).log("system", "REGISTRATION_STARTED", "APPLICATION", "ENQ-1", "");
    }

    @Test
    void start_twice_does_not_create_a_duplicate() {
        Registration existing = mock(Registration.class);
        when(existing.getId()).thenReturn(10L);

        when(repo.findByApplicationId(anyLong()))
                .thenReturn(Optional.of(existing));

        Long result = service.start(5L);

        assertEquals(10L, result);

        verify(repo).findByApplicationId(5L);
        verify(repo, never()).save(any(Registration.class));
        verifyNoInteractions(applications);
        verifyNoInteractions(audit);
    }

    @Test
    void first_iit_id_publishes_the_event() {
        when(repo.findByApplicationId(5L)).thenReturn(Optional.of(new Registration(5L, "ENQ-1")));

        service.update(5L, new RegistrationUpdateRequest(true, " IIT-1 ", null));

        verify(events).publishEvent(new Events.StudentRegistered(5L, "ENQ-1", "IIT-1"));
    }

    @Test
    void iit_id_cannot_be_replaced() {
        Registration existing = new Registration(5L, "ENQ-1");
        existing.update(null, "IIT-1", null);
        when(repo.findByApplicationId(5L)).thenReturn(Optional.of(existing));

        assertThrows(ResponseStatusException.class,
                () -> service.update(5L, new RegistrationUpdateRequest(null, "IIT-2", null)));
        verifyNoInteractions(events);
    }

    @Test
    void unknown_application_is_not_found() {
        assertThrows(ResponseStatusException.class, () -> service.get(99L));
    }
}
