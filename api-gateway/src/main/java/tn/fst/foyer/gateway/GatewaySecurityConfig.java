package tn.fst.foyer.gateway;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class GatewaySecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            .csrf(csrf -> csrf.ignoringRequestMatchers(
                "/api/blocs/add",
                "/api/chambres/add",
                "/api/blocs/affecter-chambre-bloc"))
            .authorizeHttpRequests(auth -> auth
                    .requestMatchers("/api/blocs/**", "/api/chambres/**").authenticated()
                    .anyRequest().permitAll())
            .httpBasic(Customizer.withDefaults())
            .build();
    }
}