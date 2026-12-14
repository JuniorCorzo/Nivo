package dev.angelcorzo.nivo.infrastructure.adapter.notifications.utils;

public final class EmailAddressParser {

  private EmailAddressParser() {
    throw new UnsupportedOperationException("Utility class");
  }

  public record ParsedEmailAddress(String name, String email) {
  }

  /**
   * Parses an email string that may be formatted as plain email ({@code "user@example.com"}) or RFC 822 format
   * ({@code "User Name <user@example.com>"}, {@code "User<user@example.com>"},
   * {@code "\"User Name\" <user@example.com>"}).
   *
   * @param input
   *          Raw email address string
   * @return ParsedEmailAddress containing extracted name (or null) and sanitized email address
   */
  public static ParsedEmailAddress parse(final String input) {
    if (input == null || input.isBlank()) {
      return new ParsedEmailAddress(null, "");
    }

    final String trimmed = input.trim();
    if (!trimmed.endsWith(">")) {
      return new ParsedEmailAddress(null, trimmed);
    }

    final int openAngle = trimmed.lastIndexOf('<');
    if (openAngle < 0) {
      return new ParsedEmailAddress(null, trimmed);
    }

    final String emailPart = trimmed.substring(openAngle + 1, trimmed.length() - 1).trim();
    if (!isValidBracketedEmail(emailPart)) {
      return new ParsedEmailAddress(null, trimmed);
    }

    final String name = extractDisplayName(trimmed.substring(0, openAngle));
    return new ParsedEmailAddress(name, emailPart);
  }

  private static boolean isValidBracketedEmail(final String email) {
    return email.contains("@")
      && email.indexOf('<') < 0
      && email.indexOf('>') < 0
      && email.chars().noneMatch(Character::isWhitespace);
  }

  private static String extractDisplayName(final String rawName) {
    String name = rawName.trim();
    if (name.startsWith("\"") && name.endsWith("\"") && name.length() >= 2) {
      name = name.substring(1, name.length() - 1).trim();
    }
    return name.isEmpty() ? null : name;
  }
}
