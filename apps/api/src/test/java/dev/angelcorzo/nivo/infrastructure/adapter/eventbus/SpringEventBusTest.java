package dev.angelcorzo.nivo.infrastructure.adapter.eventbus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import dev.angelcorzo.nivo.domain.model.commons.events.Event;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@ExtendWith(MockitoExtension.class)
@DisplayName("SpringEventBus Unit Tests")
class SpringEventBusTest {

  @Mock
  private ApplicationEventPublisher applicationEventPublisher;

  @InjectMocks
  private SpringEventBus springEventBus;

  @AfterEach
  void clearTransactionSynchronization() {
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.clearSynchronization();
    }
  }

  @Test
  @DisplayName("Should publish event asynchronously through ApplicationEventPublisher")
  void shouldPublishEvent() {
    final Event event = this.sampleEvent();

    final CompletableFuture<Void> future = springEventBus.publish(event);
    future.join();

    assertThat(future).isCompleted();
    verify(applicationEventPublisher).publishEvent(event);
  }

  @Test
  @DisplayName("Should defer event publication until after transaction commit")
  void shouldDeferPublishUntilAfterCommitWhenTransactionIsActive() {
    TransactionSynchronizationManager.initSynchronization();
    final Event event = this.sampleEvent();

    final CompletableFuture<Void> future = springEventBus.publish(event);

    assertThat(future).isNotDone();
    verifyNoInteractions(applicationEventPublisher);

    TransactionSynchronizationManager.getSynchronizations()
      .forEach(TransactionSynchronization::afterCommit);
    future.join();

    assertThat(future).isCompleted();
    verify(applicationEventPublisher).publishEvent(event);
  }

  @Test
  @DisplayName("Should cancel pending event publication when transaction rolls back")
  void shouldNotPublishWhenTransactionRollsBack() {
    TransactionSynchronizationManager.initSynchronization();
    final Event event = this.sampleEvent();

    final CompletableFuture<Void> future = springEventBus.publish(event);

    TransactionSynchronizationManager.getSynchronizations()
      .forEach(sync -> sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));

    assertThat(future).isCancelled();
    verifyNoInteractions(applicationEventPublisher);
  }

  @Test
  @DisplayName("Should log error and preserve failed future when async event publication throws")
  void shouldLogErrorWhenAsyncPublishThrows() {
    final Logger logger = (Logger) LoggerFactory.getLogger(SpringEventBus.class);
    final ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);

    final Event event = this.sampleEvent();
    doThrow(new RuntimeException("Listener failure"))
      .when(applicationEventPublisher)
      .publishEvent(event);

    try {
      final CompletableFuture<Void> future = springEventBus.publish(event);

      assertThatThrownBy(future::join)
        .isInstanceOf(CompletionException.class)
        .hasCauseInstanceOf(RuntimeException.class)
        .hasMessageContaining("Listener failure");

      final List<ILoggingEvent> errorEvents = appender.list.stream()
        .filter(loggingEvent -> loggingEvent.getLevel() == Level.ERROR)
        .toList();
      assertThat(errorEvents).hasSize(1);
      assertThat(errorEvents.getFirst().getFormattedMessage()).contains("TEST_EVENT");
    } finally {
      logger.detachAppender(appender);
      appender.stop();
    }
  }

  private Event sampleEvent() {
    return new Event() {
      @Override
      public String event() {
        return "TEST_EVENT";
      }

      @Override
      public LocalDateTime occurredAt() {
        return LocalDateTime.now();
      }
    };
  }
}
