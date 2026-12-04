package com.vsaas.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

/**
 * 出站 HTTP 调用统一使用这里的 RestTemplate。
 * RestTemplate 默认没有超时：下游服务挂起时会一直占住调用线程，
 * 在定时任务与回调链路里会逐渐拖垮整个服务，因此强制设置连接/读取超时。
 */
@Configuration
@EnableConfigurationProperties(RestClientConfig.HttpClientProperties.class)
public class RestClientConfig {

    @Bean
    public RestTemplate restTemplate(HttpClientProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) props.getConnectTimeout().toMillis());
        factory.setReadTimeout((int) props.getReadTimeout().toMillis());
        return new RestTemplate(factory);
    }

    @ConfigurationProperties(prefix = "vsaas.http")
    public static class HttpClientProperties {
        private Duration connectTimeout = Duration.ofSeconds(3);
        private Duration readTimeout = Duration.ofSeconds(8);

        public Duration getConnectTimeout() {
            return connectTimeout;
        }

        public void setConnectTimeout(Duration connectTimeout) {
            this.connectTimeout = connectTimeout;
        }

        public Duration getReadTimeout() {
            return readTimeout;
        }

        public void setReadTimeout(Duration readTimeout) {
            this.readTimeout = readTimeout;
        }
    }
}
