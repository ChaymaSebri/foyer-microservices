package tn.fst.foyer.bloc_service;

import java.util.Optional;
import org.springframework.stereotype.Service;
import java.util.List;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;

import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.micrometer.context.ContextSnapshotFactory;

@Service
public class BlocService {

    private final BlocRepository blocRepository;
    private final RestClient chambreClient;
    private final org.springframework.cloud.client.circuitbreaker.CircuitBreaker
        chambreCircuitBreaker;
    private static final Logger log = LoggerFactory.getLogger(BlocService.class);

    private final Retry chambreRetry;
    private final RateLimiter affectationRateLimiter;    

    public BlocService(BlocRepository blocRepository,
                    @LoadBalanced RestClient.Builder chambreRestClientBuilder,
                    CircuitBreakerFactory<?, ?> circuitBreakerFactory,
                    RetryRegistry retryRegistry,
                    RateLimiterRegistry rateLimiterRegistry) {
        this.blocRepository = blocRepository;
        this.chambreClient = chambreRestClientBuilder
                .baseUrl("http://chambre-service")
                .build();
        this.chambreCircuitBreaker = circuitBreakerFactory.create("chambreClient");
        this.chambreRetry = retryRegistry.retry("chambreClient");
        this.affectationRateLimiter = rateLimiterRegistry.rateLimiter("affectationChambres");

        this.chambreRetry.getEventPublisher().onRetry(event ->
                log.warn("Appel Chambre : tentative échouée n°{}, nouvel essai dans 500 ms",
                        event.getNumberOfRetryAttempts()));
    }

    public Bloc addBloc(String nomBloc, long capaciteBloc) {
        return blocRepository.save(new Bloc(nomBloc.trim(), capaciteBloc));
    }

    public Optional<Bloc> getBlocById(long idBloc) {
        return blocRepository.findById(idBloc);
    }
    public void affecterChambresABloc(long idBloc, List<Long> idsChambres) {
        getBlocById(idBloc).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Bloc introuvable"));
        var contexteTrace = ContextSnapshotFactory.builder().build().captureAll();        
        try {
            affectationRateLimiter.executeSupplier(() ->
                    chambreCircuitBreaker.run(
                            () -> {
                                try (var scope = contexteTrace.setThreadLocals()) {
                                    return chambreRetry.executeSupplier(() -> chambreClient.put()
                                            .uri("/api/chambres/affecter-bloc?blocId={blocId}", idBloc)
                                            .contentType(MediaType.APPLICATION_JSON)
                                            .body(idsChambres)
                                            .retrieve()
                                            .toBodilessEntity());
                                }
                            },
                            erreur -> {
                                if (erreur instanceof HttpClientErrorException erreurClient) {
                                    throw erreurClient;
                                }
                                throw new ResponseStatusException(
                                        HttpStatus.SERVICE_UNAVAILABLE,
                                        "Le service Chambre est temporairement indisponible.",
                                        erreur);
                            }));
        } catch (RequestNotPermitted exception) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,"Trop de demandes d'affectation. Réessaie dans un instant.", exception);
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Au moins une chambre est introuvable.", exception);
        } catch (HttpClientErrorException.BadRequest exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La liste des chambres est invalide.", exception);
        }
    }
}