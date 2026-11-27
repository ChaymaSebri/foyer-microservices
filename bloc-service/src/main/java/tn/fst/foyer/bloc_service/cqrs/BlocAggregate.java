package tn.fst.foyer.bloc_service.cqrs;

import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import tn.fst.foyer.bloc_service.cqrs.BlocMessages.BlocCreatedEvent;
import tn.fst.foyer.bloc_service.cqrs.BlocMessages.CreateBlocCommand;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class BlocAggregate {

    @AggregateIdentifier
    private String idBloc;

    protected BlocAggregate() {
    }

    @CommandHandler
    public BlocAggregate(CreateBlocCommand command) {
        String nom = command.nomBloc();
        if (nom == null || nom.isBlank() || nom.strip().length() > 255
                || command.capaciteBloc() <= 0) {
            throw new IllegalArgumentException("Le nom et la capacité du bloc sont invalides.");
        }

        apply(new BlocCreatedEvent(command.idBloc(), nom.strip(), command.capaciteBloc()));
    }

    @EventSourcingHandler
    public void on(BlocCreatedEvent event) {
        this.idBloc = event.idBloc();
    }
}