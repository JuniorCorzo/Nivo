package dev.angelcorzo.nivo.infrastructure.adapter.notifications.utils;

import static org.assertj.core.api.Assertions.assertThat;

import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationsChannel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("RecipientMaskUtils Tests")
class RecipientMaskUtilsTest {

  @Test
  @DisplayName("Should mask EMAIL recipients via EmailMaskUtils")
  void shouldMaskEmailRecipient() {
    final String masked = RecipientMaskUtils.mask("carlos@nivo.dev", NotificationsChannel.EMAIL);

    assertThat(masked).isEqualTo("c***@nivo.dev");
  }

  @Test
  @DisplayName("Should mask WHATSAPP recipients preserving last four digits")
  void shouldMaskWhatsAppPhoneNumber() {
    final String masked = RecipientMaskUtils.mask("+57 300-123-4567", NotificationsChannel.WHATSAPP);

    assertThat(masked).isEqualTo("***4567");
  }

  @Test
  @DisplayName("Should return wildcard mask for null, blank, or short phone numbers")
  void shouldReturnWildcardForNullBlankOrShortRecipients() {
    assertThat(RecipientMaskUtils.mask(null, NotificationsChannel.WHATSAPP)).isEqualTo("***");
    assertThat(RecipientMaskUtils.mask("   ", NotificationsChannel.WHATSAPP)).isEqualTo("***");
    assertThat(RecipientMaskUtils.mask("1234", NotificationsChannel.WHATSAPP)).isEqualTo("***");
  }
}
