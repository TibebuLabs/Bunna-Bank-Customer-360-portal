package et.bunnabank.customer360.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {

    @Value("${spring.application.name:bunna-customer-360-api}")
    private String applicationName;

    @Value("${app.demo.enabled:false}")
    private boolean demoEnabled;

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "OK");
        body.put("message", "Bunna Bank Customer 360 API is running");
        body.put("application", applicationName);
        body.put("demoEnabled", demoEnabled);
        body.put("timestamp", LocalDateTime.now());
        return body;
    }
}
