package tn.fst.foyer.bloc_service;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class ChambreClientConfig {

    @Bean
    @LoadBalanced
    RestClient.Builder chambreRestClientBuilder() {
        return RestClient.builder();
    }
}