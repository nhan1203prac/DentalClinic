package com.dentalclinic.patient.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.patient.repository.PatientRepository;

class PatientSearchServiceTest {
    private PatientRepository patientRepository;
    private AppointmentRepository appointmentRepository;
    private PatientSearchService service;

    @BeforeEach
    void setUp() {
        patientRepository = mock(PatientRepository.class);
        appointmentRepository = mock(AppointmentRepository.class);
        service = new PatientSearchService(patientRepository, appointmentRepository);
    }

    private static Patient patient(int id, String name) {
        Account account = new Account();
        account.setPhone("0900000001");
        Patient patient = new Patient();
        patient.setPatientId(id);
        patient.setFullName(name);
        patient.setAccount(account);
        return patient;
    }

    @Test
    void rejectsKeywordShorterThanTwoCharacters() {
        for (String keyword : new String[] {null, "", "  ", "a", " b "}) {
            assertEquals(ResponseCode.BAD_REQUEST,
                    assertThrows(AppException.class, () -> service.search(keyword, 1, 10)).getResponseCode());
        }
    }

    @Test
    void escapesWildcardsAndClampsPaging() {
        when(patientRepository.search(any(), any())).thenReturn(new PageImpl<>(List.of()));

        service.search(" 50%_a ", 0, 999);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(patientRepository).search(eq("50\\%\\_a"), pageable.capture());
        assertEquals(0, pageable.getValue().getPageNumber());
        assertEquals(50, pageable.getValue().getPageSize());
    }

    @Test
    void returnsPageWithVisitSummary() {
        var page = new PageImpl<>(List.of(patient(5, "An"), patient(6, "Bình")),
                org.springframework.data.domain.PageRequest.of(1, 2), 5);
        when(patientRepository.search(any(), any())).thenReturn(page);
        when(appointmentRepository.summarizeByPatient(List.of(5, 6), AppointmentStatus.hoan_thanh))
                .thenReturn(List.<Object[]>of(new Object[] {5, 3L, LocalDate.of(2026, 12, 5)}));

        var result = service.search("an", 2, 2);

        assertEquals(2, result.getPage());
        assertEquals(5, result.getTotalElements());
        assertEquals(3, result.getTotalPages());
        assertEquals(3, result.getItems().get(0).getVisitCount());
        assertEquals(LocalDate.of(2026, 12, 5), result.getItems().get(0).getLastVisitDate());
        assertEquals(0, result.getItems().get(1).getVisitCount());
        assertNull(result.getItems().get(1).getLastVisitDate());
    }
}
