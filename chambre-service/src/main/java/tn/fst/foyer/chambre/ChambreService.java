package tn.fst.foyer.chambre;

import java.util.Optional;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ChambreService {

    private final ChambreRepository chambreRepository;

    public ChambreService(ChambreRepository chambreRepository) {
        this.chambreRepository = chambreRepository;
    }

    public Chambre addChambre(long numeroChambre, TypeChambre typeChambre) {
        return chambreRepository.save(new Chambre(numeroChambre, typeChambre));
    }

    public Optional<Chambre> getChambreById(long idChambre) {
        return chambreRepository.findById(idChambre);
    }

    @Transactional
    public void affecterChambres(long blocId, List<Long> idsChambres) {
        if (blocId <= 0 || idsChambres == null || idsChambres.isEmpty()
                || idsChambres.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Il faut un identifiant de bloc et des identifiants de chambres valides.");
        }

        var idsUniques = new LinkedHashSet<>(idsChambres);
        var chambres = new ArrayList<Chambre>();
        chambreRepository.findAllById(idsUniques).forEach(chambres::add);

        if (chambres.size() != idsUniques.size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Au moins une chambre est introuvable.");
        }

        for (Chambre chambre : chambres) {
            chambre.affecterAuBloc(blocId);
        }
        chambreRepository.saveAll(chambres);
    }
}