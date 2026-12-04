package com.vsaas.common.config;

import org.junit.jupiter.api.Test;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class RestClientConfigTest {

    @Test
    void defaultTimeoutsAreBounded() {
        RestClientConfig.HttpClientProperties props = new RestClientConfig.HttpClientProperties();
        assertEquals(Duration.ofSeconds(3), props.getConnectTimeout());
        assertEquals(Duration.ofSeconds(8), props.getReadTimeout());
        assertTrue(props.getConnectTimeout().toMillis() > 0, "RestTemplate 默认无超时，必须显式设置");
        assertTrue(props.getReadTimeout().toMillis() > 0);
    }

    @Test
    void beanUsesRequestFactoryWithTimeouts() {
        RestClientConfig.HttpClientProperties props = new RestClientConfig.HttpClientProperties();
        props.setConnectTimeout(Duration.ofSeconds(1));
        props.setReadTimeout(Duration.ofSeconds(2));
        RestTemplate t = new RestClientConfig().restTemplate(props);
        assertNotNull(t.getRequestFactory());
        assertInstanceOf(SimpleClientHttpRequestFactory.class, t.getRequestFactory());
    }
}
