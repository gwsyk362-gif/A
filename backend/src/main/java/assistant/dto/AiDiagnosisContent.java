package assistant.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiDiagnosisContent {
    private String errorReason;
    private String correctApproach;
    private String keyKnowledge;
    private String memoryTip;
}
