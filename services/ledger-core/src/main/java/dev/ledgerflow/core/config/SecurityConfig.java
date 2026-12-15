package dev.ledgerflow.core.config;

import dev.ledgerflow.core.shared.adapter.in.web.ActingUserFilter;
import dev.ledgerflow.core.shared.adapter.in.web.ServiceTokenFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    @Bean
    public FilterRegistrationBean<ServiceTokenFilter> serviceTokenFilter(LedgerCoreProperties properties) {
        FilterRegistrationBean<ServiceTokenFilter> registration =
                new FilterRegistrationBean<>(new ServiceTokenFilter(properties.serviceToken()));
        registration.addUrlPatterns("/api/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<ActingUserFilter> actingUserFilter() {
        FilterRegistrationBean<ActingUserFilter> registration = new FilterRegistrationBean<>(new ActingUserFilter());
        registration.addUrlPatterns("/api/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 20);
        return registration;
    }
}
