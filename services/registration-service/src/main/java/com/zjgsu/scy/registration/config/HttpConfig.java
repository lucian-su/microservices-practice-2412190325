package com.zjgsu.scy.registration.config;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;
@Configuration
public class HttpConfig {
    @Bean public RestTemplate restTemplate(@Value("${clients.connect-timeout-ms:2000}") int connect,@Value("${clients.read-timeout-ms:3000}") int read){
        var factory=new SimpleClientHttpRequestFactory();factory.setConnectTimeout(connect);factory.setReadTimeout(read);
        return new RestTemplate(factory);
    }
}
