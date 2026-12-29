package assistant.service;

import assistant.entity.*; // 假设你新增了 UserMemoryState 实体
import assistant.mapper.*;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class UserBasedRecommendService {

    @Autowired
    private PracticeRecordMapper practiceRecordMapper;

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private UserSubjectScoreMapper userSubjectScoreMapper;

    @Autowired
    private UserMemoryStateMapper userMemoryStateMapper;

    public List<Question> recommendQuestions(Integer targetUserId, int recommendCount, Integer subjectId, String kp, String keyword) {

        // 根据科目和知识点查询候选题目
        QueryWrapper<Question> qw = new QueryWrapper<>();
        qw.eq("ques_sub_id", subjectId);
        if (kp != null && !kp.trim().isEmpty()) {
            qw.eq("ques_kp", kp);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            qw.like("ques_content", keyword);
        }
        List<Question> candidateQuestions = questionMapper.selectList(qw);

        if (candidateQuestions.isEmpty()) {
            return new ArrayList<>();
        }

        //用户数据与 Elo 能力分
        UserSubjectScore uss = userSubjectScoreMapper.selectOne(
                new QueryWrapper<UserSubjectScore>().eq("user_id", targetUserId).eq("sub_id", subjectId)
        );
        double targetUserScore = (uss != null && uss.getEloScore() != null) ? uss.getEloScore() : 1500.0;

        // 获取全局答题记录
        List<PracticeRecord> allRecords = practiceRecordMapper.selectList(null);

        List<UserMemoryState> memoryStates = userMemoryStateMapper.selectList(
                new QueryWrapper<UserMemoryState>().eq("user_id", targetUserId)
        );
        Map<Integer, UserMemoryState> sm2StateMap = memoryStates.stream()
                .collect(Collectors.toMap(UserMemoryState::getQuesId, state -> state));

        // 整理目标用户历史记录
        Map<Integer, PracticeRecord> targetUserHistory = new HashMap<>();
        for (PracticeRecord rec : allRecords) {
            if (rec.getRecUserId().equals(targetUserId)) {
                if (!targetUserHistory.containsKey(rec.getRecQuesId()) ||
                        rec.getRecTime().isAfter(targetUserHistory.get(rec.getRecQuesId()).getRecTime())) {
                    targetUserHistory.put(rec.getRecQuesId(), rec);
                }
            }
        }

        // ZPD 期望胜率计算
        double targetExpectedWinRate;
        if (targetUserHistory.isEmpty()) {
            targetExpectedWinRate = 0.65;
        } else {
            List<PracticeRecord> sortedRecords = targetUserHistory.values().stream()
                    .sorted((r1, r2) -> r2.getRecTime().compareTo(r1.getRecTime()))
                    .collect(Collectors.toList());
            int limit = Math.min(20, sortedRecords.size());
            long correctCount = sortedRecords.stream().limit(limit).filter(r -> r.getRecIsCorrect() == 1).count();
            double recentAccuracy = (double) correctCount / limit;
            targetExpectedWinRate = 0.75 - (recentAccuracy * 0.5);
            targetExpectedWinRate = Math.max(0.25, Math.min(0.80, targetExpectedWinRate));
        }

        // 皮尔逊CF数据
        Map<Integer, Double> userSimilarities = calculateAllUserSimilarities(targetUserId, allRecords);
        Map<Integer, List<PracticeRecord>> recsByQues = allRecords.stream()
                .collect(Collectors.groupingBy(PracticeRecord::getRecQuesId));
        Set<Integer> similarUsers = userSimilarities.entrySet().stream()
                .filter(e -> e.getValue() > 0).map(Map.Entry::getKey).collect(Collectors.toSet());

        // 多路加权
        List<QuestionScoreVO> scoredQuestions = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (Question q : candidateQuestions) {
            double finalScore = 0.0;
            int quesId = q.getQuesId();
            double quesScore = q.getQuesScore();

            // 自适应 ZPD 难度匹配
            double expectedWinRate = 1.0 / (1.0 + Math.pow(10, (quesScore - targetUserScore) / 400.0));
            double zpdScore = 1.0 - Math.abs(expectedWinRate - targetExpectedWinRate);
            if (zpdScore < 0) zpdScore = 0;
            finalScore += 0.40 * zpdScore + Math.random() * 0.05;

            //基于用户的协同过滤 CF
            double cfScore = 0.0;
            double simSum = 0.0;
            List<PracticeRecord> quesRecords = recsByQues.getOrDefault(quesId, Collections.emptyList());

            for (PracticeRecord rec : quesRecords) {
                Integer recUserId = rec.getRecUserId();
                if (!recUserId.equals(targetUserId) && similarUsers.contains(recUserId)) {
                    Double sim = userSimilarities.get(recUserId);
                    double rating = rec.getRecIsCorrect() == 1 ? 1.0 : 0.0;
                    cfScore += sim * rating;
                    simSum += sim;
                }
            }
            if (simSum > 0) cfScore = cfScore / simSum;
            finalScore += 0.30 * cfScore;

            //  SM-2 间隔重复机制
            double memoryScore = 0.0;
            UserMemoryState sm2State = sm2StateMap.get(quesId);

            if (sm2State != null) {
                // 已有复习状态的题目
                long hoursUntilReview = ChronoUnit.HOURS.between(now, sm2State.getNextReviewTime());

                if (hoursUntilReview <= 0) {
                    double overdueHours = Math.abs((double) hoursUntilReview);
                    memoryScore = 0.5 + (0.5 * (overdueHours / (overdueHours + 24.0)));
                } else {
                    memoryScore = 0.1 * Math.exp(-0.01 * hoursUntilReview);
                }
            } else if (targetUserHistory.containsKey(quesId)) {
                memoryScore = 0.4;
            } else {
                memoryScore = 0.0;
            }
            finalScore += 0.30 * memoryScore;

            // 微小扰动项
            finalScore += (quesId % 100) * 0.0001;
            scoredQuestions.add(new QuestionScoreVO(q.getQuesId(), finalScore));
        }

        //  倒序排列并返回指定的推荐数量
        List<Integer> topIds = scoredQuestions.stream()
                .sorted(Comparator.comparingDouble(QuestionScoreVO::getFinalScore).reversed())
                .limit(recommendCount)
                .map(QuestionScoreVO::getQuesId)
                .collect(Collectors.toList());

        if (topIds.isEmpty()) return new ArrayList<>();

        List<Question> resultQuestions = questionMapper.selectBatchIds(topIds);
        resultQuestions.sort(Comparator.comparingInt(q -> topIds.indexOf(q.getQuesId())));
        return resultQuestions;
    }

    // 遍历计算皮尔逊相似度
    private Map<Integer, Double> calculateAllUserSimilarities(Integer targetUserId, List<PracticeRecord> allRecords) {
        Map<Integer, Map<Integer, Double>> userScores = new HashMap<>();
        for (PracticeRecord rec : allRecords) {
            userScores.computeIfAbsent(rec.getRecUserId(), k -> new HashMap<>())
                    .put(rec.getRecQuesId(), rec.getRecIsCorrect() == 1 ? 5.0 : 1.0);
        }

        Map<Integer, Double> targetUserVector = userScores.getOrDefault(targetUserId, new HashMap<>());
        Map<Integer, Double> userSimilarities = new HashMap<>();

        for (Integer otherUserId : userScores.keySet()) {
            if (otherUserId.equals(targetUserId)) continue;
            double sim = calculatePearson(targetUserVector, userScores.get(otherUserId));
            userSimilarities.put(otherUserId, sim);
        }
        return userSimilarities;
    }

    // 皮尔逊相关系数算法实现
    private double calculatePearson(Map<Integer, Double> v1, Map<Integer, Double> v2) {
        Set<Integer> commonKeys = new HashSet<>(v1.keySet());
        commonKeys.retainAll(v2.keySet());
        if (commonKeys.size() < 5) return 0.0;

        double avg1 = 0.0, avg2 = 0.0;
        for (int key : commonKeys) {
            avg1 += v1.get(key);
            avg2 += v2.get(key);
        }
        avg1 /= commonKeys.size();
        avg2 /= commonKeys.size();
        ;
        double numerator = 0.0, sumSq1 = 0.0, sumSq2 = 0.0;
        for (int key : commonKeys) {
            double diff1 = v1.get(key) - avg1;
            double diff2 = v2.get(key) - avg2;
            numerator += diff1 * diff2;
            sumSq1 += diff1 * diff1;
            sumSq2 += diff2 * diff2;
        }
        if (sumSq1 == 0 || sumSq2 == 0) return 0.0;
        return numerator / (Math.sqrt(sumSq1) * Math.sqrt(sumSq2));
    }
}