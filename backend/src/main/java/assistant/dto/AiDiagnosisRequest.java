package assistant.dto;

import lombok.Data;

@Data
public class AiDiagnosisRequest {
    private Integer userId;
    private Integer quesId;
    private String userAnswer;
}
