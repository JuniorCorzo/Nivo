package dev.angelcorzo.nivo.infrastructure.adapter.notifications.adapters;

import dev.angelcorzo.nivo.domain.model.commons.notifications.NotificationsData;
import dev.angelcorzo.nivo.domain.model.commons.notifications.gateway.NotificationGateway;
import dev.angelcorzo.nivo.domain.model.notificationtemplates.NotificationTemplates;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.clients.EmailProviderClient;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.clients.WhatsAppProviderClient;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.enums.EmailProviderType;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.enums.WhatsAppProviderType;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.services.NotificationsLoggerService;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Pluggable {@link NotificationGateway} implementation that dynamically routes email and WhatsApp dispatches to the
 * configured provider client strategies and centralizes notification lifecycle logging.
 *
 * <p>
 * <strong>Layer:</strong> Infrastructure (Driven Adapter - Pluggable Notification Dispatcher)
 *
 * @author Angel Corzo
 * @since 1.0.0
 */
@Primary
@Component
@Slf4j
public class PluggableNotificationAdapter implements NotificationGateway {

  private final Map<EmailProviderType, EmailProviderClient> clientsByProvider;
  private final EmailProviderType activeProvider;
  private final Map<WhatsAppProviderType, WhatsAppProviderClient> whatsAppClientsByProvider;
  private final WhatsAppProviderType activeWhatsAppProvider;
  private final NotificationsLoggerService notificationsLoggerService;

  public PluggableNotificationAdapter(
    final List<EmailProviderClient> clients,
    final String activeProviderName,
    final NotificationsLoggerService notificationsLoggerService) {
    this(clients, Collections.emptyList(), activeProviderName, WhatsAppProviderType.MOCK.name(),
      notificationsLoggerService);
  }

  @Autowired
  public PluggableNotificationAdapter(
    final List<EmailProviderClient> clients,
    final List<WhatsAppProviderClient> whatsAppClients,
    @Value("${nivo.notification.email.provider:BREVO}") final String activeProviderName,
    @Value("${nivo.notification.whatsapp.provider:MOCK}") final String activeWhatsAppProviderName,
    final NotificationsLoggerService notificationsLoggerService) {
    this.clientsByProvider = new EnumMap<>(EmailProviderType.class);
    for (final EmailProviderClient client : clients) {
      this.clientsByProvider.put(client.getProviderType(), client);
    }
    this.activeProvider = resolveProviderType(activeProviderName);

    this.whatsAppClientsByProvider = new EnumMap<>(WhatsAppProviderType.class);
    for (final WhatsAppProviderClient client : whatsAppClients) {
      this.whatsAppClientsByProvider.put(client.getProviderType(), client);
    }
    this.activeWhatsAppProvider = resolveWhatsAppProviderType(activeWhatsAppProviderName);
    this.notificationsLoggerService = notificationsLoggerService;
    log.info(
      "Initialized PluggableNotificationAdapter (email={}, whatsapp={}, emailProviders={}, whatsappProviders={})",
      this.activeProvider,
      this.activeWhatsAppProvider,
      this.clientsByProvider.keySet(),
      this.whatsAppClientsByProvider.keySet());
  }

  @Override
  public void sendEmail(final NotificationTemplates template, final String to, final NotificationsData content) {
    final EmailProviderClient client = this.clientsByProvider.get(this.activeProvider);
    if (client == null) {
      throw new IllegalStateException(
        "No EmailProviderClient registered for active provider: " + this.activeProvider);
    }

    log.debug("Delegating email dispatch to provider={} for template={}", this.activeProvider,
      template != null ? template.getTemplateReference() : "N/A");

    try {
      client.sendEmail(template, to, content);
      this.notificationsLoggerService.registerLog(template, to);
    } catch (final Exception e) {
      this.notificationsLoggerService.registerLog(template, to, e.getMessage());
      throw e;
    }
  }

  @Override
  public void sendWhatsApp(final NotificationTemplates template, final String to, final NotificationsData content) {
    final WhatsAppProviderClient client = this.whatsAppClientsByProvider.get(this.activeWhatsAppProvider);
    if (client == null) {
      throw new IllegalStateException(
        "No WhatsAppProviderClient registered for active provider: " + this.activeWhatsAppProvider);
    }

    log.debug("Delegating WhatsApp dispatch to provider={} for template={}", this.activeWhatsAppProvider,
      resolveTemplateReference(template));

    try {
      client.sendWhatsApp(template, to, content);
    } catch (final Exception e) {
      this.registerFailureLogSafely(template, to, e);
      throw e;
    }

    this.registerSuccessLogSafely(template, to);
  }

  private void registerSuccessLogSafely(final NotificationTemplates template, final String to) {
    try {
      this.notificationsLoggerService.registerLog(template, to);
    } catch (final Exception logEx) {
      log.error("Failed to persist SENT notification log for template={}",
        resolveTemplateReference(template), logEx);
    }
  }

  private void registerFailureLogSafely(
    final NotificationTemplates template, final String to, final Exception deliveryEx) {
    try {
      this.notificationsLoggerService.registerLog(template, to, deliveryEx.getMessage());
    } catch (final Exception logEx) {
      log.error("Failed to persist FAILED notification log for template={}",
        resolveTemplateReference(template), logEx);
    }
  }

  private static String resolveTemplateReference(final NotificationTemplates template) {
    return template != null ? template.getTemplateReference() : "N/A";
  }

  public EmailProviderType getActiveProvider() {
    return this.activeProvider;
  }

  public WhatsAppProviderType getActiveWhatsAppProvider() {
    return this.activeWhatsAppProvider;
  }

  private static EmailProviderType resolveProviderType(final String providerName) {
    if (providerName == null || providerName.isBlank()) {
      return EmailProviderType.BREVO;
    }
    try {
      return EmailProviderType.valueOf(providerName.trim().toUpperCase(Locale.ROOT));
    } catch (final IllegalArgumentException e) {
      log.warn("Unknown email provider '{}' configured; falling back to default BREVO", providerName);
      return EmailProviderType.BREVO;
    }
  }

  private static WhatsAppProviderType resolveWhatsAppProviderType(final String providerName) {
    if (providerName == null || providerName.isBlank()) {
      return WhatsAppProviderType.MOCK;
    }
    try {
      return WhatsAppProviderType.valueOf(providerName.trim().toUpperCase(Locale.ROOT));
    } catch (final IllegalArgumentException e) {
      throw new IllegalArgumentException(
        "Unknown WhatsApp provider '" + providerName + "'. Expected one of: "
          + java.util.Arrays.toString(WhatsAppProviderType.values()),
        e);
    }
  }
}
