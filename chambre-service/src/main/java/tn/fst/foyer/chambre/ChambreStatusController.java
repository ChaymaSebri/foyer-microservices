package tn.fst.foyer.chambre;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChambreStatusController {

    @GetMapping("/api/chambres/status")
    public Map<String, String> status() {
        return Map.of("service", "chambre-service", "status", "running");
    }
}