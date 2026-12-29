package assistant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ai_diagnosis_cache")
public class AiDiagnosisCache {
    @TableId(value = "cache_id", type = IdType.AUTO)
    private Long cacheId;

    private Integer userId;
    private Integer quesId;
    private String userAnswer;
    private String model;
    private String promptVersion;
    private String questionHash;

    private String errorReason;
    private String correctApproach;
    private String keyKnowledge;
    private String memoryTip;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
