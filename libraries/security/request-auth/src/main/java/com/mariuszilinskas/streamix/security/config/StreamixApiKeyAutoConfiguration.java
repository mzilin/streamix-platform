package com.mariuszilinskas.streamix.security.config;

import com.mariuszilinskas.streamix.catalog.StreamixService;
import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import com.mariuszilinskas.streamix.security.service.InboundApiKeyService;
import com.mariuszilinskas.streamix.security.service.InboundApiKeyServiceImpl;
import com.mariuszilinskas.streamix.security.service.OutboundApiKeyService;
import com.mariuszilinskas.streamix.security.service.OutboundApiKeyServiceImpl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Lazy;

@AutoConfiguration
@EnableConfigurationProperties(SecurityProperties.class)
public class StreamixApiKeyAutoConfiguration {

    @Bean
    StreamixService localService(@Value("${spring.application.name}") String name) {
        return StreamixService.fromId(name);
    }

    @Bean
    @Lazy
    @ConditionalOnMissingBean(InboundApiKeyService.class)
    InboundApiKeyServiceImpl inboundApiKeyService(SecurityProperties properties) {
        return new InboundApiKeyServiceImpl(properties);
    }

    @Bean
    @ConditionalOnMissingBean(OutboundApiKeyService.class)
    OutboundApiKeyServiceImpl outboundApiKeyService(StreamixService localService, SecurityProperties properties) {
        return new OutboundApiKeyServiceImpl(localService, properties);
    }

}
