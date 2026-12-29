package assistant.controller;

import assistant.dto.DataModeResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

@RestController
@RequestMapping("/api/meta")
public class DataModeController {

    @Value("${app.data-mode:unknown}")
    private String configuredMode;

    @Value("${app.mock.enabled:false}")
    private boolean mockWritesEnabled;

    @GetMapping("/data-mode")
    public DataModeResponse getDataMode() {
        String mode = configuredMode == null
                ? "unknown"
                : configuredMode.trim().toLowerCase(Locale.ROOT);

        if ("demo".equals(mode)) {
            return DataModeResponse.builder()
                    .mode("demo")
                    .label("演示库 · 含模拟数据")
                    .description("当前连接演示库，统计中可能包含 mock 答题和登录数据；不能据此声称真实学习效果。")
                    .mockWritesEnabled(mockWritesEnabled)
                    .build();
        }
        if ("trial".equals(mode)) {
            return DataModeResponse.builder()
                    .mode("trial")
                    .label("个人试用库 · 单用户")
                    .description("当前连接个人试用库，仅用于本人真实使用；单用户样本不足以支撑普遍效果结论。")
                    .mockWritesEnabled(mockWritesEnabled)
                    .build();
        }
        return DataModeResponse.builder()
                .mode("unknown")
                .label("数据模式未标注")
                .description("未设置 APP_DATA_MODE。请确认当前数据库是演示库还是个人试用库。")
                .mockWritesEnabled(mockWritesEnabled)
                .build();
    }
}
