package com.licensis.notaire.application.usecase.history;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.licensis.notaire.adapter.out.persistence.history.HistoryMapper;
import com.licensis.notaire.dto.DtoHistorySummary;
import com.licensis.notaire.adapter.out.persistence.management.ManagementStatus;
import com.licensis.notaire.business.DeedManagement;
import com.licensis.notaire.business.History;

class HistoryMapperTest {

    @Test
    @DisplayName("Should map all fields when management and status are present")
    void shouldMapAllFieldsWhenManagementAndStatusArePresent() {
        LocalDate date = LocalDate.now();
        DeedManagement management = new DeedManagement();
        management.setIdManagement(7);
        ManagementStatus status = new ManagementStatus();
        status.setIdManagementStatus(3);
        status.setName("En proceso");

        History history = new History(1, date);
        history.setNotes("Initial status change");
        history.setFkIdManagement(management);
        history.setFkIdManagementStatus(status);

        DtoHistorySummary dto = HistoryMapper.toDto(history);

        assertThat(dto.idHistory()).isEqualTo(1);
        assertThat(dto.date()).isEqualTo(date);
        assertThat(dto.notes()).isEqualTo("Initial status change");
        assertThat(dto.managementId()).isEqualTo(7);
        assertThat(dto.statusManagementId()).isEqualTo(3);
        assertThat(dto.statusManagementName()).isEqualTo("En proceso");
    }

    @Test
    @DisplayName("Should map a null management ID when fkIdManagement is null")
    void shouldMapNullManagementIdWhenFkIdManagementIsNull() {
        ManagementStatus status = new ManagementStatus();
        status.setIdManagementStatus(3);
        status.setName("En proceso");

        History history = new History(1, LocalDate.now());
        history.setFkIdManagement(null);
        history.setFkIdManagementStatus(status);

        DtoHistorySummary dto = HistoryMapper.toDto(history);

        assertThat(dto.managementId()).isNull();
        assertThat(dto.statusManagementId()).isEqualTo(3);
        assertThat(dto.statusManagementName()).isEqualTo("En proceso");
    }

    @Test
    @DisplayName("Should map null status fields when fkIdManagementStatus is null")
    void shouldMapNullStatusFieldsWhenFkIdManagementStatusIsNull() {
        DeedManagement management = new DeedManagement();
        management.setIdManagement(7);

        History history = new History(1, LocalDate.now());
        history.setFkIdManagement(management);
        history.setFkIdManagementStatus(null);

        DtoHistorySummary dto = HistoryMapper.toDto(history);

        assertThat(dto.managementId()).isEqualTo(7);
        assertThat(dto.statusManagementId()).isNull();
        assertThat(dto.statusManagementName()).isNull();
    }

    @Test
    @DisplayName("Should map both management and status as null when both FKs are absent")
    void shouldMapBothNullWhenBothForeignKeysAreAbsent() {
        History history = new History(1, LocalDate.now());
        history.setFkIdManagement(null);
        history.setFkIdManagementStatus(null);

        DtoHistorySummary dto = HistoryMapper.toDto(history);

        assertThat(dto.managementId()).isNull();
        assertThat(dto.statusManagementId()).isNull();
        assertThat(dto.statusManagementName()).isNull();
    }
}
