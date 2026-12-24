package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequest;
import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequestStatus;
import dev.angelcorzo.nivo.domain.model.privacy.SubmitDataDeletionResult;
import dev.angelcorzo.nivo.domain.model.privacy.exceptions.DataDeletionRequestNotFoundException;
import dev.angelcorzo.nivo.domain.model.privacy.exceptions.InvalidVerificationTokenException;
import dev.angelcorzo.nivo.domain.usecase.privacy.GetDataDeletionRequestStatusUseCase;
import dev.angelcorzo.nivo.domain.usecase.privacy.SubmitDataDeletionRequestUseCase;
import dev.angelcorzo.nivo.domain.usecase.privacy.VerifyDataDeletionRequestUseCase;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.exception.ExceptionHandlerController;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy.controller.PublicDataDeletionRequestController;
import java.time.OffsetDateTime;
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
@WebMvcTest(PublicDataDeletionRequestController.class)
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = {PublicDataDeletionRequestController.class, ExceptionHandlerController.class})
@DisplayName("PublicDataDeletionRequestController Unit Tests")
class PublicDataDeletionRequestControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private SubmitDataDeletionRequestUseCase submitUseCase;

  @MockitoBean
  private VerifyDataDeletionRequestUseCase verifyUseCase;

  @MockitoBean
  private GetDataDeletionRequestStatusUseCase getStatusUseCase;

  @Test
  @DisplayName("POST /public/privacy/deletion-requests returns 201 with trackingCode, status, and createdAt")
  void shouldSubmitDeletionRequest() throws Exception {
    final OffsetDateTime now = OffsetDateTime.now();
    final DataDeletionRequest request = DataDeletionRequest.builder()
      .id(UUID.randomUUID())
      .trackingCode("ARCO-1234ABCD")
      .requesterEmail("user@example.com")
      .status(DataDeletionRequestStatus.PENDING_VERIFICATION)
      .createdAt(now)
      .updatedAt(now)
      .build();

    when(submitUseCase.execute(any(), any(), any(), any()))
      .thenReturn(new SubmitDataDeletionResult(request, "raw-secret-token"));

    final String body = """
      {
        "email": "user@example.com",
        "fullName": "Ana Perez",
        "licensePlate": "ABC123",
        "reason": "Solicitud ARCO de eliminacion"
      }
      """;

    mockMvc.perform(post("/public/privacy/deletion-requests")
      .contentType(MediaType.APPLICATION_JSON)
      .content(body))
      .andExpect(status().isCreated())
      .andExpect(jsonPath("$.data.trackingCode").value("ARCO-1234ABCD"))
      .andExpect(jsonPath("$.data.status").value("PENDING_VERIFICATION"))
      .andExpect(jsonPath("$.data.createdAt").exists())
      .andExpect(jsonPath("$.data.verificationToken").doesNotExist())
      .andExpect(jsonPath("$.data.verificationTokenHash").doesNotExist());
  }

  @Test
  @DisplayName("POST /public/privacy/deletion-requests/verify returns 200 with verified status")
  void shouldVerifyToken() throws Exception {
    final OffsetDateTime now = OffsetDateTime.now();
    final DataDeletionRequest verified = DataDeletionRequest.builder()
      .id(UUID.randomUUID())
      .trackingCode("ARCO-1234ABCD")
      .status(DataDeletionRequestStatus.VERIFIED)
      .createdAt(now.minusHours(1))
      .verifiedAt(now)
      .updatedAt(now)
      .build();

    when(verifyUseCase.execute("valid-token")).thenReturn(verified);

    mockMvc.perform(post("/public/privacy/deletion-requests/verify")
      .contentType(MediaType.APPLICATION_JSON)
      .content("{\"token\":\"valid-token\"}"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.trackingCode").value("ARCO-1234ABCD"))
      .andExpect(jsonPath("$.data.status").value("VERIFIED"))
      .andExpect(jsonPath("$.data.verifiedAt").exists());
  }

  @Test
  @DisplayName("POST /public/privacy/deletion-requests/verify returns 400 for invalid token")
  void shouldReturn400ForInvalidToken() throws Exception {
    when(verifyUseCase.execute("bad-token"))
      .thenThrow(new InvalidVerificationTokenException("Invalid or expired verification token"));

    mockMvc.perform(post("/public/privacy/deletion-requests/verify")
      .contentType(MediaType.APPLICATION_JSON)
      .content("{\"token\":\"bad-token\"}"))
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.code").value("INVALID_VERIFICATION_TOKEN"));
  }

  @Test
  @DisplayName("GET /public/privacy/deletion-requests/status returns 200 when trackingCode and email match")
  void shouldReturnPublicStatus() throws Exception {
    final OffsetDateTime now = OffsetDateTime.now();
    final DataDeletionRequest request = DataDeletionRequest.builder()
      .id(UUID.randomUUID())
      .trackingCode("ARCO-1234ABCD")
      .status(DataDeletionRequestStatus.IN_REVIEW)
      .createdAt(now.minusDays(1))
      .verifiedAt(now.minusHours(20))
      .updatedAt(now)
      .build();

    when(getStatusUseCase.execute("ARCO-1234ABCD", "user@example.com")).thenReturn(request);

    mockMvc.perform(get("/public/privacy/deletion-requests/status")
      .param("trackingCode", "ARCO-1234ABCD")
      .param("email", "user@example.com"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.trackingCode").value("ARCO-1234ABCD"))
      .andExpect(jsonPath("$.data.status").value("IN_REVIEW"));
  }

  @Test
  @DisplayName("GET /public/privacy/deletion-requests/status returns 404 when not found")
  void shouldReturn404WhenStatusNotFound() throws Exception {
    when(getStatusUseCase.execute("ARCO-MISS", "user@example.com"))
      .thenThrow(new DataDeletionRequestNotFoundException("Data deletion request not found"));

    mockMvc.perform(get("/public/privacy/deletion-requests/status")
      .param("trackingCode", "ARCO-MISS")
      .param("email", "user@example.com"))
      .andExpect(status().isNotFound())
      .andExpect(jsonPath("$.code").value("DATA_DELETION_REQUEST_NOT_FOUND"));
  }
}
