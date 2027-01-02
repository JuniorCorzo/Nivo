package dev.angelcorzo.nivo.infrastructure.adapter.eventbus;

import dev.angelcorzo.nivo.domain.model.commons.events.Event;
import dev.angelcorzo.nivo.domain.model.commons.events.EventBus;
import java.util.concurrent.CompletableFuture;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@Component
@RequiredArgsConstructor
public class SpringEventBus implements EventBus {
  private final ApplicationEventPublisher applicationEventPublisher;

  @Override
  public CompletableFuture<Void> publish(final Event event) {
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      final CompletableFuture<Void> future = new CompletableFuture<>();
      TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
        @Override
        public void afterCommit() {
          publishAsync(event).whenComplete((ignored, error) -> {
            if (error != null) {
              future.completeExceptionally(error);
              return;
            }
            future.complete(null);
          });
        }

        @Override
        public void afterCompletion(final int status) {
          if (status != STATUS_COMMITTED) {
            future.cancel(false);
          }
        }
      });
      return future;
    }

    return this.publishAsync(event);
  }

  private CompletableFuture<Void> publishAsync(final Event event) {
    return CompletableFuture.runAsync(() -> this.applicationEventPublisher.publishEvent(event))
      .whenComplete((ignored, error) -> {
        if (error != null) {
          log.error("Failed to publish domain event type={}", event != null ? event.event() : "null", error);
        }
      });
  }
}
