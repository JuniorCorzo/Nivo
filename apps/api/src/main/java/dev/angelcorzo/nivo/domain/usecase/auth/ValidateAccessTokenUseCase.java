package dev.angelcorzo.nivo.domain.usecase.auth;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationGateway;
import lombok.RequiredArgsConstructor;

/**
 * Validates raw JWT access tokens against signature, expiration, and revocation rules through
 * {@link AuthenticationGateway}.
 */
@RequiredArgsConstructor
public class ValidateAccessTokenUseCase {
  private final AuthenticationGateway authenticationGateway;

  /**
   * Validates the supplied access token, throwing a domain token exception if invalid or expired.
   *
   * @param accessToken
   *          raw bearer JWT string
   */
  public void validate(String accessToken) {
    this.authenticationGateway.validateToken(accessToken);
  }
}
