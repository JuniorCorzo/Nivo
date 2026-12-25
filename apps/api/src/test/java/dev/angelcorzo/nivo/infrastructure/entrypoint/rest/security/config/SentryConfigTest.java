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
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.assertj.core.api.InstanceOfAssertFactories;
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
    request.setData(Map.of(
      "licensePlate", "XYZ98A",
      "phoneNumber", "3001234567",
      "note", "Call +57 300 123 4567"));
    event.setRequest(request);

    final Message message = new Message();
    message.setFormatted("Failed checkout for driver@example.com plate ABC123 phone 3001234567");
    message.setMessage("Failed checkout for %s");
    event.setMessage(message);

    final SentryException ex = new SentryException();
    ex.setValue("Ticket not found for plate ABC-12D and email user@nivo.dev");
    event.setExceptions(List.of(ex));

    event.setExtra("phone", "3001234567");
    event.setExtra("fullName", "Jane Doe");
    event.setExtra("contactInfo", "WhatsApp");
    event.setExtra("invitedEmail", "invite@nivo.dev");
    event.setExtra("photoUrl", "https://cdn.nivo.dev/tickets/123.jpg");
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
    assertThat(sanitized.getRequest().getData())
      .asInstanceOf(InstanceOfAssertFactories.map(String.class, Object.class))
      .containsEntry("licensePlate", "[REDACTED]")
      .containsEntry("phoneNumber", "[REDACTED]")
      .containsEntry("note", "Call [PHONE_REDACTED]");
    assertThat(sanitized.getMessage().getFormatted())
      .isEqualTo("Failed checkout for [EMAIL_REDACTED] plate [PLATE_REDACTED] phone [PHONE_REDACTED]");
    assertThat(sanitized.getExceptions().getFirst().getValue())
      .isEqualTo("Ticket not found for plate [PLATE_REDACTED] and email [EMAIL_REDACTED]");
    assertThat(sanitized.getExtras())
      .containsEntry("phone", "[REDACTED]")
      .containsEntry("fullName", "[REDACTED]")
      .containsEntry("contactInfo", "[REDACTED]")
      .containsEntry("invitedEmail", "[REDACTED]")
      .containsEntry("photoUrl", "[REDACTED]")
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
    breadcrumb.setData("license_plate", "DEF789");
    breadcrumb.setData("phone_number", "3001234567");
    breadcrumb.setData("contact_info", "SMS");
    breadcrumb.setData("full_name", "John Doe");
    breadcrumb.setData("invited_email", "driver@example.com");
    breadcrumb.setData("photo_url", "https://cdn.nivo.dev/tickets/456.jpg");
    breadcrumb.setData("status", "200");

    final Breadcrumb sanitized = SentryConfig.sanitizeBreadcrumb(breadcrumb, new Hint());

    assertThat(sanitized.getMessage())
      .isEqualTo("Email [EMAIL_REDACTED] phone [PHONE_REDACTED] plate [PLATE_REDACTED]");
    assertThat(sanitized.getData())
      .containsEntry("license_plate", "[REDACTED]")
      .containsEntry("phone_number", "[REDACTED]")
      .containsEntry("contact_info", "[REDACTED]")
      .containsEntry("full_name", "[REDACTED]")
      .containsEntry("invited_email", "[REDACTED]")
      .containsEntry("photo_url", "[REDACTED]")
      .containsEntry("status", "200");
  }

  @Test
  @DisplayName("Should handle null and empty event fields without throwing")
  void shouldHandleNullAndEmptyEventFields() {
    final SentryEvent emptyEvent = new SentryEvent();

    final SentryEvent sanitized = SentryConfig.sanitizeEvent(emptyEvent, new Hint());

    assertThat(sanitized.getUser()).isNull();
    assertThat(sanitized.getRequest()).isNull();
    assertThat(sanitized.getMessage()).isNull();
    assertThat(sanitized.getExceptions()).isNull();
    assertThat(sanitized.getBreadcrumbs()).isNull();
    assertThat(SentryConfig.sanitizeBreadcrumb(null, new Hint())).isNull();
    assertThat(SentryConfig.scrubPiiText(null)).isNull();
    assertThat(SentryConfig.scrubPiiText("")).isEmpty();
  }

  @Test
  @DisplayName("Should sanitize string body, nested maps, null keys, empty headers, and null exception entries")
  void shouldSanitizeEdgeCasesInEventAndBreadcrumb() {
    final SentryEvent stringBodyEvent = new SentryEvent();
    final Request stringRequest = new Request();
    final Map<String, String> headersWithNullKey = new HashMap<>();
    headersWithNullKey.put(null, "ignored");
    headersWithNullKey.put("X-Trace", "ok");
    stringRequest.setHeaders(headersWithNullKey);
    stringRequest.setData("{\"email\":\"a@b.co\",\"plate\":\"ABC123\"}");
    stringBodyEvent.setRequest(stringRequest);
    stringBodyEvent.setMessage(new Message());

    final SentryException nullValueEx = new SentryException();
    stringBodyEvent.setExceptions(Arrays.asList(null, nullValueEx));

    final SentryEvent sanitizedStringEvent = SentryConfig.sanitizeEvent(stringBodyEvent, new Hint());

    assertThat(sanitizedStringEvent.getRequest().getHeaders()).containsOnlyKeys("X-Trace");
    assertThat(sanitizedStringEvent.getRequest().getData())
      .isEqualTo("{\"email\":\"[EMAIL_REDACTED]\",\"plate\":\"[PLATE_REDACTED]\"}");
    assertThat(sanitizedStringEvent.getMessage().getFormatted()).isNull();
    assertThat(sanitizedStringEvent.getMessage().getMessage()).isNull();

    final SentryEvent nestedEvent = new SentryEvent();
    final Request nestedRequest = new Request();
    nestedRequest.setHeaders(Map.of());
    final Map<Object, Object> nestedMap = new HashMap<>();
    nestedMap.put("email", "nested@nivo.dev");
    nestedMap.put("count", 42);
    nestedMap.put("note", "Plate XYZ789");
    final Map<Object, Object> bodyMap = new HashMap<>();
    bodyMap.put(null, "val-with-null-key");
    bodyMap.put("nested", nestedMap);
    bodyMap.put("   ", "blank-key-value");
    nestedRequest.setData(bodyMap);
    nestedEvent.setRequest(nestedRequest);
    nestedEvent.setExceptions(List.of());

    final SentryEvent sanitizedNested = SentryConfig.sanitizeEvent(nestedEvent, new Hint());

    assertThat(sanitizedNested.getRequest().getData())
      .asInstanceOf(InstanceOfAssertFactories.map(String.class, Object.class))
      .containsEntry("", "val-with-null-key")
      .containsEntry("   ", "blank-key-value")
      .extractingByKey("nested")
      .asInstanceOf(InstanceOfAssertFactories.map(String.class, Object.class))
      .containsEntry("email", "[REDACTED]")
      .containsEntry("count", 42)
      .containsEntry("note", "Plate [PLATE_REDACTED]");

    final Breadcrumb emptyBreadcrumb = new Breadcrumb();
    assertThat(SentryConfig.sanitizeBreadcrumb(emptyBreadcrumb, new Hint())).isSameAs(emptyBreadcrumb);
  }
}
