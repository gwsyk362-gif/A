package assistant.service;

import assistant.dto.AiDiagnosisContent;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

@Component
public class AiDiagnosisResponseParser {

    private static final int MAX_FIELD_LENGTH = 2000;
    private final ObjectMapper objectMapper;

    public AiDiagnosisResponseParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public AiDiagnosisContent parse(String rawResponse) {
        if (rawResponse == null || rawResponse.isBlank()) {
            throw new InvalidResponseException("空响应");
        }
        try {
            JsonNode response = objectMapper.readTree(rawResponse);
            JsonNode choices = response.path("choices");
            if (!choices.isArray() || choices.isEmpty()) {
                throw new InvalidResponseException("缺少 choices");
            }

            String content = choices.get(0).path("message").path("content").asText("");
            int start = content.indexOf('{');
            int end = content.lastIndexOf('}');
            if (start < 0 || end <= start) {
                throw new InvalidResponseException("缺少 JSON 对象");
            }

            JsonNode diagnosis = objectMapper.readTree(content.substring(start, end + 1));
            return AiDiagnosisContent.builder()
                    .errorReason(requireField(diagnosis, "errorReason"))
                    .correctApproach(requireField(diagnosis, "correctApproach"))
                    .keyKnowledge(requireField(diagnosis, "keyKnowledge"))
                    .memoryTip(requireField(diagnosis, "memoryTip"))
                    .build();
        } catch (InvalidResponseException e) {
            throw e;
        } catch (Exception e) {
            throw new InvalidResponseException("响应不是合法 JSON");
        }
    }

    private String requireField(JsonNode root, String fieldName) {
        JsonNode node = root.get(fieldName);
        if (node == null || !node.isTextual()) {
            throw new InvalidResponseException("缺少字符串字段 " + fieldName);
        }
        String value = node.asText().trim();
        if (value.isEmpty()) {
            throw new InvalidResponseException("字段 " + fieldName + " 为空");
        }
        if (value.length() > MAX_FIELD_LENGTH) {
            throw new InvalidResponseException("字段 " + fieldName + " 过长");
        }
        return value;
    }

    public static class InvalidResponseException extends RuntimeException {
        public InvalidResponseException(String message) {
            super(message);
        }
    }
}
