package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.security.config;

import dev.angelcorzo.nivo.domain.model.authentication.exceptions.TokenInvalidException;
import dev.angelcorzo.nivo.domain.model.commons.exceptions.TokenErrorMessages;
import dev.angelcorzo.nivo.domain.model.users.UserAuthentication;
import dev.angelcorzo.nivo.domain.model.users.enums.Roles;
import dev.angelcorzo.nivo.domain.usecase.auth.ValidateAccessTokenUseCase;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Converts a decoded Spring Security {@link Jwt} into an authenticated {@link UsernamePasswordAuthenticationToken}
 * carrying a {@link UserAuthentication} principal.
 *
 * <p>
 * Enforces token validity through {@link ValidateAccessTokenUseCase}, requires {@code sub}, {@code tenantId}, and
 * {@code role} claims, and tags the active Sentry scope with {@code tenant_id} and user ID for error correlation.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class CustomJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

  private final ValidateAccessTokenUseCase validateAccessTokenUseCase;

  @Override
  public AbstractAuthenticationToken convert(Jwt source) {
    log.debug("Converting JWT to Authentication");
    validateAccessTokenUseCase.validate(source.getTokenValue());
    final String userId = source.getSubject();
    final String tenantId = source.getClaimAsString("tenantId");
    final String role = source.getClaimAsString("role");

    if (userId == null || tenantId == null || role == null)
      throw new TokenInvalidException(TokenErrorMessages.INVALID_TOKEN.toString());

    io.sentry.Sentry.configureScope(scope -> {
      scope.setTag("tenant_id", tenantId);
      io.sentry.protocol.User user = new io.sentry.protocol.User();
      user.setId(userId);
      scope.setUser(user);
    });

    List<SimpleGrantedAuthority> authority = Collections.singletonList(new SimpleGrantedAuthority(role));

    final UserAuthentication userPrincipal = UserAuthentication.builder()
      .userId(UUID.fromString(userId))
      .tenantId(UUID.fromString(tenantId))
      .role(Roles.valueOf(Roles.class, role.replace("ROLE_", "").toUpperCase()))
      .build();

    UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(userPrincipal,
      source, authority);

    log.debug("Converted JWT to Authentication: {}", authenticationToken);
    return authenticationToken;
  }
}
