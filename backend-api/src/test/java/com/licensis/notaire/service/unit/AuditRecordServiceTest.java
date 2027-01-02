package com.licensis.notaire.service.unit;

import com.licensis.notaire.repository.AuditRecordRepository;
import com.licensis.notaire.dto.DtoAuditRecord;
import com.licensis.notaire.business.AuditRecord;
import com.licensis.notaire.business.User;
import com.licensis.notaire.adapter.out.persistence.audit.AuditRecordService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuditRecordService unit tests")
class AuditRecordServiceTest {

    @Mock
    private AuditRecordRepository repository;

    @InjectMocks
    private AuditRecordService service;

    private AuditRecord testRecord;
    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setIdUser(1);
        testUser.setName("Juan");
        testUser.setType("ADMIN");
        testUser.setStatus(true);

        testRecord = new AuditRecord();
        testRecord.setIdAuditRecord(1);
        testRecord.setModule("DOCUMENTS");
        testRecord.setOperationDetail("CREATE");
        testRecord.setDate(new Date());
        testRecord.setFkIdUser(testUser);
    }

    @Test
    @DisplayName("Should find all audit records")
    void shouldFindAll() {
        List<AuditRecord> records = new ArrayList<>();
        records.add(testRecord);

        when(repository.findAll()).thenReturn(records);

        List<AuditRecord> result = service.findAll();

        assertThat(result).isNotNull()
                .hasSize(1)
                .contains(testRecord);

        verify(repository, times(1)).findAll();
    }

    @Test
    @DisplayName("Should return an empty list when no audit records exist")
    void shouldReturnEmptyListWhenNoRecordsExist() {
        when(repository.findAll()).thenReturn(new ArrayList<>());

        List<AuditRecord> result = service.findAll();

        assertThat(result).isNotNull()
                .isEmpty();

        verify(repository, times(1)).findAll();
    }

    @Test
    @DisplayName("Should find all audit records as DTOs")
    void shouldFindAllAsDto() {
        List<AuditRecord> records = new ArrayList<>();
        records.add(testRecord);

        when(repository.findAllWithUser()).thenReturn(records);

        List<DtoAuditRecord> result = service.findAllAsDto();

        assertThat(result).isNotNull()
                .hasSize(1)
                .allMatch(dto -> dto.getModule().equals("DOCUMENTS"));

        verify(repository, times(1)).findAllWithUser();
    }

    @Test
    @DisplayName("Should find audit records with pagination")
    void shouldFindAllPaged() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<AuditRecord> page = new PageImpl<>(List.of(testRecord), pageable, 1);

        when(repository.findAll(pageable)).thenReturn(page);

        Page<AuditRecord> result = service.findAll(pageable);

        assertThat(result).isNotNull()
                .hasSize(1)
                .contains(testRecord);
        assertThat(result.getTotalElements()).isEqualTo(1);

        verify(repository, times(1)).findAll(pageable);
    }

    @Test
    @DisplayName("Should find audit records as DTOs with pagination")
    void shouldFindAllAsPagedDto() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<AuditRecord> page = new PageImpl<>(List.of(testRecord), pageable, 1);

        when(repository.findAll(pageable)).thenReturn(page);

        Page<DtoAuditRecord> result = service.findAllAsDto(pageable);

        assertThat(result).isNotNull()
                .hasSize(1)
                .allMatch(dto -> dto.getModule().equals("DOCUMENTS"));

        verify(repository, times(1)).findAll(pageable);
    }

    @Test
    @DisplayName("Should find audit records by module")
    void shouldFindByModule() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<AuditRecord> page = new PageImpl<>(List.of(testRecord), pageable, 1);

        when(repository.findByModule("DOCUMENTS", pageable)).thenReturn(page);

        Page<AuditRecord> result = service.findByModule("DOCUMENTS", pageable);

        assertThat(result).isNotNull()
                .hasSize(1)
                .allMatch(reg -> reg.getModule().equals("DOCUMENTS"));

        verify(repository, times(1)).findByModule("DOCUMENTS", pageable);
    }

    @Test
    @DisplayName("Should find audit records by module as DTOs")
    void shouldFindByModuleAsDto() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<AuditRecord> page = new PageImpl<>(List.of(testRecord), pageable, 1);

        when(repository.findByModule("DOCUMENTS", pageable)).thenReturn(page);

        Page<DtoAuditRecord> result = service.findByModuleAsDto("DOCUMENTS", pageable);

        assertThat(result).isNotNull()
                .hasSize(1)
                .allMatch(dto -> dto.getModule().equals("DOCUMENTS"));

        verify(repository, times(1)).findByModule("DOCUMENTS", pageable);
    }

    @Test
    @DisplayName("Should find audit records by user id")
    void shouldFindByUserId() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<AuditRecord> page = new PageImpl<>(List.of(testRecord), pageable, 1);

        when(repository.findByFkIdUserIdUser(1, pageable)).thenReturn(page);

        Page<AuditRecord> result = service.findByUserId(1, pageable);

        assertThat(result).isNotNull()
                .hasSize(1)
                .allMatch(reg -> reg.getFkIdUser().getIdUser().equals(1));

        verify(repository, times(1)).findByFkIdUserIdUser(1, pageable);
    }

    @Test
    @DisplayName("Should find audit records by user id as DTOs")
    void shouldFindByUserIdAsDto() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<AuditRecord> page = new PageImpl<>(List.of(testRecord), pageable, 1);

        when(repository.findByFkIdUserIdUser(1, pageable)).thenReturn(page);

        Page<DtoAuditRecord> result = service.findByUserIdAsDto(1, pageable);

        assertThat(result).isNotNull()
                .hasSize(1);

        verify(repository, times(1)).findByFkIdUserIdUser(1, pageable);
    }

    @Test
    @DisplayName("Should find an audit record by id")
    void shouldFindById() {
        when(repository.findById(1)).thenReturn(Optional.of(testRecord));

        Optional<AuditRecord> result = service.findById(1);

        assertThat(result).isPresent()
                .contains(testRecord);

        verify(repository, times(1)).findById(1);
    }

    @Test
    @DisplayName("Should return an empty optional when the audit record is not found")
    void shouldReturnEmptyOptionalWhenRecordNotFound() {
        when(repository.findById(999)).thenReturn(Optional.empty());

        Optional<AuditRecord> result = service.findById(999);

        assertThat(result).isEmpty();

        verify(repository, times(1)).findById(999);
    }

    @Test
    @DisplayName("Should find an audit record by id as a DTO")
    void shouldFindByIdAsDto() {
        when(repository.findByIdWithUser(1)).thenReturn(Optional.of(testRecord));

        Optional<DtoAuditRecord> result = service.findByIdAsDto(1);

        assertThat(result).isPresent()
                .hasValueSatisfying(dto -> {
                    assertThat(dto.getIdAuditRecord()).isEqualTo(1);
                    assertThat(dto.getModule()).isEqualTo("DOCUMENTS");
                });

        verify(repository, times(1)).findByIdWithUser(1);
    }

    @Test
    @DisplayName("Should find the audit record list by user id")
    void shouldFindRecordsByUserIdList() {
        List<AuditRecord> records = new ArrayList<>();
        records.add(testRecord);

        when(repository.findByFkIdUserIdUser(1)).thenReturn(records);

        List<AuditRecord> result = service.findByUserId(1);

        assertThat(result).isNotNull()
                .hasSize(1)
                .contains(testRecord);

        verify(repository, times(1)).findByFkIdUserIdUser(1);
    }

    @Test
    @DisplayName("Should find the audit record list by user id as DTOs")
    void shouldFindRecordsByUserIdAsDto() {
        List<AuditRecord> records = new ArrayList<>();
        records.add(testRecord);

        when(repository.findByUserIdWithUser(1)).thenReturn(records);

        List<DtoAuditRecord> result = service.findByUserIdAsDto(1);

        assertThat(result).isNotNull()
                .hasSize(1)
                .allMatch(dto -> dto.getModule().equals("DOCUMENTS"));

        verify(repository, times(1)).findByUserIdWithUser(1);
    }

    @Test
    @DisplayName("Should save audit record")
    void shouldSaveRecord() {
        when(repository.save(any(AuditRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.record(testRecord.getModule(), testRecord.getOperationDetail(), testRecord.getDate(),
                testUser.getIdUser());

        ArgumentCaptor<AuditRecord> captor = ArgumentCaptor.forClass(AuditRecord.class);
        verify(repository, times(1)).save(captor.capture());
        AuditRecord saved = captor.getValue();
        assertThat(saved).isNotNull()
                .extracting(AuditRecord::getModule)
                .isEqualTo("DOCUMENTS");
        assertThat(saved.getOperationDetail()).isEqualTo("CREATE");
        assertThat(saved.getDate()).isEqualTo(testRecord.getDate());
        assertThat(saved.getFkIdUser().getIdUser()).isEqualTo(1);
    }

    @Test
    @DisplayName("Should map an audit record to a DTO correctly")
    void shouldMapRecordToDto() {
        DtoAuditRecord dto = AuditRecordService.toDto(testRecord);

        assertThat(dto).isNotNull()
                .extracting(DtoAuditRecord::getIdAuditRecord,
                        DtoAuditRecord::getModule,
                        DtoAuditRecord::getOperationDetail)
                .containsExactly(1, "DOCUMENTS", "CREATE");
        assertThat(dto.getUsers()).isNotNull()
                .extracting(u -> u.getName())
                .isEqualTo("Juan");
    }

    @Test
    @DisplayName("Should handle null user in DTO mapping")
    void shouldHandleNullUserInDtoMapping() {
        AuditRecord recordWithoutUser = new AuditRecord();
        recordWithoutUser.setIdAuditRecord(1);
        recordWithoutUser.setModule("DOCUMENTS");
        recordWithoutUser.setOperationDetail("DELETE");
        recordWithoutUser.setDate(new Date());
        recordWithoutUser.setFkIdUser(null);

        DtoAuditRecord dto = AuditRecordService.toDto(recordWithoutUser);

        assertThat(dto).isNotNull()
                .extracting(DtoAuditRecord::getModule)
                .isEqualTo("DOCUMENTS");
        assertThat(dto.getUsers()).isNull();
    }
}
