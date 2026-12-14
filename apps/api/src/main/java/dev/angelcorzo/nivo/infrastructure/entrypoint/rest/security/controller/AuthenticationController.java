package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.security.controller;

import dev.angelcorzo.nivo.domain.model.authentication.AuthResponse;
import dev.angelcorzo.nivo.domain.model.authentication.exceptions.TokenInvalidException;
import dev.angelcorzo.nivo.domain.usecase.auth.LoginUseCase;
import dev.angelcorzo.nivo.domain.usecase.auth.RefreshSessionUseCase;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.commons.dto.Response;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.security.dto.AuthenticationResponseDTO;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.security.dto.UserCredentialsDTO;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.security.mapper.AuthenticationMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.*;

/**
 * REST entrypoint handling JWT authentication, {@code HttpOnly} refresh-token cookie rotation, and session logout.
 */
@RestController
@RequestMapping("/auth")
@Tag(name = "Authentication", description = "Authentication and session management endpoints")
public class AuthenticationController {
  private final int refreshTokenExpiration;
  private final boolean cookieSecure;

  private final LoginUseCase loginUseCase;
  private final RefreshSessionUseCase refreshSessionUseCase;
  private final AuthenticationMapper authenticationMapper;

  public AuthenticationController(@Value("${jwt.refresh-token-expiration}") int refreshTokenExpiration,
    @Value("${security.cookie.secure:true}") boolean cookieSecure,
    LoginUseCase loginUseCase, RefreshSessionUseCase refreshSessionUseCase,
    AuthenticationMapper authenticationMapper) {
    this.refreshTokenExpiration = refreshTokenExpiration;
    this.cookieSecure = cookieSecure;
    this.loginUseCase = loginUseCase;
    this.refreshSessionUseCase = refreshSessionUseCase;
    this.authenticationMapper = authenticationMapper;
  }

  @Operation(summary = "User login", description = "Authenticates user credentials and returns JWT access token with refresh token cookie", security = {})
  @ApiResponses({@ApiResponse(responseCode = "200", description = "Login successful"),
    @ApiResponse(responseCode = "400", description = "Invalid credentials or payload"),
    @ApiResponse(responseCode = "401", description = "Unauthorized")})
  @PostMapping(value = "/login", produces = MediaType.APPLICATION_JSON_VALUE)
  Response<AuthenticationResponseDTO> login(@RequestBody @Valid UserCredentialsDTO userCredentials,
    HttpServletResponse response) {
    AuthResponse authResponse = this.loginUseCase.auth(this.authenticationMapper.toModel(userCredentials));

    final ResponseCookie refreshTokenCookie = this.createCookie(authResponse.refreshToken(),
      refreshTokenExpiration);
    response.addHeader("Set-Cookie", refreshTokenCookie.toString());

    return Response.ok(this.authenticationMapper.toDTO(authResponse), "Login successful");
  }

  @Operation(summary = "Refresh session tokens", description = "Generates new JWT access and refresh tokens using the refreshToken cookie", security = {
    @SecurityRequirement(name = "refreshToken")})
  @ApiResponses({@ApiResponse(responseCode = "200", description = "Session refreshed successfully"),
    @ApiResponse(responseCode = "401", description = "Invalid or expired refresh token")})
  @PostMapping(value = "/refresh", produces = MediaType.APPLICATION_JSON_VALUE)
  Response<AuthenticationResponseDTO> refreshSession(
    @CookieValue(name = "refreshToken", required = false) String refreshToken,
    HttpServletResponse response) {
    if (refreshToken == null || refreshToken.isBlank()) {
      throw new TokenInvalidException("Refresh token cookie is missing");
    }
    AuthResponse newTokens = this.refreshSessionUseCase.refreshAccessToken(refreshToken);

    final ResponseCookie refreshTokenCookie = this.createCookie(newTokens.refreshToken(), refreshTokenExpiration);
    response.addHeader("Set-Cookie", refreshTokenCookie.toString());

    return Response.ok(this.authenticationMapper.toDTO(newTokens), "Refresh successful");
  }

  @Operation(summary = "User logout", description = "Clears the authentication session and refresh token cookie", security = {})
  @ApiResponse(responseCode = "200", description = "Logged out successfully")
  @PostMapping("/logout")
  @ResponseStatus(HttpStatus.OK)
  void logout(HttpServletResponse response) {
    final ResponseCookie refreshTokenCookie = this.createCookie("", 0);
    response.addHeader("Set-Cookie", refreshTokenCookie.toString());
  }

  private ResponseCookie createCookie(String value, int maxAgeSeconds) {
    return ResponseCookie.from("refreshToken", value)
      .httpOnly(true)
      .secure(this.cookieSecure)
      .path("/api")
      .sameSite("Lax")
      .maxAge(Duration.ofSeconds(maxAgeSeconds))
      .build();
  }
}
