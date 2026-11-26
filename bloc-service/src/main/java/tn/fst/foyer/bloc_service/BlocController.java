package tn.fst.foyer.bloc_service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import org.springframework.web.bind.annotation.PutMapping;

@RestController
@RequestMapping("/api/blocs")
public class BlocController {

    private final BlocService blocService;

    public BlocController(BlocService blocService) {
        this.blocService = blocService;
    }

    @PostMapping("/add")
    @ResponseStatus(HttpStatus.CREATED)
    public BlocDTO addBloc(@RequestBody CreateBlocRequest request) {
        if (request.nomBloc() == null || request.nomBloc().isBlank()
                || request.nomBloc().trim().length() > 255
                || request.capaciteBloc() == null || request.capaciteBloc() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Il faut un nom de 1 à 255 caractères et une capacité positive.");
        }

        Bloc bloc = blocService.addBloc(request.nomBloc(), request.capaciteBloc());
        return toDTO(bloc);
    }

    @GetMapping("/get")
    public BlocDTO getBloc(@RequestParam("idBloc") long idBloc) {
        Bloc bloc = blocService.getBlocById(idBloc)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Bloc introuvable"));
        return toDTO(bloc);
    }

    private BlocDTO toDTO(Bloc bloc) {
        return new BlocDTO(bloc.getIdBloc(), bloc.getNomBloc(), bloc.getCapaciteBloc());
    }

    public record CreateBlocRequest(String nomBloc, Long capaciteBloc) {}

    public record BlocDTO(Long idBloc, String nomBloc, long capaciteBloc) {}

    @PutMapping("/affecter-chambre-bloc")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void affecterChambresABloc(@RequestParam("idBloc") long idBloc,
                                    @RequestBody List<Long> idsChambres) {
        blocService.affecterChambresABloc(idBloc, idsChambres);
    }
}