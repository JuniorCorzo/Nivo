package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequest;
import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequestStatus;
import dev.angelcorzo.nivo.domain.model.privacy.exceptions.InvalidDeletionStatusTransitionException;
import dev.angelcorzo.nivo.domain.usecase.privacy.ListDataDeletionRequestsUseCase;
import dev.angelcorzo.nivo.domain.usecase.privacy.UpdateDataDeletionRequestStatusUseCase;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.exception.ExceptionHandlerController;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy.controller.AdminDataDeletionRequestController;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@ActiveProfiles("test")
@WebMvcTest(AdminDataDeletionRequestController.class)
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = {AdminDataDeletionRequestController.class, ExceptionHandlerController.class})
@DisplayName("AdminDataDeletionRequestController Unit Tests")
class AdminDataDeletionRequestControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private ListDataDeletionRequestsUseCase listUseCase;

  @MockitoBean
  private UpdateDataDeletionRequestStatusUseCase updateStatusUseCase;

  @Test
  @DisplayName("GET /privacy/deletion-requests returns list filtered by optional status")
  void shouldListRequests() throws Exception {
    final OffsetDateTime now = OffsetDateTime.now();
    final UUID id = UUID.randomUUID();
    final DataDeletionRequest req = DataDeletionRequest.builder()
      .id(id)
      .trackingCode("ARCO-9999AAAA")
      .requesterEmail("user@example.com")
      .status(DataDeletionRequestStatus.VERIFIED)
      .createdAt(now)
      .updatedAt(now)
      .build();

    when(listUseCase.execute(DataDeletionRequestStatus.VERIFIED)).thenReturn(List.of(req));

    mockMvc.perform(get("/privacy/deletion-requests").param("status", "VERIFIED"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data[0].id").value(id.toString()))
      .andExpect(jsonPath("$.data[0].trackingCode").value("ARCO-9999AAAA"))
      .andExpect(jsonPath("$.data[0].status").value("VERIFIED"))
      .andExpect(jsonPath("$.data[0].verificationTokenHash").doesNotExist());
  }

  @Test
  @DisplayName("PATCH /privacy/deletion-requests/{id}/status transitions request status")
  void shouldUpdateStatus() throws Exception {
    final OffsetDateTime now = OffsetDateTime.now();
    final UUID id = UUID.randomUUID();
    final UUID adminId = UUID.randomUUID();
    final DataDeletionRequest updated = DataDeletionRequest.builder()
      .id(id)
      .trackingCode("ARCO-9999AAAA")
      .requesterEmail("user@example.com")
      .status(DataDeletionRequestStatus.COMPLETED)
      .resolvedBy(adminId)
      .resolvedAt(now)
      .resolutionNote("Eliminado")
      .createdAt(now.minusDays(1))
      .updatedAt(now)
      .build();

    when(updateStatusUseCase.execute(id, DataDeletionRequestStatus.COMPLETED, "Eliminado"))
      .thenReturn(updated);

    mockMvc.perform(patch("/privacy/deletion-requests/{id}/status", id)
      .contentType(MediaType.APPLICATION_JSON)
      .content("{\"status\":\"COMPLETED\",\"resolutionNote\":\"Eliminado\"}"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.status").value("COMPLETED"))
      .andExpect(jsonPath("$.data.resolutionNote").value("Eliminado"))
      .andExpect(jsonPath("$.data.resolvedBy").value(adminId.toString()));
  }

  @Test
  @DisplayName("PATCH /privacy/deletion-requests/{id}/status returns 409 on invalid transition")
  void shouldReturn409OnInvalidTransition() throws Exception {
    final UUID id = UUID.randomUUID();
    when(updateStatusUseCase.execute(id, DataDeletionRequestStatus.COMPLETED, "bad"))
      .thenThrow(new InvalidDeletionStatusTransitionException("Invalid status transition"));

    mockMvc.perform(patch("/privacy/deletion-requests/{id}/status", id)
      .contentType(MediaType.APPLICATION_JSON)
      .content("{\"status\":\"COMPLETED\",\"resolutionNote\":\"bad\"}"))
      .andExpect(status().isConflict())
      .andExpect(jsonPath("$.code").value("INVALID_DELETION_STATUS_TRANSITION"));
  }
}
