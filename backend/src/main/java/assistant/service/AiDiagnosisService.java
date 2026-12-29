package assistant.service;

import assistant.dto.AiDiagnosisRequest;
import assistant.dto.AiDiagnosisResponse;

public interface AiDiagnosisService {
    AiDiagnosisResponse diagnose(AiDiagnosisRequest request);
}
