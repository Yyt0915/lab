package com.rsp.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.rsp.common.*;
import com.rsp.entity.*;
import com.rsp.mapper.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

@Service
public class PlayService {

    private static final ZoneId SH = ZoneId.of("Asia/Shanghai");

    private final AttemptMapper attemptMapper;
    private final AttemptQuestionMapper aqMapper;
    private final AnswerRecordMapper arMapper;
    private final LevelMapper levelMapper;
    private final ChapterMapper chapterMapper;
    private final LevelQuestionMapper lqMapper;
    private final QuestionVersionMapper versionMapper;
    private final LevelProgressMapper progressMapper;
    private final PointAccountMapper accountMapper;
    private final PointTransactionMapper txnMapper;
    private final SysConfigMapper configMapper;
    private final ObjectMapper om = new ObjectMapper();

    public PlayService(AttemptMapper attemptMapper, AttemptQuestionMapper aqMapper,
                       AnswerRecordMapper arMapper, LevelMapper levelMapper, ChapterMapper chapterMapper,
                       LevelQuestionMapper lqMapper, QuestionVersionMapper versionMapper,
                       LevelProgressMapper progressMapper, PointAccountMapper accountMapper,
                       PointTransactionMapper txnMapper, SysConfigMapper configMapper) {
        this.attemptMapper = attemptMapper; this.aqMapper = aqMapper; this.arMapper = arMapper;
        this.levelMapper = levelMapper; this.chapterMapper = chapterMapper; this.lqMapper = lqMapper;
        this.versionMapper = versionMapper; this.progressMapper = progressMapper;
        this.accountMapper = accountMapper; this.txnMapper = txnMapper; this.configMapper = configMapper;
    }

