package dev.angelcorzo.nivo.config;

import dev.angelcorzo.nivo.domain.usecase.rate.engine.PricingEngine;
import dev.angelcorzo.nivo.domain.usecase.rate.engine.stages.*;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.aop.framework.autoproxy.BeanNameAutoProxyCreator;
import org.springframework.context.annotation.*;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.interceptor.*;

/**
 * Wires domain use cases, notifiers, pricing engine stages, dashboard summary strategies, and automatic transactional
 * proxying without leaking Spring annotations into the domain layer.
 *
 * <p>
 * All beans matching {@code *UseCase} are wrapped by {@link #transactionAutoProxy()} with {@code PROPAGATION_REQUIRED}
 * and rollback on any {@link Exception}.
 */
@Configuration
@EnableTransactionManagement
@EnableAspectJAutoProxy
@ComponentScan(basePackages = "dev.angelcorzo.nivo.domain.usecase", includeFilters = {
  @ComponentScan.Filter(type = FilterType.REGEX, pattern = "^.+UseCase$"),
  @ComponentScan.Filter(type = FilterType.REGEX, pattern = "^.+Notifier$")}, useDefaultFilters = false)
@RequiredArgsConstructor
public class UseCasesConfig {
  /**
   * Configures and provides the {@link PlatformTransactionManager} bean. This bean is responsible for managing
   * transactions in the application.
   *
   * @param entityManagerFactory
   *          The JPA {@link jakarta.persistence.EntityManagerFactory}.
   * @return A configured {@link JpaTransactionManager}.
   */
  @Bean
  public PlatformTransactionManager transactionManager(LocalContainerEntityManagerFactoryBean entityManagerFactory) {
    JpaTransactionManager transactionManager = new JpaTransactionManager();
    transactionManager.setEntityManagerFactory(entityManagerFactory.getObject());
    return transactionManager;
  }

  /**
   * Builds the default transaction interceptor applied to all {@code *UseCase} beans, rolling back on any
   * {@link Exception}.
   *
   * @param transactionManager
   *          platform transaction manager backed by JPA
   * @return configured transaction interceptor
   */
  @Bean
  public TransactionInterceptor customTransactionInterceptor(PlatformTransactionManager transactionManager) {
    TransactionInterceptor interceptor = new TransactionInterceptor();
    interceptor.setTransactionManager(transactionManager);

    NameMatchTransactionAttributeSource attributeSource = new NameMatchTransactionAttributeSource();
    RuleBasedTransactionAttribute txAttribute = new RuleBasedTransactionAttribute();
    txAttribute.setPropagationBehavior(RuleBasedTransactionAttribute.PROPAGATION_REQUIRED);

    txAttribute.setRollbackRules(Collections.singletonList(new RollbackRuleAttribute(Exception.class)));

    Map<String, TransactionAttribute> txMap = new HashMap<>();
    txMap.put("*", txAttribute);
    attributeSource.setNameMap(txMap);

    interceptor.setTransactionAttributeSource(attributeSource);
    return interceptor;
  }

  /**
   * Automatically wraps every {@code *UseCase} Spring bean with {@link #customTransactionInterceptor}.
   *
   * @return auto-proxy creator targeting use case beans
   */
  @Bean
  public BeanNameAutoProxyCreator transactionAutoProxy() {
    BeanNameAutoProxyCreator autoProxyCreator = new BeanNameAutoProxyCreator();
    autoProxyCreator.setProxyTargetClass(true);
    autoProxyCreator.setInterceptorNames("customTransactionInterceptor");
    autoProxyCreator.setBeanNames("*UseCase");

    return autoProxyCreator;
  }

  /**
   * Assembles the ordered {@link PricingEngine} pipeline: grace period, base rate, special policy, and daily cap.
   *
   * @return configured pricing engine
   */
  @Bean
  public PricingEngine pricingEngine() {
    return new PricingEngine(
      List.of(new GracePeriodStage(), new BaseRateStage(), new SpecialPolicyStage(), new DayCapStage()));
  }

  @Bean
  public dev.angelcorzo.nivo.domain.usecase.dashboard.strategy.SingleParkingDashboardSummaryStrategy singleParkingDashboardSummaryStrategy(
    dev.angelcorzo.nivo.domain.model.dashboard.gateways.DailySummaryGateway dailyGateway,
    dev.angelcorzo.nivo.domain.model.dashboard.gateways.HourlyOccupancyGateway hourlyGateway,
    dev.angelcorzo.nivo.domain.model.parkinglots.gateways.ParkingLotsRepository parkingLotsRepository) {
    return new dev.angelcorzo.nivo.domain.usecase.dashboard.strategy.SingleParkingDashboardSummaryStrategy(
      dailyGateway, hourlyGateway, parkingLotsRepository);
  }

  @Bean
  public dev.angelcorzo.nivo.domain.usecase.dashboard.strategy.GlobalTenantDashboardSummaryStrategy globalTenantDashboardSummaryStrategy(
    dev.angelcorzo.nivo.domain.model.dashboard.gateways.DailySummaryGateway dailyGateway,
    dev.angelcorzo.nivo.domain.model.dashboard.gateways.HourlyOccupancyGateway hourlyGateway,
    dev.angelcorzo.nivo.domain.model.parkinglots.gateways.ParkingLotsRepository parkingLotsRepository) {
    return new dev.angelcorzo.nivo.domain.usecase.dashboard.strategy.GlobalTenantDashboardSummaryStrategy(
      dailyGateway, hourlyGateway, parkingLotsRepository);
  }
}
