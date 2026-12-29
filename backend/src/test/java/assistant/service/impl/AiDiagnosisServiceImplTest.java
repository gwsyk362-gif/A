package assistant.service.impl;

import assistant.dto.AiDiagnosisRequest;
import assistant.dto.AiDiagnosisResponse;
import assistant.entity.AiDiagnosisCache;
import assistant.entity.Question;
import assistant.entity.User;
import assistant.mapper.AiDiagnosisCacheMapper;
import assistant.mapper.QuestionMapper;
import assistant.mapper.SubjectMapper;
import assistant.mapper.UserMapper;
import assistant.mapper.UserMemoryStateMapper;
import assistant.mapper.UserSubjectScoreMapper;
import assistant.service.AiDiagnosisResponseParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiDiagnosisServiceImplTest {

    @Mock
    private AiDiagnosisCacheMapper aiDiagnosisCacheMapper;
    @Mock
    private QuestionMapper questionMapper;
    @Mock
    private SubjectMapper subjectMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private UserSubjectScoreMapper userSubjectScoreMapper;
    @Mock
    private UserMemoryStateMapper userMemoryStateMapper;
    @Mock
    private RestClient aiRestClient;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private AiDiagnosisServiceImpl service;

    @BeforeEach
    void setUp() {
        AiDiagnosisResponseParser parser = new AiDiagnosisResponseParser(objectMapper);
        service = new AiDiagnosisServiceImpl(
                aiDiagnosisCacheMapper,
                questionMapper,
                subjectMapper,
                userMapper,
                userSubjectScoreMapper,
                userMemoryStateMapper,
                aiRestClient,
                objectMapper,
                parser
        );
        ReflectionTestUtils.setField(service, "aiEnabled", false);
        ReflectionTestUtils.setField(service, "apiUrl", "");
        ReflectionTestUtils.setField(service, "apiKey", "");
        ReflectionTestUtils.setField(service, "model", "test-model");
        ReflectionTestUtils.setField(service, "promptVersion", "test-version");
    }

    @Test
    void fallsBackToOriginalAnalysisWhenAiIsNotConfigured() {
        when(userMapper.selectById(1)).thenReturn(user());
        when(questionMapper.selectById(3)).thenReturn(question());
        when(aiDiagnosisCacheMapper.selectOne(any())).thenReturn(null);

        AiDiagnosisResponse response = service.diagnose(request(3, "A"));

        assertTrue(response.isFallback());
        assertFalse(response.isSuccess());
        assertEquals("函数是程序的基本单位。", response.getFallbackAnalysis());
        verifyNoInteractions(aiRestClient, subjectMapper, userSubjectScoreMapper, userMemoryStateMapper);
    }

    @Test
    void rejectsCorrectAnswerWithoutCallingModel() {
        when(userMapper.selectById(1)).thenReturn(user());
        when(questionMapper.selectById(3)).thenReturn(question());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.diagnose(request(3, "D")));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(aiRestClient, aiDiagnosisCacheMapper);
    }

    @Test
    void rejectsInvalidAnswerLetter() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.diagnose(request(3, "not-an-option")));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(aiRestClient, userMapper, questionMapper);
    }

    @Test
    void returnsCachedDiagnosisWhenQuestionHashMatches() {
        Question question = question();
        when(userMapper.selectById(1)).thenReturn(user());
        when(questionMapper.selectById(3)).thenReturn(question);

        AiDiagnosisCache cached = new AiDiagnosisCache();
        cached.setCacheId(9L);
        cached.setUserId(1);
        cached.setQuesId(3);
        cached.setUserAnswer("A");
        cached.setModel("test-model");
        cached.setPromptVersion("test-version");
        cached.setQuestionHash(ReflectionTestUtils.invokeMethod(service, "questionHash", question));
        cached.setErrorReason("缓存错因");
        cached.setCorrectApproach("缓存思路");
        cached.setKeyKnowledge("缓存知识点");
        cached.setMemoryTip("缓存提示");
        when(aiDiagnosisCacheMapper.selectOne(any())).thenReturn(cached);

        AiDiagnosisResponse response = service.diagnose(request(3, "A"));

        assertTrue(response.isSuccess());
        assertTrue(response.isCached());
        assertFalse(response.isFallback());
        assertEquals("缓存错因", response.getDiagnosis().getErrorReason());
        verifyNoInteractions(aiRestClient);
    }

    private User user() {
        User user = new User();
        user.setUserId(1);
        user.setRole("user");
        return user;
    }

    private Question question() {
        Question question = new Question();
        question.setQuesId(3);
        question.setQuesSubId(1);
        question.setQuesContent("C++程序的基本单位是（ ）");
        question.setQuesOptions("A. 字符 B. 程序行 C. 语句 D. 函数");
        question.setQuesAnswer("D");
        question.setQuesAnalysis("函数是程序的基本单位。");
        question.setQuesKp("基础语法与数据类型");
        question.setQuesScore(1500);
        return question;
    }

    private AiDiagnosisRequest request(int quesId, String answer) {
        AiDiagnosisRequest request = new AiDiagnosisRequest();
        request.setUserId(1);
        request.setQuesId(quesId);
        request.setUserAnswer(answer);
        return request;
    }
}
