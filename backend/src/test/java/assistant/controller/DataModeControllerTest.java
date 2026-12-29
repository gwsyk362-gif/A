package assistant.controller;

import assistant.dto.DataModeResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataModeControllerTest {

    private final DataModeController controller = new DataModeController();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(controller, "configuredMode", "unknown");
        ReflectionTestUtils.setField(controller, "mockWritesEnabled", false);
    }

    @Test
    void describesDemoModeAndMockWritesFlag() {
        ReflectionTestUtils.setField(controller, "configuredMode", " DEMO ");
        ReflectionTestUtils.setField(controller, "mockWritesEnabled", true);

        DataModeResponse response = controller.getDataMode();

        assertEquals("demo", response.getMode());
        assertEquals("演示库 · 含模拟数据", response.getLabel());
        assertTrue(response.isMockWritesEnabled());
        assertTrue(response.getDescription().contains("不能据此声称真实学习效果"));
    }

    @Test
    void describesTrialMode() {
        ReflectionTestUtils.setField(controller, "configuredMode", "trial");

        DataModeResponse response = controller.getDataMode();

        assertEquals("trial", response.getMode());
        assertEquals("个人试用库 · 单用户", response.getLabel());
        assertFalse(response.isMockWritesEnabled());
        assertTrue(response.getDescription().contains("单用户样本不足以支撑普遍效果结论"));
    }

    @Test
    void neverGuessesModeWhenConfigurationIsMissing() {
        DataModeResponse response = controller.getDataMode();

        assertEquals("unknown", response.getMode());
        assertEquals("数据模式未标注", response.getLabel());
    }
}
