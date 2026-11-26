package tn.fst.foyer.bloc_service;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BlocStatusController {

    @GetMapping("/api/blocs/status")
    public Map<String, String> status() {
        return Map.of("service", "bloc-service", "status", "running");
    }
}