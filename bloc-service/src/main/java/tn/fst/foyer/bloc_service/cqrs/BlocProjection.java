package tn.fst.foyer.bloc_service.cqrs;

import java.util.Optional;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tn.fst.foyer.bloc_service.cqrs.BlocMessages.BlocCreatedEvent;
import tn.fst.foyer.bloc_service.cqrs.BlocMessages.BlocView;
import tn.fst.foyer.bloc_service.cqrs.BlocMessages.GetBlocQuery;
@Component
@ProcessingGroup("bloc-projection")
public class BlocProjection {
    private final JdbcTemplate jdbc;

    public BlocProjection(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }
    @EventHandler
    public void on(BlocCreatedEvent event) {
        jdbc.update("""
                INSERT INTO bloc_projection (id_bloc, nom_bloc, capacite_bloc)
                VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE nom_bloc = ?, capacite_bloc = ?
                """,
                event.idBloc(), event.nomBloc(), event.capaciteBloc(),
                event.nomBloc(), event.capaciteBloc());
    }
    @QueryHandler
    public Optional<BlocView> handle(GetBlocQuery query) {
        return jdbc.query("""
                SELECT id_bloc, nom_bloc, capacite_bloc
                FROM bloc_projection WHERE id_bloc = ?
                """,
                (row, index) -> new BlocView(row.getString("id_bloc"),
                        row.getString("nom_bloc"), row.getLong("capacite_bloc")),
                query.idBloc()).stream().findFirst();
    }
}