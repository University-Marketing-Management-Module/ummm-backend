package com.ummm.dev4.marketing.service;

import com.ummm.dev4.marketing.dto.EventRequest;
import com.ummm.dev4.marketing.dto.EventResponse;
import com.ummm.dev4.marketing.dto.ParticipantResponse;
import com.ummm.dev4.marketing.entity.Event;
import com.ummm.dev4.marketing.entity.EventParticipant;
import com.ummm.dev4.marketing.repository.EventParticipantRepository;
import com.ummm.dev4.marketing.repository.EventRepository;
import com.ummm.dev5.audit.api.AuditApi;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// Tests the event rules: required fields, programme codes, registration, attendance.
@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    private static final LocalDate DAY = LocalDate.of(2027, 1, 15);

    @Mock private EventRepository eventRepository;
    @Mock private EventParticipantRepository participantRepository;
    @Mock private AuditApi auditApi;

    private EventService service() {
        return new EventService(eventRepository, participantRepository, auditApi);
    }

    private static EventRequest request(String name, List<String> programmes) {
        return new EventRequest(name, DAY, "  Colombo  ", "  About  ", programmes);
    }

    private static int status(ResponseStatusException e) {
        return e.getStatusCode().value();
    }

    // Text is trimmed, programme codes are cleaned, and the change is written to the audit log.
    @Test
    void createTrimsTextCleansProgrammesAndAudits() {
        EventResponse response = service().create(
                request("  Open Day ", List.of("BSC-CS", " BSC-IT ", "BSC-CS", " ")), "staff1");

        ArgumentCaptor<Event> saved = ArgumentCaptor.forClass(Event.class);
        verify(eventRepository).save(saved.capture());
        assertEquals("Open Day", saved.getValue().getName());
        assertEquals(DAY, saved.getValue().getEventDate());
        assertEquals("Colombo", saved.getValue().getLocation());
        assertEquals("About", saved.getValue().getDescription());
        assertEquals("BSC-CS,BSC-IT", saved.getValue().getProgrammeCodes());
        assertEquals(List.of("BSC-CS", "BSC-IT"), response.programmeCodes());
        verify(auditApi).log(eq("staff1"), eq("EVENT_CREATED"), eq("EVENT"), anyString(), anyString());
    }

    @Test
    void createWithBlankNameIsRejected() {
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service().create(request("   ", null), "staff1"));

        assertEquals(400, status(e));
        verify(eventRepository, never()).save(any());
    }

    @Test
    void programmeCodeWithACommaIsRejected() {
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service().create(request("Fair", List.of("A,B")), "staff1"));

        assertEquals(400, status(e));
    }

    @Test
    void programmeCodeListThatIsTooLongIsRejected() {
        List<String> many = java.util.stream.IntStream.range(0, 200).mapToObj(i -> "PROG-" + i).toList();

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service().create(request("Fair", many), "staff1"));

        assertEquals(400, status(e));
    }

    @Test
    void programmeCodesJoinAndSplitRoundTrip() {
        assertNull(EventService.joinProgrammeCodes(null));
        assertNull(EventService.joinProgrammeCodes(List.of(" ", "")));
        assertEquals("A,B", EventService.joinProgrammeCodes(List.of("A", "B", "A")));
        assertEquals(List.of(), EventService.splitProgrammeCodes(null));
        assertEquals(List.of(), EventService.splitProgrammeCodes("  "));
        assertEquals(List.of("A", "B"), EventService.splitProgrammeCodes("A, B"));
    }

    @Test
    void updateChangesTheFields() {
        Event event = new Event("Old", LocalDate.of(2026, 1, 1));
        when(eventRepository.findById(5L)).thenReturn(Optional.of(event));

        service().update(5L, request("New name", List.of("BSC-CS")), "staff1");

        assertEquals("New name", event.getName());
        assertEquals(DAY, event.getEventDate());
        assertEquals("BSC-CS", event.getProgrammeCodes());
        verify(eventRepository).save(event);
        verify(auditApi).log(eq("staff1"), eq("EVENT_UPDATED"), eq("EVENT"), eq("null"), anyString());
    }

    @Test
    void getUnknownEventIs404() {
        when(eventRepository.findById(9L)).thenReturn(Optional.empty());

        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> service().get(9L));

        assertEquals(404, status(e));
    }

    // The event shows how many registered and how many attended.
    @Test
    void getShowsRegisteredAndAttendedCounts() {
        Event event = new Event("Fair", DAY);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(participantRepository.countByEventId(any())).thenReturn(10L);
        when(participantRepository.countByEventIdAndAttendedTrue(any())).thenReturn(6L);

        EventResponse response = service().get(1L);

        assertEquals(10L, response.registeredCount());
        assertEquals(6L, response.attendedCount());
    }

    @Test
    void registerSavesTheParticipantAndAudits() {
        when(eventRepository.findById(1L)).thenReturn(Optional.of(new Event("Fair", DAY)));
        when(participantRepository.existsByEventIdAndRefNo(1L, "ENQ-1043")).thenReturn(false);

        ParticipantResponse response = service().register(1L, " ENQ-1043 ", "staff1");

        ArgumentCaptor<EventParticipant> saved = ArgumentCaptor.forClass(EventParticipant.class);
        verify(participantRepository).save(saved.capture());
        assertEquals("ENQ-1043", saved.getValue().getRefNo());
        assertFalse(saved.getValue().isAttended());
        assertEquals("ENQ-1043", response.refNo());
        verify(auditApi).log(eq("staff1"), eq("EVENT_PARTICIPANT_ADDED"), eq("EVENT"), eq("1"), anyString());
    }

    @Test
    void registerTwiceIs409() {
        when(eventRepository.findById(1L)).thenReturn(Optional.of(new Event("Fair", DAY)));
        when(participantRepository.existsByEventIdAndRefNo(1L, "ENQ-1043")).thenReturn(true);

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service().register(1L, "ENQ-1043", "staff1"));

        assertEquals(409, status(e));
        verify(participantRepository, never()).save(any());
    }

    // Two staff registering the same person together: the database refuses the second one.
    @Test
    void registerRaceIs409() {
        when(eventRepository.findById(1L)).thenReturn(Optional.of(new Event("Fair", DAY)));
        when(participantRepository.save(any())).thenThrow(new DataIntegrityViolationException("duplicate"));

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service().register(1L, "ENQ-1043", "staff1"));

        assertEquals(409, status(e));
    }

    @Test
    void registerForUnknownEventIs404() {
        when(eventRepository.findById(9L)).thenReturn(Optional.empty());

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service().register(9L, "ENQ-1043", "staff1"));

        assertEquals(404, status(e));
    }

    @Test
    void registerWithBlankReferenceIs400() {
        when(eventRepository.findById(1L)).thenReturn(Optional.of(new Event("Fair", DAY)));

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service().register(1L, "  ", "staff1"));

        assertEquals(400, status(e));
    }

    @Test
    void attendanceCanBeMarked() {
        EventParticipant participant = new EventParticipant(1L, "ENQ-1043");
        when(eventRepository.findById(1L)).thenReturn(Optional.of(new Event("Fair", DAY)));
        when(participantRepository.findByEventIdAndRefNo(1L, "ENQ-1043")).thenReturn(Optional.of(participant));

        ParticipantResponse response = service().setAttendance(1L, "ENQ-1043", true, "staff1");

        assertTrue(participant.isAttended());
        assertTrue(response.attended());
        verify(participantRepository).save(participant);
        verify(auditApi).log(eq("staff1"), eq("EVENT_ATTENDANCE_UPDATED"), eq("EVENT"), eq("1"), anyString());
    }

    @Test
    void attendanceOfSomeoneNotRegisteredIs404() {
        when(eventRepository.findById(1L)).thenReturn(Optional.of(new Event("Fair", DAY)));
        when(participantRepository.findByEventIdAndRefNo(1L, "ENQ-9")).thenReturn(Optional.empty());

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service().setAttendance(1L, "ENQ-9", true, "staff1"));

        assertEquals(404, status(e));
    }

    @Test
    void participantsOfUnknownEventIs404() {
        when(eventRepository.findById(9L)).thenReturn(Optional.empty());

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service().participants(9L));

        assertEquals(404, status(e));
    }
}