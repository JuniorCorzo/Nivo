package dev.angelcorzo.nivo.infrastructure.adapter.notifications.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationsChannel;
import dev.angelcorzo.nivo.domain.model.users.Users;
import dev.angelcorzo.nivo.domain.model.users.gateways.UsersRepository;
import dev.angelcorzo.nivo.domain.model.users.valueobject.UserReference;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.config.MetaWhatsAppProperties;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationRecipientResolver Unit Tests")
class NotificationRecipientResolverTest {

  @Mock
  private UsersRepository usersRepository;

  @Mock
  private MetaWhatsAppProperties metaWhatsAppProperties;

  @InjectMocks
  private NotificationRecipientResolver resolver;

  @BeforeEach
  void setUp() {
    lenient().when(metaWhatsAppProperties.getDefaultCountryCode()).thenReturn("57");
  }

  @Test
  @DisplayName("Should return actor user reference when email matches actor user email")
  void shouldReturnActorWhenEmailMatches() {
    Users actor = Users.builder().id(UUID.randomUUID()).email("actor@test.com").build();

    UserReference ref = resolver.resolve(actor, "actor@test.com", NotificationsChannel.EMAIL);

    assertThat(ref).isNotNull();
    assertThat(ref.id()).isEqualTo(actor.getId());
  }

  @Test
  @DisplayName("Should search repository when email does not match actor user")
  void shouldSearchRepositoryWhenEmailDiffers() {
    Users actor = Users.builder().id(UUID.randomUUID()).email("actor@test.com").build();
    Users recipient = Users.builder().id(UUID.randomUUID()).email("other@test.com").build();

    when(usersRepository.findByEmail("other@test.com")).thenReturn(Optional.of(recipient));

    UserReference ref = resolver.resolve(actor, "other@test.com", NotificationsChannel.EMAIL);

    assertThat(ref).isNotNull();
    assertThat(ref.id()).isEqualTo(recipient.getId());
  }

  @Test
  @DisplayName("Should return null when recipient is not found in repository")
  void shouldReturnNullWhenUserNotFound() {
    Users actor = Users.builder().id(UUID.randomUUID()).email("actor@test.com").build();

    when(usersRepository.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

    UserReference ref = resolver.resolve(actor, "unknown@test.com", NotificationsChannel.EMAIL);

    assertThat(ref).isNull();
  }

  @Test
  @DisplayName("Should return null for WhatsApp channel when actor contactInfo does not match")
  void shouldReturnNullForWhatsApp() {
    final Users actor = Users.builder().id(UUID.randomUUID()).email("actor@test.com").build();

    final UserReference ref = resolver.resolve(actor, "+573001234567", NotificationsChannel.WHATSAPP);

    assertThat(ref).isNull();
  }

  @Test
  @DisplayName("Should resolve actor user reference for WhatsApp when normalized phone matches contactInfo")
  void shouldResolveActorForWhatsAppWhenPhoneMatchesContactInfo() {
    final Users actor = Users.builder()
      .id(UUID.randomUUID())
      .email("actor@test.com")
      .contactInfo("+57 300-123-4567")
      .build();

    final UserReference ref = resolver.resolve(actor, "573001234567", NotificationsChannel.WHATSAPP);

    assertThat(ref).isNotNull();
    assertThat(ref.id()).isEqualTo(actor.getId());
  }

  @Test
  @DisplayName("Should resolve actor for WhatsApp when local 10-digit phone matches E.164 contactInfo")
  void shouldResolveActorForWhatsAppWhenLocalPhoneMatchesE164ContactInfo() {
    final Users actor = Users.builder()
      .id(UUID.randomUUID())
      .email("actor@test.com")
      .contactInfo("+57 300-123-4567")
      .build();

    final UserReference ref = resolver.resolve(actor, "3001234567", NotificationsChannel.WHATSAPP);

    assertThat(ref).isNotNull();
    assertThat(ref.id()).isEqualTo(actor.getId());
  }

  @Test
  @DisplayName("Should accept '+57' default country code when resolving Colombian WhatsApp recipient")
  void shouldUseConfiguredDefaultCountryCode() {
    when(metaWhatsAppProperties.getDefaultCountryCode()).thenReturn("+57");
    final Users actor = Users.builder()
      .id(UUID.randomUUID())
      .email("actor@test.com")
      .contactInfo("+57 300-123-4567")
      .build();

    final UserReference ref = resolver.resolve(actor, "3001234567", NotificationsChannel.WHATSAPP);

    assertThat(ref).isNotNull();
    assertThat(ref.id()).isEqualTo(actor.getId());
  }

  @Test
  @DisplayName("Should not match local phone when configured default country code is unsupported")
  void shouldNotMatchLocalPhoneWhenDefaultCountryCodeIsUnsupported() {
    when(metaWhatsAppProperties.getDefaultCountryCode()).thenReturn("58");
    final Users actor = Users.builder()
      .id(UUID.randomUUID())
      .email("actor@test.com")
      .contactInfo("+58 300-123-4567")
      .build();

    final UserReference ref = resolver.resolve(actor, "3001234567", NotificationsChannel.WHATSAPP);

    assertThat(ref).isNull();
  }

  @Test
  @DisplayName("Should return null when WhatsApp destination is malformed even if digits match actor contactInfo")
  void shouldReturnNullForMalformedWhatsAppDestination() {
    final Users actor = Users.builder()
      .id(UUID.randomUUID())
      .email("actor@test.com")
      .contactInfo("+573001234567")
      .build();

    final UserReference ref = resolver.resolve(actor, "573001234567x", NotificationsChannel.WHATSAPP);

    assertThat(ref).isNull();
  }
}
