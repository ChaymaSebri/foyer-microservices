package tn.fst.foyer.bloc_service;

import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class BlocService {

    private final BlocRepository blocRepository;

    public BlocService(BlocRepository blocRepository) {
        this.blocRepository = blocRepository;
    }

    public Bloc addBloc(String nomBloc, long capaciteBloc) {
        return blocRepository.save(new Bloc(nomBloc.trim(), capaciteBloc));
    }

    public Optional<Bloc> getBlocById(long idBloc) {
        return blocRepository.findById(idBloc);
    }
}