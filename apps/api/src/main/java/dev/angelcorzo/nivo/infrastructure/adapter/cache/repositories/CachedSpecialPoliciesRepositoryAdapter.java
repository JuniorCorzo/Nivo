package dev.angelcorzo.nivo.infrastructure.adapter.cache.repositories;

import dev.angelcorzo.nivo.domain.model.specialpolicies.SpecialPolicies;
import dev.angelcorzo.nivo.domain.model.specialpolicies.gateways.SpecialPoliciesRepository;
import dev.angelcorzo.nivo.infrastructure.adapter.cache.constants.CacheNames;
import dev.angelcorzo.nivo.infrastructure.adapter.cache.eviction.SafeCacheEvictor;
import dev.angelcorzo.nivo.infrastructure.adapter.jpa.specialpolicies.SpecialPoliciesAdapter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

/**
 * Caching decorator for {@link SpecialPoliciesRepository}.
 */
@Primary
@Repository("cachedSpecialPoliciesRepositoryAdapter")
@RequiredArgsConstructor
public class CachedSpecialPoliciesRepositoryAdapter implements SpecialPoliciesRepository {

  @NonNull
  private final SpecialPoliciesAdapter delegate;
  @NonNull
  private final SafeCacheEvictor cacheEvictor;

  @Override
  @Cacheable(value = CacheNames.SPECIAL_POLICIES_KEY, keyGenerator = "cacheKeyGenerator")
  public List<SpecialPolicies> findAllByTenantId(final UUID tenantId) {
    return this.delegate.findAllByTenantId(tenantId);
  }

  @Override
  public Optional<SpecialPolicies> findById(final UUID id) {
    return this.delegate.findById(id);
  }

  @Override
  public Boolean existsById(final UUID id) {
    return this.delegate.existsById(id);
  }

  @Override
  public SpecialPolicies getReferenceById(final UUID id) {
    return this.delegate.getReferenceById(id);
  }

  @Override
  public SpecialPolicies save(final SpecialPolicies entity) {
    final SpecialPolicies saved = this.delegate.save(entity);
    evictSpecialPolicies(saved);
    return saved;
  }

  @Override
  public void deleteById(final UUID uuid) {
    final Optional<SpecialPolicies> existing = this.delegate.findById(uuid);
    this.delegate.deleteById(uuid);
    existing.ifPresent(this::evictSpecialPolicies);
  }

  private void evictSpecialPolicies(final SpecialPolicies policy) {
    if (policy == null || policy.getTenant() == null || policy.getTenant().id() == null) {
      return;
    }
    final UUID tenantId = policy.getTenant().id();
    this.cacheEvictor.evictForTenantAfterCommit(CacheNames.SPECIAL_POLICIES, tenantId, tenantId);
  }
}
