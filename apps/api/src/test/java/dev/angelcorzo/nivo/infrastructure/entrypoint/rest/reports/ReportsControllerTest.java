package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.reports;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.angelcorzo.nivo.domain.model.users.enums.Roles;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.security.config.CustomJwtAuthenticationConverter;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.security.config.SecurityChain;
import java.security.interfaces.RSAPublicKey;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@ActiveProfiles("test")
@WebMvcTest(ReportsController.class)
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = {ReportsController.class, ReportsControllerTest.SecurityExceptionAdvice.class})
@Import(SecurityChain.class)
@EnableMethodSecurity
@DisplayName("ReportsController Role Authorization Tests")
class ReportsControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private OperationalReportsService operationalReportsService;

  @MockitoBean
  private CustomJwtAuthenticationConverter customJwtAuthenticationConverter;

  @MockitoBean
  private RSAPublicKey rsaPublicKey;

  @AfterEach
  void clearSecurityContext() {
    SecurityContextHolder.clearContext();
  }

  private void authenticateAs(final Roles role) {
    final var auth = new UsernamePasswordAuthenticationToken(
      "user", "n/a", List.of(new SimpleGrantedAuthority("ROLE_" + role.name())));
    SecurityContextHolder.getContext().setAuthentication(auth);
  }

  @Test
  @DisplayName("Should allow OWNER, MANAGER, and AUDITOR to access operational report")
  void shouldAllowAuthorizedRolesForOperationalReport() throws Exception {
    when(operationalReportsService.getOperationalReport(any(), any()))
      .thenReturn(new PageImpl<>(List.of()));

    for (final Roles role : List.of(Roles.OWNER, Roles.MANAGER, Roles.AUDITOR)) {
      authenticateAs(role);
      mockMvc.perform(get("/reports/operational")).andExpect(status().isOk());
    }
  }

  @Test
  @DisplayName("Should forbid OPERATOR and DRIVER from accessing operational report despite role hierarchy")
  void shouldForbidOperatorAndDriverForOperationalReport() throws Exception {
    for (final Roles role : List.of(Roles.OPERATOR, Roles.DRIVER)) {
      authenticateAs(role);
      mockMvc.perform(get("/reports/operational")).andExpect(status().isForbidden());
    }
  }

  @Test
  @DisplayName("Should allow OWNER, MANAGER, and AUDITOR to export operational CSV")
  void shouldAllowAuthorizedRolesForCsvExport() throws Exception {
    doNothing().when(operationalReportsService).exportOperationalReportCsv(any(), any());

    for (final Roles role : List.of(Roles.OWNER, Roles.MANAGER, Roles.AUDITOR)) {
      authenticateAs(role);
      mockMvc.perform(get("/reports/operational/csv")).andExpect(status().isOk());
    }
  }

  @Test
  @DisplayName("Should forbid OPERATOR and DRIVER from exporting operational CSV despite role hierarchy")
  void shouldForbidOperatorAndDriverForCsvExport() throws Exception {
    for (final Roles role : List.of(Roles.OPERATOR, Roles.DRIVER)) {
      authenticateAs(role);
      mockMvc.perform(get("/reports/operational/csv")).andExpect(status().isForbidden());
    }
  }

  @RestControllerAdvice
  static class SecurityExceptionAdvice {
    @ExceptionHandler(AuthorizationDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    void handleAuthorizationDenied() {
    }
  }
}
