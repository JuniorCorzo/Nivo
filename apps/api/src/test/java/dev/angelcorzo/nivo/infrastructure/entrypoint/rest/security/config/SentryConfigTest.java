package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.security.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import io.sentry.Breadcrumb;
import io.sentry.Hint;
import io.sentry.Sentry;
import io.sentry.SentryEvent;
import io.sentry.protocol.Message;
import io.sentry.protocol.Request;
import io.sentry.protocol.SentryException;
import io.sentry.protocol.User;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

@DisplayName("SentryConfig Tests")
class SentryConfigTest {

  private SentryConfig sentryConfig;

  @BeforeEach
  void setUp() {
    Sentry.close();
    sentryConfig = new SentryConfig();
  }

  @AfterEach
  void tearDown() {
    Sentry.close();
  }

  @Test
  @DisplayName("Should initialize and enable Sentry when DSN is provided")
  void shouldInitializeSentryWhenDsnIsProvided() {
    ReflectionTestUtils.setField(sentryConfig, "dsn", "https://key@sentry.example.com/12345");
    ReflectionTestUtils.setField(sentryConfig, "tracesSampleRate", 0.5);
    ReflectionTestUtils.setField(sentryConfig, "environment", "test");

    sentryConfig.init();

    assertThat(Sentry.isEnabled()).isTrue();
  }

  @Test
  @DisplayName("Should wire sendDefaultPii option correctly when enabled")
  void shouldWireSendDefaultPiiOptionWhenEnabled() {
    ReflectionTestUtils.setField(sentryConfig, "dsn", "https://key@sentry.example.com/12345");
    ReflectionTestUtils.setField(sentryConfig, "tracesSampleRate", 1.0);
    ReflectionTestUtils.setField(sentryConfig, "environment", "production");
    ReflectionTestUtils.setField(sentryConfig, "sendDefaultPii", true);

    sentryConfig.init();

    assertThat(Sentry.isEnabled()).isTrue();
    assertThat(Sentry.getCurrentScopes().getOptions().isSendDefaultPii()).isTrue();
  }

  @Test
  @DisplayName("Should wire sendDefaultPii option correctly when disabled")
  void shouldWireSendDefaultPiiOptionWhenDisabled() {
    ReflectionTestUtils.setField(sentryConfig, "dsn", "https://key@sentry.example.com/12345");
    ReflectionTestUtils.setField(sentryConfig, "tracesSampleRate", 1.0);
    ReflectionTestUtils.setField(sentryConfig, "environment", "production");
    ReflectionTestUtils.setField(sentryConfig, "sendDefaultPii", false);

    sentryConfig.init();

    assertThat(Sentry.isEnabled()).isTrue();
    assertThat(Sentry.getCurrentScopes().getOptions().isSendDefaultPii()).isFalse();
  }

  @Test
  @DisplayName("Should cleanly capture exception without throwing")
  void shouldCaptureExceptionWithoutThrowing() {
    ReflectionTestUtils.setField(sentryConfig, "dsn", "https://key@sentry.example.com/12345");
    ReflectionTestUtils.setField(sentryConfig, "tracesSampleRate", 1.0);
    ReflectionTestUtils.setField(sentryConfig, "environment", "production");
    ReflectionTestUtils.setField(sentryConfig, "sendDefaultPii", true);

    sentryConfig.init();

    assertThatCode(() -> Sentry.captureException(new Exception("This is a test."))).doesNotThrowAnyException();
  }

  @Test
  @DisplayName("Should cleanly capture exception without throwing when Sentry is disabled")
  void shouldCaptureExceptionWithoutThrowingWhenDisabled() {
    ReflectionTestUtils.setField(sentryConfig, "dsn", "");

    sentryConfig.init();

    assertThatCode(() -> Sentry.captureException(new Exception("This is a test."))).doesNotThrowAnyException();
  }

  @Test
  @DisplayName("Should not throw and keep Sentry disabled when DSN is empty")
  void shouldNotThrowWhenDsnIsEmpty() {
    ReflectionTestUtils.setField(sentryConfig, "dsn", "");

    assertThatCode(() -> sentryConfig.init()).doesNotThrowAnyException();
    assertThat(Sentry.isEnabled()).isFalse();
  }

  @Test
  @DisplayName("Should not throw and keep Sentry disabled when DSN is blank")
  void shouldNotThrowWhenDsnIsBlank() {
    ReflectionTestUtils.setField(sentryConfig, "dsn", "   ");

    assertThatCode(() -> sentryConfig.init()).doesNotThrowAnyException();
    assertThat(Sentry.isEnabled()).isFalse();
  }

  @Test
  @DisplayName("Should not throw and keep Sentry disabled when DSN is null")
  void shouldNotThrowWhenDsnIsNull() {
    ReflectionTestUtils.setField(sentryConfig, "dsn", null);

    assertThatCode(() -> sentryConfig.init()).doesNotThrowAnyException();
    assertThat(Sentry.isEnabled()).isFalse();
  }

