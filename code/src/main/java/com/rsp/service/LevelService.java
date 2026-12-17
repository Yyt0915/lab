package com.rsp.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.rsp.common.*;
import com.rsp.entity.*;
import com.rsp.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class LevelService {

    private final LevelMapper levelMapper;
    private final LevelQuestionMapper lqMapper;
    private final QuestionMapper questionMapper;
    private final ChapterMapper chapterMapper;
    private final AuditService audit;

    public LevelService(LevelMapper l, LevelQuestionMapper lq, QuestionMapper q,
                        ChapterMapper c, AuditService a) {
        this.levelMapper = l; this.lqMapper = lq; this.questionMapper = q;
        this.chapterMapper = c; this.audit = a;
    }

    public List<java.util.Map<String, Object>> list(Long chapterId, Integer status) {
        List<Level> levels = levelMapper.selectList(Wrappers.<Level>lambdaQuery()
                .eq(chapterId != null, Level::getChapterId, chapterId)
                .eq(status != null, Level::getStatus, status)
                .eq(Level::getIsDeleted, 0)
                .orderByAsc(Level::getChapterId).orderByAsc(Level::getSortNo));
        java.util.List<java.util.Map<String, Object>> rows = new java.util.ArrayList<>();
        for (Level l : levels) {
            rows.add(R.m(
                    "levelId", l.getLevelId(),
                    "chapterId", l.getChapterId(),
                    "title", l.getTitle(),
                    "intro", l.getIntro(),
                    "coverAssetId", l.getCoverAssetId(),
                    "questionCount", l.getQuestionCount(),
                    "timeLimitSec", l.getTimeLimitSec(),
                    "passScore", l.getPassScore(),
                    "maxAttemptPerDay", l.getMaxAttemptPerDay(),
                    "starRule", parseJson(l.getStarRule()),
                    "randomQuestion", l.getRandomQuestion(),
                    "randomOption", l.getRandomOption(),
                    "sortNo", l.getSortNo(),
                    "status", l.getStatus(),
                    "version", l.getVersion()
            ));
        }
        return rows;
    }

    /** 后台详情：回显关卡配置与已挂题目，供编辑页使用 */
    public java.util.Map<String, Object> detail(Long id) {
        Level l = levelMapper.selectById(id);
        if (l == null || l.getIsDeleted() == 1) throw new ApiException(Err.NOTFOUND, "关卡不存在");
        return R.m(
                "levelId", l.getLevelId(), "chapterId", l.getChapterId(), "title", l.getTitle(),
                "intro", l.getIntro(), "coverAssetId", l.getCoverAssetId(),
                "questionCount", l.getQuestionCount(), "timeLimitSec", l.getTimeLimitSec(),
                "passScore", l.getPassScore(), "maxAttemptPerDay", l.getMaxAttemptPerDay(),
                "starRule", parseJson(l.getStarRule()), "randomQuestion", l.getRandomQuestion(),
                "randomOption", l.getRandomOption(), "sortNo", l.getSortNo(), "status", l.getStatus(),
                "version", l.getVersion(), "items", lqMapper.byLevel(id));
    }

    /** star_rule 在库里是 JSON 字符串，出参转成对象，前端不用二次解析 */
    private Object parseJson(String text) {
        if (text == null || text.isBlank()) return java.util.Map.of();
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().readTree(text);
        } catch (Exception e) {
            return java.util.Map.of();
        }
    }

    @Transactional
    public Long create(Level level, List<LevelQuestion> items) {
        if (chapterMapper.selectById(level.getChapterId()) == null) throw new ApiException(Err.PARAM, "章节不存在");
        level.setLevelId(null); level.setStatus(0); level.setIsDeleted(0);
        level.setQuestionCount(items == null ? 0 : items.size());
        if (level.getStarRule() == null) level.setStarRule("{\"1\":60,\"2\":80,\"3\":90}");
        levelMapper.insert(level);
        save(level.getLevelId(), items);
        audit.log("LEVEL_CREATE", "level", level.getLevelId(), null, level.getTitle());
        return level.getLevelId();
    }

    @Transactional
    public void update(Level level, List<LevelQuestion> items) {
        Level old = levelMapper.selectById(level.getLevelId());
        if (old == null) throw new ApiException(Err.NOTFOUND, "关卡不存在");
        if (level.getVersion() == null) throw new ApiException(Err.PARAM, "缺少 version");
        int reqVersion = level.getVersion();
        level.setVersion(reqVersion + 1);
        int rows = levelMapper.update(level, Wrappers.<Level>lambdaUpdate()
                .eq(Level::getLevelId, level.getLevelId()).eq(Level::getVersion, reqVersion));
        if (rows == 0) throw new ApiException(Err.CONFLICT);
        if (items != null && !items.isEmpty()) {
            lqMapper.deleteByLevel(level.getLevelId());
            save(level.getLevelId(), items);
            Level up = new Level();
            up.setLevelId(level.getLevelId()); up.setQuestionCount(items.size());
            levelMapper.updateById(up);
        }
        audit.log("LEVEL_UPDATE", "level", level.getLevelId(), String.valueOf(old.getStatus()),
                String.valueOf(level.getStatus()));
    }

    private void save(Long levelId, List<LevelQuestion> items) {
        if (items == null) return;
        for (LevelQuestion i : items) {
            Question q = questionMapper.selectById(i.getQuestionId());
            if (q == null) throw new ApiException(Err.PARAM, "题目不存在：" + i.getQuestionId());
            if (i.getSeq() == null || i.getSeq() < 1 || i.getSeq() > 10)
                throw new ApiException(Err.PARAM, "题序 1—10");
            i.setLevelId(levelId);
            i.setQuestionVersion(q.getCurrentVersion());
            if (i.getScore() == null) i.setScore(new BigDecimal("20.00"));
            lqMapper.insert(i);
        }
    }

    public List<LevelQuestion> items(Long levelId) {
        return lqMapper.byLevel(levelId);
    }
}