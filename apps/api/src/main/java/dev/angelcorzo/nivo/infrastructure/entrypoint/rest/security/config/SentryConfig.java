package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.security.config;

import io.sentry.Breadcrumb;
import io.sentry.Hint;
import io.sentry.Sentry;
import io.sentry.SentryEvent;
import io.sentry.protocol.Message;
import io.sentry.protocol.Request;
import io.sentry.protocol.SentryException;
import jakarta.annotation.PostConstruct;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Initializes the Sentry SDK on application startup when {@code sentry.dsn} is configured; otherwise leaves Sentry
 * disabled. Registers {@code beforeSend} and {@code beforeBreadcrumb} hooks to scrub PII before events leave the JVM.
 */
@Slf4j
@Configuration
public class SentryConfig {

  private static final String REDACTED = "[REDACTED]";
  private static final String EMAIL_REDACTED = "[EMAIL_REDACTED]";
  private static final String PHONE_REDACTED = "[PHONE_REDACTED]";
  private static final String PLATE_REDACTED = "[PLATE_REDACTED]";

  private static final Pattern EMAIL_PATTERN = Pattern.compile("(?i)\\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}\\b");
  private static final Pattern PHONE_PATTERN = Pattern.compile(
    "(?<![\\w-])(?:\\+\\d{1,3}[\\s.-]?)?(?:\\(?\\d{3}\\)?[\\s.-]\\d{3}[\\s.-]\\d{4}|\\+\\d{10,15}|3\\d{9})(?![\\w-])");
  private static final Pattern PLATE_PATTERN = Pattern
    .compile("(?<![\\w-])[A-Z]{3}[\\s-]?(?:\\d{3}|\\d{2}[A-Z])(?![\\w-])");

  private static final Set<String> SENSITIVE_HEADER_NAMES = Set.of("authorization", "cookie", "set-cookie",
    "x-api-key");

  private static final Set<String> SENSITIVE_KEYS = Set.of(
    "authorization",
    "cedula",
    "celular",
    "cookie",
    "dni",
    "document",
    "documento",
    "email",
    "license_plate",
    "licenseplate",
    "mobile",
    "password",
    "phone",
    "placa",
    "plate",
    "secret",
    "set-cookie",
    "tel",
    "telefono",
    "token",
    "x-api-key");

  @Value("${sentry.dsn:}")
  private String dsn;

  @Value("${sentry.traces-sample-rate:0.2}")
  private Double tracesSampleRate;

  @Value("${sentry.environment:production}")
  private String environment;

  @Value("${sentry.send-default-pii:false}")
  private Boolean sendDefaultPii;

  @PostConstruct
  public void init() {
    if (dsn == null || dsn.isBlank()) {
      log.debug("Sentry DSN is empty, SDK disabled");
      return;
    }

    log.info("Initializing Sentry SDK with environment: {}", environment);
    Sentry.init(options -> {
      options.setDsn(dsn);
      options.setTracesSampleRate(tracesSampleRate);
      options.setEnvironment(environment);
      options.setSendDefaultPii(Boolean.TRUE.equals(sendDefaultPii));
      options.setBeforeSend(SentryConfig::sanitizeEvent);
      options.setBeforeBreadcrumb(SentryConfig::sanitizeBreadcrumb);
    });
  }

  static SentryEvent sanitizeEvent(final SentryEvent event, final Hint hint) {
    event.setUser(null);
    sanitizeRequest(event.getRequest());
    sanitizeMessage(event.getMessage());
    sanitizeExceptions(event.getExceptions());
    sanitizeExtras(event);
    sanitizeBreadcrumbs(event.getBreadcrumbs());
    return event;
  }

  static Breadcrumb sanitizeBreadcrumb(final Breadcrumb breadcrumb, final Hint hint) {
    if (breadcrumb == null) {
      return null;
    }

    if (breadcrumb.getMessage() != null) {
      breadcrumb.setMessage(scrubPiiText(breadcrumb.getMessage()));
    }

    final Map<String, Object> data = breadcrumb.getData();
    if (data == null || data.isEmpty()) {
      return breadcrumb;
    }

    final Map<String, Object> sanitized = sanitizeMap(data);
    sanitized.forEach(breadcrumb::setData);
    return breadcrumb;
  }

