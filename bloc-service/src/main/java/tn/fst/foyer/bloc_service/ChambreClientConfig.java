package tn.fst.foyer.bloc_service;

import io.micrometer.observation.ObservationRegistry;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class ChambreClientConfig {

    @Bean
    @LoadBalanced
    RestClient.Builder chambreRestClientBuilder(
            ObservationRegistry observationRegistry) {
        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(2_000);
        requestFactory.setReadTimeout(5_000);

        return RestClient.builder()
                .requestFactory(requestFactory)
                .observationRegistry(observationRegistry);
    }
}