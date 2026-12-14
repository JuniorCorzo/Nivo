package dev.angelcorzo.nivo.domain.usecase.notification;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.notificationpreferences.NotificationPreferences;
import dev.angelcorzo.nivo.domain.model.notificationpreferences.gateways.NotificationPreferencesRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Retrieves all notification event/channel preferences for the currently authenticated user.
 */
@RequiredArgsConstructor
public class GetNotificationPreferencesByUserUseCase {
  private final NotificationPreferencesRepository notificationPreferencesRepository;
  private final AuthenticationContextGateway authenticationContextGateway;

  /**
   * Returns all notification preferences belonging to the authenticated user.
   *
   * @return user notification preferences
   */
  public List<NotificationPreferences> execute() {
    UUID userId = authenticationContextGateway.getCurrentUserId();

    return notificationPreferencesRepository.findAllByUserId(userId);
  }
}
