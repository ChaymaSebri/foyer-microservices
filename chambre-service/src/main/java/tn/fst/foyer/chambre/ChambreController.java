package tn.fst.foyer.chambre;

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
@RequestMapping("/api/chambres")
public class ChambreController {

    private final ChambreService chambreService;

    public ChambreController(ChambreService chambreService) {
        this.chambreService = chambreService;
    }

    @PostMapping("/add")
    @ResponseStatus(HttpStatus.CREATED)
    public ChambreDTO addChambre(@RequestBody CreateChambreRequest request) {
        if (request.numeroChambre() == null || request.numeroChambre() <= 0
                || request.typeChambre() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Il faut un numéro de chambre positif et un type de chambre.");
        }

        Chambre chambre = chambreService.addChambre(
                request.numeroChambre(), request.typeChambre());
        return toDTO(chambre);
    }

    @GetMapping("/get")
    public ChambreDTO getChambre(@RequestParam("idChambre") long idChambre) {
        Chambre chambre = chambreService.getChambreById(idChambre)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Chambre introuvable"));
        return toDTO(chambre);
    }

    private ChambreDTO toDTO(Chambre chambre) {
        return new ChambreDTO(chambre.getIdChambre(), chambre.getNumeroChambre(),
                chambre.getTypeChambre(), chambre.getBlocId());
    }

    public record CreateChambreRequest(Long numeroChambre, TypeChambre typeChambre) {}

    public record ChambreDTO(Long idChambre, long numeroChambre,
                             TypeChambre typeChambre, Long blocId) {}

    @PutMapping("/affecter-bloc")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void affecterBloc(@RequestParam("blocId") long blocId,
                            @RequestBody List<Long> idsChambres) {
        chambreService.affecterChambres(blocId, idsChambres);
    }                         
}