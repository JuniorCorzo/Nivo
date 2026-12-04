package dev.angelcorzo.nivo.domain.usecase.slot;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.commons.exceptions.InvalidDomainException;
import dev.angelcorzo.nivo.domain.model.slots.gateways.SlotsRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("BatchDeleteSlotsUseCase Tests")
class BatchDeleteSlotsUseCaseTest {

  private SlotsRepository slotsRepository;
  private AuthenticationContextGateway authenticationContext;
  private BatchDeleteSlotsUseCase useCase;

  @BeforeEach
  void setUp() {
    slotsRepository = mock(SlotsRepository.class);
    authenticationContext = mock(AuthenticationContextGateway.class);
    useCase = new BatchDeleteSlotsUseCase(slotsRepository, authenticationContext);
  }

  @Test
  @DisplayName("Should throw InvalidDomainException when tenantId is null")
  void shouldThrowWhenTenantIdIsNull() {
    List<UUID> slotIds = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());

    assertThatThrownBy(() -> useCase.execute(slotIds))
      .isInstanceOf(InvalidDomainException.class);

    verifyNoInteractions(slotsRepository);
  }

  @Test
  @DisplayName("Should batch delete slots with tenantId")
  void shouldBatchDeleteSlotsWithTenantId() {
    List<UUID> slotIds = List.of(UUID.randomUUID(), UUID.randomUUID());
    UUID tenantId = UUID.randomUUID();

    when(authenticationContext.getCurrentTenantId()).thenReturn(tenantId);

    useCase.execute(slotIds);

    verify(slotsRepository).batchDelete(slotIds, tenantId);
  }

  @Test
  @DisplayName("Should safely ignore null or empty slot ID lists")
  void shouldSafelyIgnoreNullOrEmptyLists() {
    useCase.execute(null);
    useCase.execute(List.of());

    verifyNoInteractions(slotsRepository);
  }
}
