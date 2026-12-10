package dev.angelcorzo.nivo.infrastructure.adapter.jpa.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import dev.angelcorzo.nivo.domain.model.commons.encryption.gateways.EncryptionGateway;
import java.util.concurrent.atomic.AtomicReference;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.Environment;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;

class JpaConfigTest {

  @Mock
  DataSource dataSource;

  @Mock
  ConfigurableListableBeanFactory beanFactory;

  private DBSecret dbSecretUnderTest;
  private JpaConfig jpaConfigUnderTest;

  @BeforeEach
  void setUp() {
    MockitoAnnotations.openMocks(this);

    jpaConfigUnderTest = new JpaConfig();

    dbSecretUnderTest = DBSecret.builder()
      .username("postgres")
      .password("test-password")
      .url("jdbc:postgresql://localhost:5432/nivo_db?currentSchema=test_scheme")
      .build();
  }

  @Test
  void dbSecretTest() {
    Environment env = Mockito.mock(Environment.class);

    when(env.getProperty("spring.datasource.url"))
      .thenReturn("jdbc:postgresql://localhost:5432/nivo_db?currentSchema=test_scheme");
    when(env.getProperty("spring.datasource.username")).thenReturn("postgres");
    when(env.getProperty("spring.datasource.password")).thenReturn("test-password");

    DBSecret secretResult = jpaConfigUnderTest.dbSecret(env);

    assertEquals(dbSecretUnderTest.getUrl(), secretResult.getUrl());
    assertEquals(dbSecretUnderTest.getUsername(), secretResult.getUsername());
    assertEquals(dbSecretUnderTest.getPassword(), secretResult.getPassword());
  }

  @Test
  void datasourceTest() {
    final AtomicReference<HikariConfig> capturedConfig = new AtomicReference<>();
    final HikariConfig hikariConfig = new HikariConfig();
    hikariConfig.setMaximumPoolSize(7);
    hikariConfig.setMinimumIdle(0);
    hikariConfig.setIdleTimeout(60000L);
    hikariConfig.setMaxLifetime(600000L);
    hikariConfig.setConnectionTimeout(15000L);
    hikariConfig.setKeepaliveTime(0L);

    try (MockedConstruction<HikariDataSource> mockedConstruction = Mockito.mockConstruction(HikariDataSource.class,
      (mock, context) -> capturedConfig.set((HikariConfig) context.arguments().getFirst()))) {
      final HikariDataSource result = (HikariDataSource) jpaConfigUnderTest.datasource(dbSecretUnderTest,
        hikariConfig, "org.postgresql.Driver", "nivo");

      assertNotNull(result);
      assertEquals(1, mockedConstruction.constructed().size());

      final HikariConfig usedConfig = capturedConfig.get();

      assertEquals(dbSecretUnderTest.getUrl(), usedConfig.getJdbcUrl());
      assertEquals(dbSecretUnderTest.getUsername(), usedConfig.getUsername());
      assertEquals(dbSecretUnderTest.getPassword(), usedConfig.getPassword());
      assertEquals("org.postgresql.Driver", usedConfig.getDriverClassName());
      assertEquals("nivo", usedConfig.getSchema());
      assertEquals("nivo,public", usedConfig.getDataSourceProperties().getProperty("currentSchema"));
      assertEquals("SET search_path TO nivo,public", usedConfig.getConnectionInitSql());
      assertEquals(7, usedConfig.getMaximumPoolSize());
      assertEquals(0, usedConfig.getMinimumIdle());
      assertEquals(60000L, usedConfig.getIdleTimeout());
      assertEquals(600000L, usedConfig.getMaxLifetime());
      assertEquals(15000L, usedConfig.getConnectionTimeout());
      assertEquals(0L, usedConfig.getKeepaliveTime());
    }
  }

