package assistant.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AiDiagnosisResponse {
    private boolean success;
    private boolean cached;
    private boolean fallback;
    private String model;
    private AiDiagnosisContent diagnosis;
    private String fallbackAnalysis;
    private String message;
}
