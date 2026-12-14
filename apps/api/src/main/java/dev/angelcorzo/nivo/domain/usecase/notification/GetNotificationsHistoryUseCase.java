package dev.angelcorzo.nivo.domain.usecase.notification;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.notificationlogs.NotificationLogs;
import dev.angelcorzo.nivo.domain.model.notificationlogs.gateways.NotificationLogsRepository;
import dev.angelcorzo.nivo.domain.model.users.Users;
import dev.angelcorzo.nivo.domain.model.users.enums.Roles;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Retrieves notification delivery logs with role-based scoping: {@code DRIVER} and {@code OPERATOR} users see only
 * their own logs, while higher roles view all logs for the authenticated tenant.
 */
@RequiredArgsConstructor
public class GetNotificationsHistoryUseCase {
  private static final Set<Roles> ROLES_WITH_LIMITED_TENANT_NOTIFICATION_ACCESS = Set.of(Roles.DRIVER,
    Roles.OPERATOR);

  private final NotificationLogsRepository notificationLogsRepository;
  private final AuthenticationContextGateway authenticationContext;

  /**
   * Fetches notification delivery history scoped by the caller's role and tenant.
   *
   * @return notification delivery log entries
   */
  public List<NotificationLogs> execute() {
    final Users user = this.authenticationContext.getCurrentUser();
    final boolean isRestrictedRole = GetNotificationsHistoryUseCase.ROLES_WITH_LIMITED_TENANT_NOTIFICATION_ACCESS
      .contains(user.getRole());

    if (isRestrictedRole) {
      return this.notificationLogsRepository.findAllByUserId(user.getId());
    }

    final UUID tenantId = this.authenticationContext.getCurrentTenantId();
    return this.notificationLogsRepository.findAllByTenantId(tenantId);
  }
}
