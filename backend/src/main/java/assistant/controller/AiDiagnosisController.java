package assistant.controller;

import assistant.dto.AiDiagnosisRequest;
import assistant.dto.AiDiagnosisResponse;
import assistant.service.AiDiagnosisService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AiDiagnosisController {

    private final AiDiagnosisService aiDiagnosisService;

    public AiDiagnosisController(AiDiagnosisService aiDiagnosisService) {
        this.aiDiagnosisService = aiDiagnosisService;
    }

    @PostMapping("/wrong-question")
    public ResponseEntity<AiDiagnosisResponse> diagnose(@RequestBody AiDiagnosisRequest request) {
        return ResponseEntity.ok(aiDiagnosisService.diagnose(request));
    }
}
