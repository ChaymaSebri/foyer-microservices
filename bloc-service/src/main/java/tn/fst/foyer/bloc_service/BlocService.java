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

@Service
public class BlocService {

    private final BlocRepository blocRepository;
    private final RestClient chambreClient;

    public BlocService(BlocRepository blocRepository,
                    @LoadBalanced RestClient.Builder chambreRestClientBuilder) {
        this.blocRepository = blocRepository;
        this.chambreClient = chambreRestClientBuilder
                .baseUrl("http://chambre-service")
                .build();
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

        try {
            chambreClient.put()
                    .uri("/api/chambres/affecter-bloc?blocId={blocId}", idBloc)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(idsChambres)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Au moins une chambre est introuvable.", exception);
        } catch (HttpClientErrorException.BadRequest exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La liste des chambres est invalide.", exception);
        }
    }
}