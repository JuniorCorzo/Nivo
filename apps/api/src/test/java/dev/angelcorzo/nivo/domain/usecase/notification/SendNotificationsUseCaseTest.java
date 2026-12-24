package dev.angelcorzo.nivo.domain.usecase.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import dev.angelcorzo.nivo.domain.model.commons.events.EventBus;
import dev.angelcorzo.nivo.domain.model.commons.notifications.NotificationsData;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationEvents;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationsChannel;
import dev.angelcorzo.nivo.domain.model.commons.notifications.events.SendNotificationEvent;
import dev.angelcorzo.nivo.domain.model.notificationpreferences.gateways.NotificationPreferencesRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("SendNotificationsUseCase Tests")
class SendNotificationsUseCaseTest {

  private EventBus eventBus;
  private NotificationPreferencesRepository notificationPreferencesRepository;
  private SendNotificationsUseCase useCase;

  @BeforeEach
  void setUp() {
    eventBus = mock(EventBus.class);
    notificationPreferencesRepository = mock(NotificationPreferencesRepository.class);
    useCase = new SendNotificationsUseCase(eventBus, notificationPreferencesRepository);
  }

  @Test
  @DisplayName("Should send notification when event is transactional")
  void shouldSendTransactionalNotification() {
    UUID tenantId = UUID.randomUUID();
    UUID actorId = UUID.randomUUID();
    NotificationsData content = mock(NotificationsData.class);

    useCase.send(NotificationEvents.USER_INVITED, NotificationsChannel.EMAIL, "test@example.com", content, tenantId,
      actorId);

    verify(eventBus).publish(any(SendNotificationEvent.class));
  }

  @Test
  @DisplayName("Should send non-transactional notification when enabled in preferences")
  void shouldSendNonTransactionalNotificationWhenEnabled() {
    final UUID tenantId = UUID.randomUUID();
    final UUID actorId = UUID.randomUUID();
    final NotificationsData content = mock(NotificationsData.class);

    when(notificationPreferencesRepository.isEnable(any(NotificationEvents.class), any(NotificationsChannel.class),
      anyString())).thenReturn(true);

    useCase.send(NotificationEvents.TICKET_OPENED, NotificationsChannel.EMAIL, "user@example.com", content,
      tenantId, actorId);

    verify(eventBus).publish(any(SendNotificationEvent.class));
  }

  @Test
  @DisplayName("Should check preferences by recipientUserId for WHATSAPP when user is registered")
  void shouldCheckPreferencesByRecipientUserIdForWhatsAppWhenUserIsRegistered() {
    final UUID tenantId = UUID.randomUUID();
    final UUID actorId = UUID.randomUUID();
    final UUID recipientUserId = UUID.randomUUID();
    final NotificationsData content = mock(NotificationsData.class);

    when(notificationPreferencesRepository.isEnableByUserId(NotificationEvents.TICKET_OPENED,
      NotificationsChannel.WHATSAPP, recipientUserId)).thenReturn(true);

    useCase.send(NotificationEvents.TICKET_OPENED, NotificationsChannel.WHATSAPP, "+573001234567", content,
      tenantId, actorId, recipientUserId);

    verify(notificationPreferencesRepository).isEnableByUserId(NotificationEvents.TICKET_OPENED,
      NotificationsChannel.WHATSAPP, recipientUserId);
    verify(notificationPreferencesRepository, never()).isEnable(any(), any(), anyString());
    verify(eventBus).publish(any(SendNotificationEvent.class));
  }

  @Test
  @DisplayName("Should skip WHATSAPP when registered user disabled preference")
  void shouldSkipWhatsAppWhenRegisteredUserDisabledPreference() {
    final UUID tenantId = UUID.randomUUID();
    final UUID actorId = UUID.randomUUID();
    final UUID recipientUserId = UUID.randomUUID();
    final NotificationsData content = mock(NotificationsData.class);

    when(notificationPreferencesRepository.isEnableByUserId(NotificationEvents.TICKET_OPENED,
      NotificationsChannel.WHATSAPP, recipientUserId)).thenReturn(false);

    useCase.send(NotificationEvents.TICKET_OPENED, NotificationsChannel.WHATSAPP, "+573001234567", content,
      tenantId, actorId, recipientUserId);

    verify(eventBus, never()).publish(any());
  }

  @Test
  @DisplayName("Should publish WHATSAPP for walk-in guest when recipientUserId is null")
  void shouldPublishWhatsAppForWalkInGuestWhenRecipientUserIdIsNull() {
    final UUID tenantId = UUID.randomUUID();
    final UUID actorId = UUID.randomUUID();
    final NotificationsData content = mock(NotificationsData.class);

    useCase.send(NotificationEvents.TICKET_OPENED, NotificationsChannel.WHATSAPP, "+573001234567", content,
      tenantId, actorId, null);

    verifyNoInteractions(notificationPreferencesRepository);
    verify(eventBus).publish(any(SendNotificationEvent.class));
  }

  @Test
  @DisplayName("Should bypass preferences for transactional WHATSAPP events")
  void shouldBypassPreferencesForTransactionalWhatsAppEvents() {
    final UUID tenantId = UUID.randomUUID();
    final UUID actorId = UUID.randomUUID();
    final UUID recipientUserId = UUID.randomUUID();
    final NotificationsData content = mock(NotificationsData.class);

    useCase.send(NotificationEvents.PAYMENT_COMPLETED, NotificationsChannel.WHATSAPP, "+573001234567", content,
      tenantId, actorId, recipientUserId);

    verifyNoInteractions(notificationPreferencesRepository);
    verify(eventBus).publish(any(SendNotificationEvent.class));
  }
}
