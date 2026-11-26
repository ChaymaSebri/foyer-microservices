package tn.fst.foyer.chambre;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChambreStatusController {

    private final int port;

    public ChambreStatusController(@Value("${server.port}") int port) {
        this.port = port;
    }

    @GetMapping("/api/chambres/status")
    public Map<String, Object> status() {
        return Map.of(
                "service", "chambre-service",
                "status", "running",
                "port", port
        );
    }
}