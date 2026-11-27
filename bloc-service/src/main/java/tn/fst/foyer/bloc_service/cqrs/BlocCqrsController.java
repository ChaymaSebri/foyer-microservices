package tn.fst.foyer.bloc_service.cqrs;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.fst.foyer.bloc_service.cqrs.BlocMessages.BlocView;
import tn.fst.foyer.bloc_service.cqrs.BlocMessages.CreateBlocCommand;
import tn.fst.foyer.bloc_service.cqrs.BlocMessages.GetBlocQuery;

@RestController
@RequestMapping("/api/blocs/cqrs")
public class BlocCqrsController {

    private final CommandGateway commands;
    private final QueryGateway queries;

    public BlocCqrsController(CommandGateway commands, QueryGateway queries) {
        this.commands = commands;
        this.queries = queries;
    }

    @PostMapping
    public CompletableFuture<ResponseEntity<Map<String, String>>> create(
            @RequestBody CreateBlocRequest request) {
        String nom = request.nomBloc();
        Long capacite = request.capaciteBloc();
        if (nom == null || nom.isBlank() || nom.strip().length() > 255
                || capacite == null || capacite <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Il faut un nom valide et une capacité positive.");
        }

        String id = UUID.randomUUID().toString();
        return commands.send(new CreateBlocCommand(id, nom, capacite))
                .thenApply(result -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(Map.of("idBloc", id)));
    }

    @GetMapping("/{id}")
    public CompletableFuture<ResponseEntity<BlocView>> get(@PathVariable("id") UUID id) {
        return queries.query(new GetBlocQuery(id.toString()),
                        ResponseTypes.optionalInstanceOf(BlocView.class))
                .thenApply(ResponseEntity::of);
    }

    public record CreateBlocRequest(String nomBloc, Long capaciteBloc) {}
}