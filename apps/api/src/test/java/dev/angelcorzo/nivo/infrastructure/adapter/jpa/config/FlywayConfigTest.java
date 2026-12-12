package dev.angelcorzo.nivo.infrastructure.adapter.jpa.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.List;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.Environment;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;

@ExtendWith(MockitoExtension.class)
class FlywayConfigTest {

  @Mock
  private Environment environment;

  @Test
  @DisplayName("Should include seeds location when 'dev' profile is active")
  void shouldIncludeSeedsWhenDevProfileIsActive() {
    when(environment.getActiveProfiles()).thenReturn(new String[]{"dev"});
    final String locations = "classpath:db/migration,classpath:db/seeds";
    final FlywayConfig flywayConfig = new FlywayConfig(environment, locations);

    final String[] effectiveLocations = flywayConfig.resolveEffectiveLocations();

    assertThat(effectiveLocations).containsExactly("classpath:db/migration", "classpath:db/seeds");
  }

  @Test
  @DisplayName("Should include seeds location when 'local' profile is active")
  void shouldIncludeSeedsWhenLocalProfileIsActive() {
    when(environment.getActiveProfiles()).thenReturn(new String[]{"local"});
    final String locations = "classpath:db/migration,classpath:db/seeds";
    final FlywayConfig flywayConfig = new FlywayConfig(environment, locations);

    final String[] effectiveLocations = flywayConfig.resolveEffectiveLocations();

    assertThat(effectiveLocations).containsExactly("classpath:db/migration", "classpath:db/seeds");
  }

  @Test
  @DisplayName("Should filter out seeds location when 'prod' profile is active")
  void shouldFilterOutSeedsWhenProdProfileIsActive() {
    when(environment.getActiveProfiles()).thenReturn(new String[]{"prod"});
    final String locations = "classpath:db/migration,classpath:db/seeds";
    final FlywayConfig flywayConfig = new FlywayConfig(environment, locations);

    final String[] effectiveLocations = flywayConfig.resolveEffectiveLocations();

    assertThat(effectiveLocations).containsExactly("classpath:db/migration");
  }

  @Test
  @DisplayName("Should filter out seeds location when running without dev or local profile (e.g. test or default)")
  void shouldFilterOutSeedsWhenNoDevProfileIsActive() {
    when(environment.getActiveProfiles()).thenReturn(new String[]{"test"});
    final String locations = "classpath:db/migration,classpath:db/seeds";
    final FlywayConfig flywayConfig = new FlywayConfig(environment, locations);

    final String[] effectiveLocations = flywayConfig.resolveEffectiveLocations();

    assertThat(effectiveLocations).containsExactly("classpath:db/migration");
  }

  @Test
  @DisplayName("Should initialize default resilience properties correctly")
  void shouldInitializeDefaultResilienceProperties() {
    final FlywayConfig flywayConfig = new FlywayConfig(environment, "classpath:db/migration");

    assertThat(flywayConfig.isOutOfOrder()).isTrue();
    assertThat(flywayConfig.isValidateOnMigrate()).isTrue();
    assertThat(flywayConfig.isCleanDisabled()).isTrue();
    assertThat(flywayConfig.isBaselineOnMigrate()).isFalse();
    assertThat(flywayConfig.getConnectRetries()).isEqualTo(10);
    assertThat(flywayConfig.getConnectRetriesInterval()).isEqualTo(5);
    assertThat(flywayConfig.getLockRetryCount()).isEqualTo(50);
    assertThat(flywayConfig.getSchemas()).isEqualTo("nivo,public");
    assertThat(flywayConfig.getDefaultSchema()).isEqualTo("nivo");
  }

  @Test
  @DisplayName("Should honor custom resilience properties provided via full constructor")
  void shouldHonorCustomResilienceProperties() {
    final FlywayConfig flywayConfig = new FlywayConfig(
      environment,
      "classpath:custom/migration",
      false,
      false,
      false,
      true,
      20,
      10,
      100,
      "tenant_a,public",
      "tenant_a");

    assertThat(flywayConfig.isOutOfOrder()).isFalse();
    assertThat(flywayConfig.isValidateOnMigrate()).isFalse();
    assertThat(flywayConfig.isCleanDisabled()).isFalse();
    assertThat(flywayConfig.isBaselineOnMigrate()).isTrue();
    assertThat(flywayConfig.getConnectRetries()).isEqualTo(20);
    assertThat(flywayConfig.getConnectRetriesInterval()).isEqualTo(10);
    assertThat(flywayConfig.getLockRetryCount()).isEqualTo(100);
    assertThat(flywayConfig.getSchemas()).isEqualTo("tenant_a,public");
    assertThat(flywayConfig.getDefaultSchema()).isEqualTo("tenant_a");
  }

  @Test
  @DisplayName("Should not register Flyway beans when spring.flyway.enabled is false")
  void shouldDisableFlywayBeanWhenSpringFlywayEnabledIsFalse() {
    final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
      .withUserConfiguration(FlywayConfig.class)
      .withBean(DataSource.class, () -> mock(DataSource.class))
      .withPropertyValues("spring.flyway.enabled=false");

    contextRunner.run(context -> {
      assertThat(context).doesNotHaveBean(FlywayConfig.class);
      assertThat(context).doesNotHaveBean(Flyway.class);
    });
  }

  @Test
  @DisplayName("Should default spring.flyway.enabled to false in application-prod.yaml")
  void shouldDefaultSpringFlywayEnabledToFalseInProdProfile() throws IOException {
    final YamlPropertySourceLoader loader = new YamlPropertySourceLoader();
    final List<PropertySource<?>> propertySources = loader.load(
      "application-prod",
      new ClassPathResource("application-prod.yaml"));
    final StandardEnvironment prodEnvironment = new StandardEnvironment();
    propertySources.forEach(prodEnvironment.getPropertySources()::addFirst);

    final String rawProperty = (String) propertySources.getFirst().getProperty("spring.flyway.enabled");
    assertThat(rawProperty).isEqualTo("${SPRING_FLYWAY_ENABLED:false}");
    assertThat(prodEnvironment.getProperty("spring.flyway.enabled", Boolean.class)).isFalse();
  }
}
