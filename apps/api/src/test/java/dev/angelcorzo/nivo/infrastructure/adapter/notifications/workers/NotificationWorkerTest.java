package dev.angelcorzo.nivo.infrastructure.adapter.notifications.workers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import dev.angelcorzo.nivo.domain.model.commons.notifications.events.SendNotificationEvent;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.exceptions.NotificationDeliveryException;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.processors.NotificationProcessor;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.queues.SendNotificationQueue;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.ResourceAccessException;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationWorker Unit Tests")
class NotificationWorkerTest {

  @Mock
  private SendNotificationQueue queue;

  @Mock
  private NotificationProcessor notificationProcessor;

  @InjectMocks
  private NotificationWorker worker;

  @Test
  @DisplayName("Should start application and handle loop without exception")
  void shouldStartApplication() throws Exception {
    lenient().when(queue.take()).thenThrow(new InterruptedException());

    worker.onStartApplication();
    Thread.sleep(100);
  }

  @Test
  @DisplayName("Should log NotificationDeliveryException without raw throwable cause chain")
  void shouldLogNotificationDeliveryExceptionWithoutCauseChain() throws Exception {
    final Logger logger = (Logger) LoggerFactory.getLogger(NotificationWorker.class);
    final ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);

    final SendNotificationEvent event = mock(SendNotificationEvent.class);
    final ResourceAccessException rawCause = new ResourceAccessException(
      "I/O error for https://graph.facebook.com/v22.0/123/messages?appsecret_proof=super-secret-proof token=test-system-token");
    final NotificationDeliveryException deliveryException = new NotificationDeliveryException(
      500,
      "META_WHATSAPP",
      "Meta WhatsApp transport error: appsecret_proof=[REDACTED]",
      true,
      rawCause);

    final CountDownLatch errorLoggedLatch = new CountDownLatch(1);
    when(queue.take()).thenReturn(event).thenAnswer(invocation -> {
      errorLoggedLatch.countDown();
      throw new InterruptedException();
    });
    doThrow(deliveryException).when(notificationProcessor).processEvent(event);

    try {
      worker.onStartApplication();
      assertThat(errorLoggedLatch.await(2, TimeUnit.SECONDS)).isTrue();
      final List<ILoggingEvent> errorEvents = appender.list.stream()
        .filter(loggingEvent -> loggingEvent.getLevel() == Level.ERROR)
        .toList();

      assertThat(errorEvents).hasSize(1);
      final ILoggingEvent errorEvent = errorEvents.getFirst();
      assertThat(errorEvent.getThrowableProxy()).isNull();
      assertThat(errorEvent.getFormattedMessage())
        .contains("META_WHATSAPP")
        .contains("500")
        .contains("true")
        .contains("appsecret_proof=[REDACTED]")
        .doesNotContain("super-secret-proof")
        .doesNotContain("test-system-token");
    } finally {
      logger.detachAppender(appender);
      appender.stop();
    }
  }
}
