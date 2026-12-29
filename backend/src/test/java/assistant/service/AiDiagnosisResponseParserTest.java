package assistant.service;

import assistant.dto.AiDiagnosisContent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiDiagnosisResponseParserTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final AiDiagnosisResponseParser parser = new AiDiagnosisResponseParser(objectMapper);

    @Test
    void parsesValidStructuredContent() throws Exception {
        String content = objectMapper.writeValueAsString(Map.of(
                "errorReason", "把函数与语句的层级混淆了。",
                "correctApproach", "先确认程序由函数组成，再看函数体内的语句。",
                "keyKnowledge", "函数是程序的基本单位。",
                "memoryTip", "程序基本单位先想函数。"
        ));

        AiDiagnosisContent diagnosis = parser.parse(wrap(content));

        assertEquals("把函数与语句的层级混淆了。", diagnosis.getErrorReason());
        assertEquals("先确认程序由函数组成，再看函数体内的语句。", diagnosis.getCorrectApproach());
        assertEquals("函数是程序的基本单位。", diagnosis.getKeyKnowledge());
        assertEquals("程序基本单位先想函数。", diagnosis.getMemoryTip());
    }

    @Test
    void extractsJsonEvenWhenModelWrapsItInCodeFence() throws Exception {
        String content = "```json\n" + objectMapper.writeValueAsString(Map.of(
                "errorReason", "错因",
                "correctApproach", "思路",
                "keyKnowledge", "知识点",
                "memoryTip", "提示"
        )) + "\n```";

        AiDiagnosisContent diagnosis = parser.parse(wrap(content));

        assertEquals("错因", diagnosis.getErrorReason());
        assertEquals("思路", diagnosis.getCorrectApproach());
    }

    @Test
    void rejectsBlankResponse() {
        assertThrows(AiDiagnosisResponseParser.InvalidResponseException.class, () -> parser.parse(" "));
    }

    @Test
    void rejectsMissingChoices() throws Exception {
        String raw = objectMapper.writeValueAsString(Map.of("id", "no-choices"));
        assertThrows(AiDiagnosisResponseParser.InvalidResponseException.class, () -> parser.parse(raw));
    }

    @Test
    void rejectsNonJsonContent() throws Exception {
        assertThrows(AiDiagnosisResponseParser.InvalidResponseException.class,
                () -> parser.parse(wrap("这不是 JSON")));
    }

    @Test
    void rejectsMissingField() throws Exception {
        String content = objectMapper.writeValueAsString(Map.of(
                "errorReason", "错因",
                "correctApproach", "思路",
                "keyKnowledge", "知识点"
        ));
        assertThrows(AiDiagnosisResponseParser.InvalidResponseException.class,
                () -> parser.parse(wrap(content)));
    }

    @Test
    void rejectsBlankField() throws Exception {
        String content = objectMapper.writeValueAsString(Map.of(
                "errorReason", " ",
                "correctApproach", "思路",
                "keyKnowledge", "知识点",
                "memoryTip", "提示"
        ));
        assertThrows(AiDiagnosisResponseParser.InvalidResponseException.class,
                () -> parser.parse(wrap(content)));
    }

    @Test
    void rejectsOverlongField() throws Exception {
        String content = objectMapper.writeValueAsString(Map.of(
                "errorReason", "长".repeat(2001),
                "correctApproach", "思路",
                "keyKnowledge", "知识点",
                "memoryTip", "提示"
        ));
        assertThrows(AiDiagnosisResponseParser.InvalidResponseException.class,
                () -> parser.parse(wrap(content)));
    }

    private String wrap(String content) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "choices", List.of(Map.of("message", Map.of("content", content)))
        ));
    }
}