    // ---------- API-02 关卡地图 ----------
    public List<Map<String, Object>> levelMap(Long chapterId, Long userId) {
        List<Level> levels = levelMapper.selectList(Wrappers.<Level>lambdaQuery()
                .eq(chapterId != null, Level::getChapterId, chapterId)
                .eq(Level::getIsDeleted, 0)
                .orderByAsc(Level::getChapterId).orderByAsc(Level::getSortNo));
        List<LevelProgress> progresses = progressMapper.selectList(Wrappers.<LevelProgress>lambdaQuery()
                .eq(LevelProgress::getUserId, userId));
        Map<Long, LevelProgress> pm = new HashMap<>();
        for (LevelProgress p : progresses) pm.put(p.getLevelId(), p);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Level l : levels) {
            LevelProgress p = pm.get(l.getLevelId());
            int status = p == null ? 0 : p.getStatus();
            if (status == 4) status = 1; // 未通过对外映射为已解锁可重试
            boolean unlocked = isLevelUnlocked(userId, l);
            rows.add(R.m(
                    "levelId", l.getLevelId(),
                    "chapterId", l.getChapterId(),
                    "title", l.getTitle(),
                    "intro", l.getIntro(),
                    "questionCount", l.getQuestionCount(),
                    "timeLimitSec", l.getTimeLimitSec(),
                    "passScore", l.getPassScore(),
                    "status", status,
                    "unlocked", unlocked,
                    "bestScore", p == null || p.getBestScore() == null ? BigDecimal.ZERO : p.getBestScore(),
                    "bestStars", p == null || p.getBestStars() == null ? 0 : p.getBestStars()
            ));
        }
        return rows;
    }

    // ---------- API-03 开始答题 ----------
    @Transactional
    public Map<String, Object> start(Long userId, Long levelId, String idemKey) {
        Level level = levelMapper.selectById(levelId);
        if (level == null || level.getIsDeleted() == 1) throw new ApiException(Err.NOTFOUND, "关卡不存在");
        if (level.getStatus() != 1) throw new ApiException(Err.FORBID, "关卡未发布");
        assertUnlocked(userId, level);

        List<LevelQuestion> lqs = lqMapper.byLevel(levelId);
        if (lqs == null || lqs.isEmpty()) throw new ApiException(Err.PARAM, "关卡未配置题目");

        int maxPerDay = cfg("attempt.max_per_day_default", 3);
        LocalDate today = LocalDate.now(SH);
        int retryNo = attemptMapper.countToday(userId, levelId, today) + 1;
        if (retryNo > maxPerDay) throw new ApiException(Err.ATTEMPT_LIMIT);

        int attemptSeq = attemptMapper.maxSeq(userId, levelId) + 1;
        Attempt attempt = new Attempt();
        attempt.setUserId(userId); attempt.setLevelId(levelId);
        attempt.setAttemptSeq(attemptSeq); attempt.setAttemptDate(today); attempt.setRetryNo(retryNo);
        attempt.setStatus(0); attempt.setStartTime(LocalDateTime.now(SH));
        attempt.setTotalCount(lqs.size()); attempt.setSwitchCount(0); attempt.setAbnormalFlag(0);
        attempt.setIdempotencyKey(idemKey == null || idemKey.isBlank() ? UUID.randomUUID().toString() : idemKey);
        attemptMapper.insert(attempt);

        List<Map<String, Object>> questions = new ArrayList<>();
        for (LevelQuestion lq : lqs) {
            QuestionVersion qv = versionMapper.selectOne(Wrappers.<QuestionVersion>lambdaQuery()
                    .eq(QuestionVersion::getQuestionId, lq.getQuestionId())
                    .eq(QuestionVersion::getVersion, lq.getQuestionVersion()));
            if (qv == null) throw new ApiException(Err.SNAPSHOT_MISSING, "题目快照缺失：" + lq.getQuestionId());

            AttemptQuestion aq = new AttemptQuestion();
            aq.setAttemptId(attempt.getAttemptId()); aq.setQuestionId(lq.getQuestionId());
            aq.setQuestionVersion(lq.getQuestionVersion()); aq.setSeq(lq.getSeq());
            aq.setScore(lq.getScore()); aq.setStartedAt(LocalDateTime.now(SH));
            aqMapper.insert(aq);

            Map<String, Object> q = R.m(
                    "seq", lq.getSeq(),
                    "questionId", lq.getQuestionId(),
                    "questionVersion", lq.getQuestionVersion(),
                    "stem", qv.getStem(),
                    "options", parseOptions(qv.getOptionsJson())
            );
            questions.add(q);
        }

        return R.m(
                "attemptId", attempt.getAttemptId(),
                "levelId", levelId,
                "timeLimitSec", level.getTimeLimitSec(),
                "passScore", level.getPassScore(),
                "attemptNoToday", retryNo,
                "questions", questions
        );
    }

    // ---------- 保存作答草稿 ----------
    @Transactional
    public void saveAnswers(Long userId, Long attemptId, List<Map<String, Object>> answers) {
        Attempt attempt = ownedAttempt(userId, attemptId);
        if (attempt.getStatus() != 0) throw new ApiException(Err.ATTEMPT_CLOSED);

        List<AttemptQuestion> aqs = aqMapper.byAttempt(attemptId);
        Map<Long, AttemptQuestion> byQid = new HashMap<>();
        for (AttemptQuestion aq : aqs) byQid.put(aq.getQuestionId(), aq);

        for (Map<String, Object> ans : answers) {
            Long qid = Long.valueOf(String.valueOf(ans.get("questionId")));
            AttemptQuestion aq = byQid.get(qid);
            if (aq == null) throw new ApiException(Err.QUESTION_MISMATCH);

            List<String> selected = toStringList(ans.get("selected"));
            validateOptions(aq, selected);

            AnswerRecord ar = arMapper.selectOne(Wrappers.<AnswerRecord>lambdaQuery()
                    .eq(AnswerRecord::getAttemptQuestionId, aq.getAttemptQuestionId()));
            if (ar == null) {
                ar = new AnswerRecord();
                ar.setAttemptQuestionId(aq.getAttemptQuestionId()); ar.setQuestionId(qid);
                ar.setIsCorrect(0); ar.setScoreGot(BigDecimal.ZERO); ar.setChangedCount(1);
            } else {
                ar.setChangedCount((ar.getChangedCount() == null ? 0 : ar.getChangedCount()) + 1);
            }
            ar.setAnswerContent(String.join(",", selected));
            ar.setAnsweredAt(LocalDateTime.now(SH));
            if (ar.getAnswerId() == null) arMapper.insert(ar); else arMapper.updateById(ar);
        }
    }

    // ---------- API-04 提交判分 ----------
    @Transactional
    public Map<String, Object> submit(Long userId, Long attemptId) {
        Attempt attempt = ownedAttempt(userId, attemptId);
        if (attempt.getStatus() != 0) throw new ApiException(Err.ATTEMPT_CLOSED);

        Level level = levelMapper.selectById(attempt.getLevelId());
        List<AttemptQuestion> aqs = aqMapper.byAttempt(attemptId);

        int correctCount = 0;
        BigDecimal score = BigDecimal.ZERO;
        List<Map<String, Object>> detail = new ArrayList<>();

        for (AttemptQuestion aq : aqs) {
            QuestionVersion qv = versionMapper.selectOne(Wrappers.<QuestionVersion>lambdaQuery()
                    .eq(QuestionVersion::getQuestionId, aq.getQuestionId())
                    .eq(QuestionVersion::getVersion, aq.getQuestionVersion()));
            if (qv == null) throw new ApiException(Err.SNAPSHOT_MISSING, "题目快照缺失：" + aq.getQuestionId());

            Set<String> correct = parseAnswerSet(qv.getAnswerJson());
            AnswerRecord ar = arMapper.selectOne(Wrappers.<AnswerRecord>lambdaQuery()
                    .eq(AnswerRecord::getAttemptQuestionId, aq.getAttemptQuestionId()));
            String content = ar == null ? null : ar.getAnswerContent();
            List<String> selected = content == null ? Collections.emptyList() : Arrays.asList(content.split(","));
            Set<String> sel = new HashSet<>(selected);

            boolean match = correct.equals(sel);
            BigDecimal got = match ? aq.getScore() : BigDecimal.ZERO;
            if (match) correctCount++;
            score = score.add(got);

            if (ar == null) {
                ar = new AnswerRecord();
                ar.setAttemptQuestionId(aq.getAttemptQuestionId()); ar.setQuestionId(aq.getQuestionId());
                ar.setAnswerContent(String.join(",", sel)); ar.setChangedCount(0);
            }
            ar.setIsCorrect(match ? 1 : 0); ar.setScoreGot(got);
            ar.setAnsweredAt(LocalDateTime.now(SH));
            if (ar.getAnswerId() == null) arMapper.insert(ar); else arMapper.updateById(ar);

            detail.add(R.m("questionId", aq.getQuestionId(), "correct", match, "scoreGot", got));
        }

        int stars = calcStars(level.getStarRule(), score);
        boolean passed = level.getPassScore() != null && score.compareTo(level.getPassScore()) >= 0;
        LocalDateTime now = LocalDateTime.now(SH);
        long durationSec = Duration.between(attempt.getStartTime(), now).getSeconds();
        if (durationSec < 0) durationSec = 0;

        attempt.setSubmitTime(now); attempt.setDurationSec((int) durationSec);
        attempt.setScore(score); attempt.setStars(stars);
        attempt.setCorrectCount(correctCount); attempt.setTotalCount(aqs.size());
        attempt.setStatus(1);
        attemptMapper.updateById(attempt);

        PointResult pr = settleProgressAndPoints(userId, level, attempt, score, stars, passed, (int) durationSec);

        return R.m(
                "attemptId", attemptId,
                "score", score,
                "stars", stars,
                "passed", passed,
                "correctCount", correctCount,
                "totalCount", aqs.size(),
                "pointDelta", pr.earned,
                "balance", pr.balance,
                "newlyUnlocked", pr.newlyUnlocked,
                "detail", detail
        );
    }

    // ---------- 结果页 ----------
    public Map<String, Object> result(Long userId, Long attemptId) {
        Attempt attempt = ownedAttempt(userId, attemptId);
        List<AttemptQuestion> aqs = aqMapper.byAttempt(attemptId);
        List<Map<String, Object>> questions = new ArrayList<>();
        for (AttemptQuestion aq : aqs) {
            QuestionVersion qv = versionMapper.selectOne(Wrappers.<QuestionVersion>lambdaQuery()
                    .eq(QuestionVersion::getQuestionId, aq.getQuestionId())
                    .eq(QuestionVersion::getVersion, aq.getQuestionVersion()));
            AnswerRecord ar = arMapper.selectOne(Wrappers.<AnswerRecord>lambdaQuery()
                    .eq(AnswerRecord::getAttemptQuestionId, aq.getAttemptQuestionId()));
            Map<String, Object> q = R.m(
                    "seq", aq.getSeq(),
                    "questionId", aq.getQuestionId(),
                    "stem", qv == null ? "" : qv.getStem(),
                    "options", qv == null ? Collections.emptyList() : parseOptions(qv.getOptionsJson()),
                    "correctAnswer", qv == null ? Collections.emptyList() : parseAnswerSet(qv.getAnswerJson()),
                    "selected", ar == null ? Collections.emptyList()
                            : Arrays.asList(ar.getAnswerContent() == null ? new String[0] : ar.getAnswerContent().split(",")),
                    "isCorrect", ar == null ? 0 : ar.getIsCorrect(),
                    "scoreGot", ar == null ? BigDecimal.ZERO : ar.getScoreGot(),
                    "analysis", qv == null ? "" : qv.getAnalysis()
            );
            questions.add(q);
        }
        return R.m(
                "attemptId", attemptId,
                "levelId", attempt.getLevelId(),
                "score", attempt.getScore(),
                "stars", attempt.getStars(),
                "passed", attempt.getScore() != null && levelPassed(attempt),
                "correctCount", attempt.getCorrectCount(),
                "totalCount", attempt.getTotalCount(),
                "durationSec", attempt.getDurationSec(),
                "submitTime", attempt.getSubmitTime(),
                "questions", questions
        );
    }

    // ---------- API-05 闯关记录 ----------
    public List<Map<String, Object>> myAttempts(Long userId) {
        List<Attempt> list = attemptMapper.listByUser(userId);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Attempt a : list) {
            Level lv = levelMapper.selectById(a.getLevelId());
            rows.add(R.m(
                    "attemptId", a.getAttemptId(),
                    "levelId", a.getLevelId(),
                    "levelTitle", lv == null ? "" : lv.getTitle(),
                    "score", a.getScore(),
                    "stars", a.getStars(),
                    "durationSec", a.getDurationSec(),
                    "status", a.getStatus(),
                    "submitTime", a.getSubmitTime()
            ));
        }
        return rows;
    }

    // ---------- 内部：进度与积分入账 ----------
    private PointResult settleProgressAndPoints(Long userId, Level level, Attempt attempt,
                                                 BigDecimal score, int stars, boolean passed, int durationSec) {
        LevelProgress progress = progressMapper.selectOne(Wrappers.<LevelProgress>lambdaQuery()
                .eq(LevelProgress::getUserId, userId).eq(LevelProgress::getLevelId, level.getLevelId()));
        boolean firstPass = false;
        if (progress == null) {
            progress = new LevelProgress();
            progress.setUserId(userId); progress.setLevelId(level.getLevelId());
            progress.setStatus(1); progress.setBestScore(BigDecimal.ZERO); progress.setBestStars(0);
            progress.setPassCount(0); progress.setUnlockType(0); progress.setUnlockedAt(LocalDateTime.now(SH));
        }
        int oldBest = progress.getBestScore() == null ? 0 : progress.getBestScore().intValue();
        firstPass = passed && (progress.getPassCount() == 0);

        int perMin = cfg("point.time_bonus_per_min", 1);
        int maxBonus = cfg("point.time_bonus_max", 10);
        int remaining = Math.max(0, (level.getTimeLimitSec() == null ? 0 : level.getTimeLimitSec()) - durationSec);
        int timeBonus = passed ? Math.min(maxBonus, remaining / 60 * perMin) : 0;
        int firstBonus = firstPass ? cfg("point.first_pass_bonus", 20) : 0;
        int scoreDelta = Math.max(0, score.intValue() - oldBest);
        int earned = scoreDelta + timeBonus + firstBonus;

        PointAccount account = accountMapper.selectOne(Wrappers.<PointAccount>lambdaQuery()
                .eq(PointAccount::getUserId, userId));
        if (account == null) {
            account = new PointAccount();
            account.setUserId(userId); account.setBalance(0); account.setTotalEarned(0); account.setTotalSpent(0);
        }
        int newBalance = account.getBalance() + earned;

        LocalDate today = LocalDate.now(SH);
        int running = account.getBalance();
        if (scoreDelta > 0) running = writeTxn(userId, attempt.getAttemptId(), 1, scoreDelta, running, today, "得分增量");
        if (timeBonus > 0) running = writeTxn(userId, attempt.getAttemptId(), 3, timeBonus, running, today, "时间奖励");
        if (firstBonus > 0) running = writeTxn(userId, attempt.getAttemptId(), 2, firstBonus, running, today, "首通奖励");

        account.setBalance(newBalance);
        account.setTotalEarned((account.getTotalEarned() == null ? 0 : account.getTotalEarned()) + earned);
        accountMapper.updateById(account);

        progress.setBestScore(BigDecimal.valueOf(Math.max(oldBest, score.intValue())));
        progress.setBestStars(Math.max(progress.getBestStars() == null ? 0 : progress.getBestStars(), stars));
        progress.setPassCount(progress.getPassCount() + (passed ? 1 : 0));
        progress.setStatus(passed ? 3 : 4);
        progress.setLastAttemptId(attempt.getAttemptId());
        if (firstPass) progress.setFirstPassedAt(LocalDateTime.now(SH));
        if (progress.getProgressId() == null) progressMapper.insert(progress); else progressMapper.updateById(progress);

        List<Long> newlyUnlocked = nextUnlocked(userId, level);
        PointResult pr = new PointResult();
        pr.earned = earned; pr.balance = newBalance; pr.newlyUnlocked = newlyUnlocked;
        return pr;
    }

    private int writeTxn(Long userId, Long attemptId, int bizType, int points, int running, LocalDate date, String remark) {
        running += points;
        PointTransaction txn = new PointTransaction();
        txn.setTxnNo(attemptId + "-" + bizType);
        txn.setUserId(userId); txn.setAttemptId(attemptId); txn.setBizType(bizType);
        txn.setPoints(points); txn.setBalanceAfter(running); txn.setTxnDate(date); txn.setRemark(remark);
        txn.setCreatedAt(LocalDateTime.now(SH));
        txnMapper.insert(txn);
        return running;
    }

    private List<Long> nextUnlocked(Long userId, Level current) {
        List<Long> ids = new ArrayList<>();
        List<Level> same = levelMapper.selectList(Wrappers.<Level>lambdaQuery()
                .eq(Level::getChapterId, current.getChapterId()).eq(Level::getIsDeleted, 0)
                .gt(Level::getSortNo, current.getSortNo()).orderByAsc(Level::getSortNo));
        for (Level l : same) {
            LevelProgress p = progressMapper.selectOne(Wrappers.<LevelProgress>lambdaQuery()
                    .eq(LevelProgress::getUserId, userId).eq(LevelProgress::getLevelId, l.getLevelId()));
            if (p == null || p.getStatus() != 3) ids.add(l.getLevelId());
        }
        return ids;
    }

    // ---------- 解锁判断 ----------
    private boolean levelPassed(Long userId, Long levelId) {
        LevelProgress p = progressMapper.selectOne(Wrappers.<LevelProgress>lambdaQuery()
                .eq(LevelProgress::getUserId, userId).eq(LevelProgress::getLevelId, levelId));
        return p != null && p.getStatus() != null && p.getStatus() == 3;
    }

    private boolean chapterAllPassed(Long userId, Long chapterId) {
        List<Level> ls = levelMapper.selectList(Wrappers.<Level>lambdaQuery()
                .eq(Level::getChapterId, chapterId).eq(Level::getStatus, 1).eq(Level::getIsDeleted, 0));
        for (Level l : ls) if (!levelPassed(userId, l.getLevelId())) return false;
        return true;
    }

    private boolean isLevelUnlocked(Long userId, Level level) {
        Chapter chapter = chapterMapper.selectById(level.getChapterId());
        if (chapter == null) return false;
        List<Chapter> prevChapters = chapterMapper.selectList(Wrappers.<Chapter>lambdaQuery()
                .eq(Chapter::getStoryId, chapter.getStoryId())
                .lt(Chapter::getSortNo, chapter.getSortNo())
                .eq(Chapter::getStatus, 1).eq(Chapter::getIsDeleted, 0)
                .orderByAsc(Chapter::getSortNo));
        for (Chapter pc : prevChapters) if (!chapterAllPassed(userId, pc.getChapterId())) return false;
        List<Level> prevLevels = levelMapper.selectList(Wrappers.<Level>lambdaQuery()
                .eq(Level::getChapterId, level.getChapterId())
                .lt(Level::getSortNo, level.getSortNo())
                .eq(Level::getStatus, 1).eq(Level::getIsDeleted, 0)
                .orderByAsc(Level::getSortNo));
        for (Level pl : prevLevels) if (!levelPassed(userId, pl.getLevelId())) return false;
        return true;
    }

    private void assertUnlocked(Long userId, Level level) {
        Chapter chapter = chapterMapper.selectById(level.getChapterId());
        if (chapter == null) throw new ApiException(Err.NOTFOUND, "关卡所属章节不存在");
        List<Chapter> prevChapters = chapterMapper.selectList(Wrappers.<Chapter>lambdaQuery()
                .eq(Chapter::getStoryId, chapter.getStoryId())
                .lt(Chapter::getSortNo, chapter.getSortNo())
                .eq(Chapter::getStatus, 1).eq(Chapter::getIsDeleted, 0)
                .orderByAsc(Chapter::getSortNo));
        for (Chapter pc : prevChapters) {
            if (!chapterAllPassed(userId, pc.getChapterId())) {
                throw new ApiException(Err.FORBID, "章节未解锁，请先通过前面的章节");
            }
        }
        List<Level> prevLevels = levelMapper.selectList(Wrappers.<Level>lambdaQuery()
                .eq(Level::getChapterId, level.getChapterId())
                .lt(Level::getSortNo, level.getSortNo())
                .eq(Level::getStatus, 1).eq(Level::getIsDeleted, 0)
                .orderByAsc(Level::getSortNo));
        for (Level pl : prevLevels) {
            if (!levelPassed(userId, pl.getLevelId())) {
                throw new ApiException(Err.FORBID, "请先通过前面的关卡");
            }
        }
    }

    // ---------- 工具 ----------
    private Attempt ownedAttempt(Long userId, Long attemptId) {
        Attempt attempt = attemptMapper.selectById(attemptId);
        if (attempt == null) throw new ApiException(Err.NOTFOUND, "答题记录不存在");
        if (!attempt.getUserId().equals(userId)) throw new ApiException(Err.OTHER);
        return attempt;
    }

    private boolean levelPassed(Attempt a) {
        Level lv = levelMapper.selectById(a.getLevelId());
        return lv != null && a.getScore() != null && a.getScore().compareTo(lv.getPassScore()) >= 0;
    }

    private int calcStars(String starRule, BigDecimal score) {
        int s = score.intValue();
        int t1 = 60, t2 = 80, t3 = 90;
        if (starRule != null && !starRule.isBlank()) {
            try {
                JsonNode n = om.readTree(starRule);
                t1 = n.path("1").asInt(t1); t2 = n.path("2").asInt(t2); t3 = n.path("3").asInt(t3);
            } catch (Exception ignored) { }
        }
        if (s >= t3) return 3;
        if (s >= t2) return 2;
        if (s >= t1) return 1;
        return 0;
    }

    private List<Map<String, Object>> parseOptions(String optionsJson) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (optionsJson == null || optionsJson.isBlank()) return out;
        try {
            JsonNode arr = om.readTree(optionsJson);
            for (JsonNode n : arr) {
                out.add(R.m("optionKey", n.path("key").asText(), "content", n.path("content").asText()));
            }
        } catch (Exception ignored) { }
        return out;
    }

    private Set<String> parseAnswerSet(String answerJson) {
        Set<String> set = new HashSet<>();
        if (answerJson == null || answerJson.isBlank()) return set;
        try {
            JsonNode arr = om.readTree(answerJson);
            for (JsonNode n : arr) set.add(n.asText());
        } catch (Exception ignored) { }
        return set;
    }

    private void validateOptions(AttemptQuestion aq, List<String> selected) {
        QuestionVersion qv = versionMapper.selectOne(Wrappers.<QuestionVersion>lambdaQuery()
                .eq(QuestionVersion::getQuestionId, aq.getQuestionId())
                .eq(QuestionVersion::getVersion, aq.getQuestionVersion()));
        if (qv == null) throw new ApiException(Err.SNAPSHOT_MISSING);
        Set<String> keys = new HashSet<>();
        try {
            JsonNode arr = om.readTree(qv.getOptionsJson());
            for (JsonNode n : arr) keys.add(n.path("key").asText());
        } catch (Exception ignored) { }
        for (String k : selected) if (!keys.contains(k)) throw new ApiException(Err.OPTION_INVALID);
    }

    @SuppressWarnings("unchecked")
    private List<String> toStringList(Object o) {
        if (o == null) return Collections.emptyList();
        if (o instanceof List) return (List<String>) o;
        return Collections.singletonList(String.valueOf(o));
    }

    private int cfg(String key, int def) {
        SysConfig c = configMapper.selectById(key);
        if (c == null || c.getConfigValue() == null) return def;
        try { return Integer.parseInt(c.getConfigValue().trim()); } catch (Exception e) { return def; }
    }

    private static class PointResult {
        int earned; int balance; List<Long> newlyUnlocked;
    }
}
