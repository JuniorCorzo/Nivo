package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.publicapi;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import dev.angelcorzo.nivo.domain.model.commons.valueobjects.AppProperties;
import dev.angelcorzo.nivo.domain.model.payments.gateways.PaymentProviderGateway;

/**
 * Unauthenticated REST entrypoint exposing public feature flags (self-registration availability and digital payment
 * provider readiness) for frontend bootstrap.
 */
@RestController
@RequestMapping("/public/config")
@Tag(name = "Public Configuration", description = "Public feature flags and application configuration")
public class PublicConfigController {

  private final AppProperties appProperties;
  private final PaymentProviderGateway paymentProviderGateway;
  private final boolean paymentEnabled;

  public PublicConfigController(
    final AppProperties appProperties,
    final PaymentProviderGateway paymentProviderGateway,
    @Value("${payment.enabled:false}") final boolean paymentEnabled) {
    this.appProperties = appProperties;
    this.paymentProviderGateway = paymentProviderGateway;
    this.paymentEnabled = paymentEnabled;
  }

  @GetMapping
  @Operation(summary = "Get public application configuration", description = "Retrieves public feature flags such as account creation status and payment module status")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Public configuration retrieved successfully")
  })
  public ResponseEntity<PublicConfigResponse> getConfig() {
    final boolean digitalPaymentsAvailable = this.paymentEnabled && this.paymentProviderGateway.isEnabled();
    return ResponseEntity
      .ok(new PublicConfigResponse(this.appProperties.isAccountCreationEnabled(), digitalPaymentsAvailable));
  }
}
