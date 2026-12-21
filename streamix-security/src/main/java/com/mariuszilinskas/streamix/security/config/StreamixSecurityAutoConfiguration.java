package com.mariuszilinskas.streamix.security.config;

import com.mariuszilinskas.streamix.security.filter.HttpApiKeyFilter;
import com.mariuszilinskas.streamix.security.filter.RoleAuthenticationFilter;
import com.mariuszilinskas.streamix.security.service.InboundApiKeyService;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@AutoConfiguration(
        after = StreamixApiKeyAutoConfiguration.class,
        beforeName = "org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration"
)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableMethodSecurity
public class StreamixSecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(HttpApiKeyFilter.class)
    public HttpApiKeyFilter httpApiKeyFilter(InboundApiKeyService inboundApiKeyService) {
        return new HttpApiKeyFilter(inboundApiKeyService);
    }

    @Bean
    @ConditionalOnMissingBean(RoleAuthenticationFilter.class)
    public RoleAuthenticationFilter roleAuthenticationFilter() {
        return new RoleAuthenticationFilter();
    }

    @Bean
    @ConditionalOnMissingBean(SecurityFilterChain.class)
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            HttpApiKeyFilter httpApiKeyFilter,
            RoleAuthenticationFilter roleAuthenticationFilter
    ) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .addFilterBefore(httpApiKeyFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(roleAuthenticationFilter, HttpApiKeyFilter.class)
                .build();
    }

}