  @Test
  @DisplayName("Should register beforeSend and beforeBreadcrumb hooks on init")
  void shouldRegisterScrubbingHooksOnInit() {
    ReflectionTestUtils.setField(sentryConfig, "dsn", "https://key@sentry.example.com/12345");
    ReflectionTestUtils.setField(sentryConfig, "tracesSampleRate", 0.2);
    ReflectionTestUtils.setField(sentryConfig, "environment", "production");
    ReflectionTestUtils.setField(sentryConfig, "sendDefaultPii", false);

    sentryConfig.init();

    assertThat(Sentry.getCurrentScopes().getOptions().getBeforeSend()).isNotNull();
    assertThat(Sentry.getCurrentScopes().getOptions().getBeforeBreadcrumb()).isNotNull();
  }

  @Test
  @DisplayName("Should scrub user, headers, cookies, message, exceptions, extras, and breadcrumbs in beforeSend")
  void shouldScrubPiiInBeforeSendEvent() {
    final SentryEvent event = new SentryEvent();

    final User user = new User();
    user.setId("u-123");
    user.setEmail("driver@example.com");
    user.setIpAddress("190.1.2.3");
    event.setUser(user);

    final Request request = new Request();
    request.setCookies("session=secret");
    request.setHeaders(Map.of(
      "Authorization", "Bearer jwt-token",
      "Cookie", "refresh=abc",
      "X-Api-Key", "api-secret",
      "Content-Type", "application/json"));
    request.setQueryString("plate=ABC123&email=driver@example.com");
    request.setData(Map.of("placa", "XYZ98A", "note", "Call +57 300 123 4567"));
    event.setRequest(request);

    final Message message = new Message();
    message.setFormatted("Failed checkout for driver@example.com plate ABC123 phone 3001234567");
    message.setMessage("Failed checkout for %s");
    event.setMessage(message);

    final SentryException ex = new SentryException();
    ex.setValue("Ticket not found for plate ABC-12D and email user@nivo.dev");
    event.setExceptions(List.of(ex));

    event.setExtra("phone", "3001234567");
    event.setExtra("detail", "Owner email owner@nivo.dev plate KLM456");

    final Breadcrumb breadcrumb = new Breadcrumb("Lookup for ABC123 / driver@example.com");
    breadcrumb.setData("license_plate", "ABC123");
    breadcrumb.setData("context", "Contact +57 311 222 3344");
    event.addBreadcrumb(breadcrumb);

    final SentryEvent sanitized = SentryConfig.sanitizeEvent(event, new Hint());

    assertThat(sanitized.getUser()).isNull();
    assertThat(sanitized.getRequest().getCookies()).isNull();
    assertThat(sanitized.getRequest().getHeaders())
      .containsOnlyKeys("Content-Type");
    assertThat(sanitized.getRequest().getQueryString())
      .isEqualTo("plate=[PLATE_REDACTED]&email=[EMAIL_REDACTED]");
    assertThat(sanitized.getMessage().getFormatted())
      .isEqualTo("Failed checkout for [EMAIL_REDACTED] plate [PLATE_REDACTED] phone [PHONE_REDACTED]");
    assertThat(sanitized.getExceptions().getFirst().getValue())
      .isEqualTo("Ticket not found for plate [PLATE_REDACTED] and email [EMAIL_REDACTED]");
    assertThat(sanitized.getExtras())
      .containsEntry("phone", "[REDACTED]")
      .containsEntry("detail", "Owner email [EMAIL_REDACTED] plate [PLATE_REDACTED]");
    assertThat(sanitized.getBreadcrumbs().getFirst().getMessage())
      .isEqualTo("Lookup for [PLATE_REDACTED] / [EMAIL_REDACTED]");
    assertThat(sanitized.getBreadcrumbs().getFirst().getData())
      .containsEntry("license_plate", "[REDACTED]")
      .containsEntry("context", "Contact [PHONE_REDACTED]");
  }

  @Test
  @DisplayName("Should scrub PII from breadcrumb messages and sensitive keys")
  void shouldScrubPiiInBeforeBreadcrumb() {
    final Breadcrumb breadcrumb = new Breadcrumb("Email driver@example.com phone 300-123-4567 plate DEF789");
    breadcrumb.setData("placa", "DEF789");
    breadcrumb.setData("status", "200");

    final Breadcrumb sanitized = SentryConfig.sanitizeBreadcrumb(breadcrumb, new Hint());

    assertThat(sanitized.getMessage())
      .isEqualTo("Email [EMAIL_REDACTED] phone [PHONE_REDACTED] plate [PLATE_REDACTED]");
    assertThat(sanitized.getData())
      .containsEntry("placa", "[REDACTED]")
      .containsEntry("status", "200");
  }
}
