package dev.angelcorzo.nivo.infrastructure.adapter.notifications.services;

import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationsChannel;
import dev.angelcorzo.nivo.domain.model.commons.notifications.exceptions.InvalidPhoneNumberException;
import dev.angelcorzo.nivo.domain.model.users.Users;
import dev.angelcorzo.nivo.domain.model.users.gateways.UsersRepository;
import dev.angelcorzo.nivo.domain.model.users.valueobject.UserReference;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.config.MetaWhatsAppProperties;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.utils.PhoneNumberNormalizer;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationRecipientResolver {
  private static final Pattern NON_DIGITS = Pattern.compile("\\D+");
  private final UsersRepository usersRepository;
  private final MetaWhatsAppProperties metaWhatsAppProperties;

  public UserReference resolve(final Users actorUser, final String recipient, final NotificationsChannel channel) {
    if (channel == null || recipient == null || recipient.isBlank()) {
      return null;
    }

    return switch (channel) {
      case EMAIL -> this.resolveByEmail(actorUser, recipient).map(UserReference::of).orElse(null);
      case WHATSAPP -> this.resolveByPhone(actorUser, recipient).map(UserReference::of).orElse(null);
    };
  }

  private Optional<Users> resolveByEmail(final Users actorUser, final String recipient) {
    return Optional.ofNullable(actorUser)
      .map(Users::getEmail)
      .filter(email -> email.equalsIgnoreCase(recipient))
      .map(ignored -> actorUser)
      .or(() -> Optional.ofNullable(recipient)
        .filter(Predicate.not(String::isBlank))
        .flatMap(this.usersRepository::findByEmail));
  }

  private Optional<Users> resolveByPhone(final Users actorUser, final String recipient) {
    final Optional<String> normalizedRecipient = this.normalizeDestination(recipient);
    if (normalizedRecipient.isEmpty()) {
      return Optional.empty();
    }

    final String targetDigits = normalizedRecipient.get();
    return Optional.ofNullable(actorUser)
      .map(Users::getContactInfo)
      .filter(Predicate.not(String::isBlank))
      .map(this::normalizeContactInfo)
      .filter(contactDigits -> !contactDigits.isEmpty() && contactDigits.equals(targetDigits))
      .map(ignored -> actorUser);
  }

  private Optional<String> normalizeDestination(final String rawPhone) {
    try {
      return Optional.of(PhoneNumberNormalizer.normalize(
        rawPhone,
        this.metaWhatsAppProperties.getDefaultCountryCode()));
    } catch (final InvalidPhoneNumberException | IllegalArgumentException ex) {
      return Optional.empty();
    }
  }

  private String normalizeContactInfo(final String rawPhone) {
    return this.normalizeDestination(rawPhone)
      .orElseGet(() -> NON_DIGITS.matcher(rawPhone).replaceAll(""));
  }
}