  @Test
  void hikariConfigBindsSpringDatasourceHikariProperties() {
    final AtomicReference<HikariConfig> capturedConfig = new AtomicReference<>();
    final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
      .withConfiguration(AutoConfigurations.of(ConfigurationPropertiesAutoConfiguration.class))
      .withUserConfiguration(JpaConfig.class)
      .withBean(EncryptionGateway.class, () -> Mockito.mock(EncryptionGateway.class))
      .withPropertyValues(
        "spring.datasource.url=jdbc:postgresql://localhost:5432/nivo_db?currentSchema=nivo",
        "spring.datasource.username=nivo_api",
        "spring.datasource.password=secret",
        "spring.datasource.hikari.maximum-pool-size=8",
        "spring.datasource.hikari.minimum-idle=0",
        "spring.datasource.hikari.idle-timeout=60000",
        "spring.datasource.hikari.max-lifetime=600000",
        "spring.datasource.hikari.connection-timeout=30000",
        "spring.datasource.hikari.keepalive-time=0");

    try (MockedConstruction<HikariDataSource> ignored = Mockito.mockConstruction(HikariDataSource.class,
      (mock, context) -> capturedConfig.set((HikariConfig) context.arguments().getFirst()))) {
      contextRunner.run(context -> {
        final HikariConfig boundConfig = context.getBean("hikariConfig", HikariConfig.class);
        assertEquals(8, boundConfig.getMaximumPoolSize());
        assertEquals(0, boundConfig.getMinimumIdle());
        assertEquals(60000L, boundConfig.getIdleTimeout());
        assertEquals(600000L, boundConfig.getMaxLifetime());
        assertEquals(30000L, boundConfig.getConnectionTimeout());
        assertEquals(0L, boundConfig.getKeepaliveTime());

        final HikariConfig datasourceConfig = capturedConfig.get();
        assertNotNull(datasourceConfig);
        assertEquals(8, datasourceConfig.getMaximumPoolSize());
        assertEquals(0, datasourceConfig.getMinimumIdle());
        assertEquals(60000L, datasourceConfig.getIdleTimeout());
        assertEquals(600000L, datasourceConfig.getMaxLifetime());
        assertEquals(30000L, datasourceConfig.getConnectionTimeout());
        assertEquals(0L, datasourceConfig.getKeepaliveTime());
      });
    }
  }

  @Test
  void entityManagerFactoryTest() {
    LocalContainerEntityManagerFactoryBean result = jpaConfigUnderTest.entityManagerFactory(dataSource, "dialect",
      "nivo", beanFactory);

    assertNotNull(result);
    assertEquals("dialect", result.getJpaPropertyMap().get("hibernate.dialect"));
    assertEquals("nivo", result.getJpaPropertyMap().get("hibernate.default_schema"));
    assertEquals("UTC", result.getJpaPropertyMap().get("hibernate.jdbc.time_zone"));
  }

  @Test
  void dbSecretCircularPlaceholderFallbackTest() {
    Environment env = Mockito.mock(Environment.class);
    when(env.getProperty("spring.datasource.url")).thenThrow(new IllegalArgumentException("Circular placeholder"));
    when(env.getProperty("DB_HOST", "database")).thenReturn("custom-host");
    when(env.getProperty("DB_PORT", "5432")).thenReturn("5432");
    when(env.getProperty("DB_NAME", "nivo_db")).thenReturn("nivo_db");
    when(env.getProperty("DB_SSL_MODE", "require")).thenReturn("require");
    when(env.getProperty("DB_CHANNEL_BINDING", "require")).thenReturn("require");
    when(env.getProperty(eq("spring.datasource.username"), anyString())).thenReturn("postgres");
    when(env.getProperty(eq("spring.datasource.password"), anyString())).thenReturn("pass");

    DBSecret secret = jpaConfigUnderTest.dbSecret(env);
    assertNotNull(secret);
    assertEquals(
      "jdbc:postgresql://custom-host:5432/nivo_db?currentSchema=nivo&sslmode=require&channelBinding=require",
      secret.getUrl());
  }

  @Test
  void dbSecretUnresolvedPlaceholderFallbackTest() {
    Environment env = Mockito.mock(Environment.class);
    when(env.getProperty("spring.datasource.url")).thenReturn("${DB_URL:-jdbc:postgresql://...}");
    when(env.getProperty("DB_HOST", "database")).thenReturn("database");
    when(env.getProperty("DB_PORT", "5432")).thenReturn("5432");
    when(env.getProperty("POSTGRES_DB", "nivo_db")).thenReturn("nivo_db");
    when(env.getProperty("DB_NAME", "nivo_db")).thenReturn("nivo_db");
    when(env.getProperty("DB_SSL_MODE", "require")).thenReturn("require");
    when(env.getProperty("DB_CHANNEL_BINDING", "require")).thenReturn("require");
    when(env.getProperty(eq("spring.datasource.username"), anyString())).thenReturn("postgres");
    when(env.getProperty(eq("spring.datasource.password"), anyString())).thenReturn("pass");

    DBSecret secret = jpaConfigUnderTest.dbSecret(env);
    assertNotNull(secret);
    assertEquals(
      "jdbc:postgresql://database:5432/nivo_db?currentSchema=nivo&sslmode=require&channelBinding=require",
      secret.getUrl());
  }
}
