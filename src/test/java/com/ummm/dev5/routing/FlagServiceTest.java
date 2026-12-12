package com.ummm.dev5.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.entity.EnquiryFlag;
import com.ummm.dev5.routing.enums.FlagStatus;
import com.ummm.dev5.routing.repository.EnquiryFlagRepository;
import com.ummm.dev5.routing.service.FlagService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** Unit tests for raising shared-contact flags. ENQ-11. */
class FlagServiceTest {

    private final EnquiryFlagRepository flags = mock(EnquiryFlagRepository.class);
    private final AuditApi audit = mock(AuditApi.class);
    private final FlagService service = new FlagService(flags, audit);

    @Test
    void ENQ11_raise_saves_open_flag_and_audits() {
        EnquiryFlag saved = mock(EnquiryFlag.class);
        when(saved.getId()).thenReturn(7L);
        when(flags.save(any(EnquiryFlag.class))).thenReturn(saved);

        Long id = service.raise("ENQ-1", "ENQ-2", " same phone ");

        assertEquals(7L, id);
        ArgumentCaptor<EnquiryFlag> c = ArgumentCaptor.forClass(EnquiryFlag.class);
        verify(flags).save(c.capture());
        assertEquals("ENQ-1", c.getValue().getRefNo());
        assertEquals("ENQ-2", c.getValue().getOtherRefNo());
        assertEquals("same phone", c.getValue().getReason());
        assertEquals(FlagStatus.OPEN, c.getValue().getStatus());
        verify(audit).log(eq("system"), eq("FLAG_RAISED"), eq("ENQUIRY"), eq("ENQ-1"), anyString());
    }

    @Test
    void ENQ11_same_pair_in_reverse_order_returns_existing_open_flag() {
        EnquiryFlag existing = mock(EnquiryFlag.class);
        when(existing.getId()).thenReturn(5L);
        when(flags.findFirstByRefNoAndOtherRefNoAndStatus("ENQ-2", "ENQ-1", FlagStatus.OPEN))
                .thenReturn(Optional.of(existing));

        assertEquals(5L, service.raise("ENQ-1", "ENQ-2", "same email"));
        verify(flags, never()).save(any());
    }

    @Test
    void ENQ11_flag_against_itself_is_rejected() {
        assertThrows(IllegalArgumentException.class, () -> service.raise("ENQ-1", "enq-1", "x"));
    }
}