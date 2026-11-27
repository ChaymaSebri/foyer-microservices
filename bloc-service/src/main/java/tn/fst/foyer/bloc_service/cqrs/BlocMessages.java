package tn.fst.foyer.bloc_service.cqrs;

public final class BlocMessages {

    private BlocMessages() {
    }

    public record CreateBlocCommand(String idBloc, String nomBloc, long capaciteBloc) {}
    public record BlocCreatedEvent(String idBloc, String nomBloc, long capaciteBloc) {}
    public record GetBlocQuery(String idBloc) {}
    public record BlocView(String idBloc, String nomBloc, long capaciteBloc) {}
}