  static String scrubPiiText(final String input) {
    if (input == null || input.isEmpty()) {
      return input;
    }

    String result = EMAIL_PATTERN.matcher(input).replaceAll(EMAIL_REDACTED);
    result = PHONE_PATTERN.matcher(result).replaceAll(PHONE_REDACTED);
    result = PLATE_PATTERN.matcher(result).replaceAll(PLATE_REDACTED);
    return result;
  }

  private static void sanitizeRequest(final Request request) {
    if (request == null) {
      return;
    }

    request.setCookies(null);

    final Map<String, String> headers = request.getHeaders();
    if (headers != null && !headers.isEmpty()) {
      final Map<String, String> sanitizedHeaders = new LinkedHashMap<>();
      headers.entrySet()
        .stream()
        .filter(entry -> entry.getKey() != null)
        .filter(entry -> !SENSITIVE_HEADER_NAMES.contains(entry.getKey().toLowerCase(Locale.ROOT)))
        .forEach(entry -> sanitizedHeaders.put(entry.getKey(), scrubPiiText(entry.getValue())));
      request.setHeaders(sanitizedHeaders);
    }

    if (request.getQueryString() != null) {
      request.setQueryString(scrubPiiText(request.getQueryString()));
    }

    final Object data = request.getData();
    if (data instanceof String text) {
      request.setData(scrubPiiText(text));
    } else if (data instanceof Map<?, ?> map) {
      request.setData(sanitizeWildcardMap(map));
    }
  }

  private static void sanitizeMessage(final Message message) {
    if (message == null) {
      return;
    }

    if (message.getFormatted() != null) {
      message.setFormatted(scrubPiiText(message.getFormatted()));
    }
    if (message.getMessage() != null) {
      message.setMessage(scrubPiiText(message.getMessage()));
    }
  }

  private static void sanitizeExceptions(final List<SentryException> exceptions) {
    if (exceptions == null || exceptions.isEmpty()) {
      return;
    }

    exceptions.stream()
      .filter(ex -> ex != null && ex.getValue() != null)
      .forEach(ex -> ex.setValue(scrubPiiText(ex.getValue())));
  }

  private static void sanitizeExtras(final SentryEvent event) {
    final Map<String, Object> extras = event.getExtras();
    if (extras == null || extras.isEmpty()) {
      return;
    }

    final Map<String, Object> sanitized = sanitizeMap(extras);
    sanitized.forEach(event::setExtra);
  }

  private static void sanitizeBreadcrumbs(final List<Breadcrumb> breadcrumbs) {
    if (breadcrumbs == null || breadcrumbs.isEmpty()) {
      return;
    }

    breadcrumbs.forEach(breadcrumb -> sanitizeBreadcrumb(breadcrumb, null));
  }

  private static Map<String, Object> sanitizeMap(final Map<String, Object> source) {
    if (source == null || source.isEmpty()) {
      return Collections.emptyMap();
    }

    final Map<String, Object> sanitized = new LinkedHashMap<>();
    source.forEach((final String key, final Object value) -> sanitized.put(key, sanitizeEntryValue(key, value)));
    return sanitized;
  }

  private static Map<String, Object> sanitizeWildcardMap(final Map<?, ?> source) {
    final Map<String, Object> sanitized = new LinkedHashMap<>();
    source.forEach((final Object key, final Object value) -> {
      final String stringKey = key == null ? "" : String.valueOf(key);
      sanitized.put(stringKey, sanitizeEntryValue(stringKey, value));
    });
    return sanitized;
  }

  private static Object sanitizeEntryValue(final String key, final Object value) {
    if (isSensitiveKey(key)) {
      return REDACTED;
    }
    if (value instanceof String text) {
      return scrubPiiText(text);
    }
    if (value instanceof Map<?, ?> nestedMap) {
      return sanitizeWildcardMap(nestedMap);
    }
    return value;
  }

  private static boolean isSensitiveKey(final String key) {
    if (key == null || key.isBlank()) {
      return false;
    }

    final String normalized = key.toLowerCase(Locale.ROOT);
    return SENSITIVE_KEYS.contains(normalized);
  }
}
