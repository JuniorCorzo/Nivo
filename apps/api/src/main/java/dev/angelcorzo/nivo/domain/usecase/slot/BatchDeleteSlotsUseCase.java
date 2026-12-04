package dev.angelcorzo.nivo.domain.usecase.slot;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.commons.exceptions.ErrorMessagesModel;
import dev.angelcorzo.nivo.domain.model.commons.exceptions.InvalidDomainException;
import dev.angelcorzo.nivo.domain.model.slots.gateways.SlotsRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class BatchDeleteSlotsUseCase {
  private final SlotsRepository slotRepository;
  private final AuthenticationContextGateway authenticationContext;

  public void execute(List<UUID> slotIds) {
    if (slotIds == null || slotIds.isEmpty()) {
      return;
    }
    final UUID tenantId = this.authenticationContext != null
      ? this.authenticationContext.getCurrentTenantId()
      : null;
    if (tenantId == null) {
      throw new InvalidDomainException(ErrorMessagesModel.TENANT_CONTEXT_REQUIRED.format());
    }
    this.slotRepository.batchDelete(slotIds, tenantId);
  }
}
