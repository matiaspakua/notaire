package com.licensis.notaire.unit;

import com.licensis.notaire.exception.BusinessValidationException;
import com.licensis.notaire.adapter.out.persistence.management.ManagementStatus;
import com.licensis.notaire.business.DeedManagement;
import com.licensis.notaire.business.History;
import com.licensis.notaire.repository.HistoryRepository;
import com.licensis.notaire.adapter.out.persistence.management.ManagementStatusLogService;
import com.licensis.notaire.testing.RequirementCoverage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RequirementCoverage({"CU13"})
@DisplayName("ManagementStatusLogService tests")
@ExtendWith(MockitoExtension.class)
class ManagementStatusLogServiceTest {

    @Mock
    private HistoryRepository historyRepository;

    private ManagementStatusLogService statusLogService;

    private DeedManagement management;
    private ManagementStatus initialStatus;

    @BeforeEach
    void setUp() {
        statusLogService = new ManagementStatusLogService(historyRepository,
                new com.licensis.notaire.application.calendar.OfficeCalendar(java.time.Instant::now));
        initialStatus = new ManagementStatus(1, "Iniciada");
        management = new DeedManagement();
        management.setIdManagement(1);
        management.setFkIdManagementStatus(initialStatus);
    }

    @Test
    @DisplayName("Should record history entry on management creation")
    void shouldRecordHistoryOnCreate() {
        ArgumentCaptor<History> captor = ArgumentCaptor.forClass(History.class);
        when(historyRepository.save(any(History.class))).thenAnswer(invocation -> invocation.getArgument(0));

        History result = statusLogService.registerStatus(management, null);

        verify(historyRepository).save(captor.capture());
        assertThat(captor.getValue().getFkIdManagement()).isEqualTo(management);
        assertThat(captor.getValue().getFkIdManagementStatus()).isEqualTo(initialStatus);
        assertThat(result.getFkIdManagementStatus()).isEqualTo(initialStatus);
    }

    @Test
    @DisplayName("Should record history entry on valid transition")
    void shouldRecordHistoryOnValidTransition() {
        ManagementStatus newStatus = new ManagementStatus(2, "In procedure");
        management.setFkIdManagementStatus(newStatus);
        ArgumentCaptor<History> captor = ArgumentCaptor.forClass(History.class);
        when(historyRepository.save(any(History.class))).thenAnswer(invocation -> invocation.getArgument(0));

        statusLogService.registerStatus(management, null);

        verify(historyRepository).save(captor.capture());
        assertThat(captor.getValue().getFkIdManagementStatus()).isEqualTo(newStatus);
    }

    @Test
    @DisplayName("Should record history entry on archive")
    void shouldRecordHistoryOnArchive() {
        ManagementStatus archived = new ManagementStatus(3, "Archivada");
        management.setFkIdManagementStatus(archived);
        ArgumentCaptor<History> captor = ArgumentCaptor.forClass(History.class);
        when(historyRepository.save(any(History.class))).thenAnswer(invocation -> invocation.getArgument(0));

        statusLogService.registerStatus(management, "Archived with outstanding debt");

        verify(historyRepository).save(captor.capture());
        assertThat(captor.getValue().getFkIdManagementStatus()).isEqualTo(archived);
        assertThat(captor.getValue().getNotes()).isEqualTo("Archived with outstanding debt");
    }

    @Test
    @DisplayName("Should reject recording history when management has not status assigned")
    void shouldRejectRecordingWhenNoStatus() {
        management.setFkIdManagementStatus(null);

        assertThatThrownBy(() -> statusLogService.registerStatus(management, null))
                .isInstanceOf(BusinessValidationException.class);
    }

    @Test
    @DisplayName("Should return ordered history for a management")
    void shouldReturnOrderedHistory() {
        History h1 = new History(1);
        h1.setDate(java.time.Instant.ofEpochMilli(1000).atZone(java.time.ZoneOffset.UTC).toLocalDate());
        History h2 = new History(2);
        h2.setDate(java.time.Instant.ofEpochMilli(3000).atZone(java.time.ZoneOffset.UTC).toLocalDate());
        History h3 = new History(3);
        h3.setDate(java.time.Instant.ofEpochMilli(2000).atZone(java.time.ZoneOffset.UTC).toLocalDate());

        when(historyRepository.findByFkIdManagementIdManagement(1)).thenReturn(List.of(h1, h2, h3));

        List<History> history = statusLogService.getHistory(1);

        assertThat(history).containsExactly(h1, h3, h2);
    }
    @Test
    @DisplayName("#1383 Should order same-day entries by idHistory (insertion order)")
    void shouldOrderSameDayEntriesByIdHistory() {
        LocalDate sameDay = java.time.Instant.ofEpochMilli(86_400_000L).atZone(java.time.ZoneOffset.UTC).toLocalDate();
        History h1 = new History(1, sameDay);
        History h2 = new History(2, sameDay);
        History h3 = new History(3, sameDay);
        History earlier = new History(9, java.time.Instant.ofEpochMilli(1000).atZone(java.time.ZoneOffset.UTC).toLocalDate());

        when(historyRepository.findByFkIdManagementIdManagement(1)).thenReturn(List.of(h3, h1, earlier, h2));

        List<History> history = statusLogService.getHistory(1);

        assertThat(history).containsExactly(earlier, h1, h2, h3);
    }
}
