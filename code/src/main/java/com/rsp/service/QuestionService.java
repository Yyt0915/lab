package com.rsp.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rsp.common.*;
import com.rsp.entity.*;
import com.rsp.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class QuestionService {

    private final QuestionMapper questionMapper;
    private final QuestionVersionMapper versionMapper;
    private final QuestionOptionMapper optionMapper;
    private final QuestionKnowledgeMapper qkMapper;
    private final QuestionSourceMapper qsMapper;
    private final LevelQuestionMapper lqMapper;
    private final AuditService audit;
    private final ObjectMapper json = new ObjectMapper();

    public QuestionService(QuestionMapper q, QuestionVersionMapper v, QuestionOptionMapper o,
                           QuestionKnowledgeMapper qk, QuestionSourceMapper qs,
                           LevelQuestionMapper lq, AuditService a) {
        this.questionMapper = q; this.versionMapper = v; this.optionMapper = o;
        this.qkMapper = qk; this.qsMapper = qs; this.lqMapper = lq; this.audit = a;
    }

    public PageResult<Map<String, Object>> page(long page, long size, Integer type, Integer difficulty, String keyword) {
        Page<Question> p = questionMapper.selectPage(new Page<>(page, size),
                Wrappers.<Question>lambdaQuery()
                        .eq(type != null, Question::getQuestionType, type)
                        .eq(difficulty != null, Question::getDifficulty, difficulty)
                        .like(keyword != null && !keyword.isBlank(), Question::getStem, keyword)
                        .orderByDesc(Question::getQuestionId));
        List<Map<String, Object>> rows = p.getRecords().stream().map(q -> R.m(
                "questionId", q.getQuestionId(), "questionType", q.getQuestionType(),
                "stem", q.getStem(), "difficulty", q.getDifficulty(), "status", q.getStatus(),
                "version", q.getVersion(), "createdBy", q.getCreatedBy(), "updatedAt", q.getUpdatedAt()
        )).collect(Collectors.toList());
        return new PageResult<>(rows, p.getTotal(), page, size);
    }

    public Object detail(Long id) {
        Question q = questionMapper.selectById(id);
        if (q == null) throw new ApiException(Err.NOTFOUND, "题目不存在");
        List<QuestionOption> opts = optionMapper.selectList(Wrappers.<QuestionOption>lambdaQuery()
                .eq(QuestionOption::getQuestionId, id).orderByAsc(QuestionOption::getSortNo));
        List<QuestionKnowledge> qks = qkMapper.selectList(Wrappers.<QuestionKnowledge>lambdaQuery()
                .eq(QuestionKnowledge::getQuestionId, id));
        List<QuestionSource> qss = qsMapper.selectList(Wrappers.<QuestionSource>lambdaQuery()
                .eq(QuestionSource::getQuestionId, id));
        return R.m("questionId", q.getQuestionId(), "questionType", q.getQuestionType(), "stem", q.getStem(),
                "stemUrl", null, "difficulty", q.getDifficulty(), "analysis", q.getAnalysis(),
                "status", q.getStatus(), "version", q.getVersion(), "currentVersion", q.getCurrentVersion(),
                "options", opts.stream().map(o -> R.m("optionKey", o.getOptionKey(), "content", o.getContent(),
                        "isCorrect", o.getIsCorrect(), "sortNo", o.getSortNo())).collect(Collectors.toList()),
                "knowledgeIds", qks.stream().map(QuestionKnowledge::getKnowledgeId).collect(Collectors.toList()),
                "sources", qss.stream().map(s -> R.m("sourceId", s.getSourceId(), "quote", s.getQuote()))
                        .collect(Collectors.toList()));
    }

    @Transactional
    public Long create(Question q, List<QuestionOption> options, List<Long> knowledgeIds, List<Long> sourceIds) {
        check(q, options, knowledgeIds, sourceIds);
        q.setQuestionId(null); q.setStatus(0); q.setCurrentVersion(1);
        q.setIsDeleted(0); q.setCreatedBy(UserCtx.id());
        questionMapper.insert(q);
        saveOptions(q.getQuestionId(), options);
        saveKnowledge(q.getQuestionId(), knowledgeIds);
        saveSources(q.getQuestionId(), sourceIds);
        saveVersion(q, options, 1);
        audit.log("QUESTION_CREATE", "question", q.getQuestionId(), null, q.getStem());
        return q.getQuestionId();
    }

    @Transactional
    public void update(Question q, List<QuestionOption> options, List<Long> knowledgeIds, List<Long> sourceIds) {
        Question old = questionMapper.selectById(q.getQuestionId());
        if (old == null) throw new ApiException(Err.NOTFOUND, "题目不存在");
        check(q, options, knowledgeIds, sourceIds);
        if (q.getVersion() == null) throw new ApiException(Err.PARAM, "缺少 version");
        int reqVersion = q.getVersion();
        q.setVersion(reqVersion + 1);
        int rows = questionMapper.update(q, Wrappers.<Question>lambdaUpdate()
                .eq(Question::getQuestionId, q.getQuestionId()).eq(Question::getVersion, reqVersion));
        if (rows == 0) throw new ApiException(Err.CONFLICT);

        int next = old.getCurrentVersion() + 1;
        optionMapper.deleteByQuestion(q.getQuestionId());
        qkMapper.deleteByQuestion(q.getQuestionId());
        qsMapper.deleteByQuestion(q.getQuestionId());
        saveOptions(q.getQuestionId(), options);
        saveKnowledge(q.getQuestionId(), knowledgeIds);
        saveSources(q.getQuestionId(), sourceIds);
        saveVersion(q, options, next);

        Question up = new Question();
        up.setQuestionId(q.getQuestionId()); up.setCurrentVersion(next);
        questionMapper.updateById(up);
        lqMapper.syncVersion(q.getQuestionId(), next);
        audit.log("QUESTION_UPDATE", "question", q.getQuestionId(),
                String.valueOf(old.getCurrentVersion()), String.valueOf(next));
    }

    private void check(Question q, List<QuestionOption> opts, List<Long> kps, List<Long> srcs) {
        if (q.getStem() == null || q.getStem().isBlank() || q.getStem().length() > 2000)
            throw new ApiException(Err.PARAM, "题干 1—2000 字");
        if (q.getQuestionType() == null || q.getQuestionType() < 1 || q.getQuestionType() > 3)
            throw new ApiException(Err.PARAM, "题型非法");
        if (opts == null || opts.size() < 2 || opts.size() > 6)
            throw new ApiException(Err.PARAM, "选项 2—6 个");
        long right = opts.stream().filter(o -> o.getIsCorrect() != null && o.getIsCorrect() == 1).count();
        if (q.getQuestionType() == 2 && right < 2) throw new ApiException(Err.PARAM, "多选正确答案不少于 2 个");
        if (q.getQuestionType() != 2 && right != 1) throw new ApiException(Err.PARAM, "单选/判断恰 1 个正确答案");
        if (kps == null || kps.isEmpty()) throw new ApiException(Err.PARAM, "至少 1 个知识点");
        if (srcs == null || srcs.isEmpty()) throw new ApiException(Err.PARAM, "至少 1 条史料");
    }

    private void saveOptions(Long qid, List<QuestionOption> opts) {
        int i = 1;
        for (QuestionOption o : opts) {
            o.setOptionId(null); o.setQuestionId(qid);
            if (o.getSortNo() == null) o.setSortNo(i++);
            optionMapper.insert(o);
        }
    }

    private void saveKnowledge(Long qid, List<Long> ids) {
        for (Long kid : ids) {
            QuestionKnowledge k = new QuestionKnowledge();
            k.setQuestionId(qid); k.setKnowledgeId(kid);
            k.setWeight(new java.math.BigDecimal("1.00")); k.setIsPrimary(0);
            qkMapper.insert(k);
        }
    }

    private void saveSources(Long qid, List<Long> ids) {
        for (Long sid : ids) {
            QuestionSource s = new QuestionSource();
            s.setQuestionId(qid); s.setSourceId(sid); s.setIsPrimary(0);
            qsMapper.insert(s);
        }
    }

    private void saveVersion(Question q, List<QuestionOption> opts, int version) {
        QuestionVersion v = new QuestionVersion();
        v.setQuestionId(q.getQuestionId()); v.setVersion(version); v.setStem(q.getStem());
        v.setOptionsJson(write(opts)); v.setAnswerJson(answers(opts));
        v.setAnalysis(q.getAnalysis()); v.setDifficulty(q.getDifficulty());
        v.setCreatedBy(UserCtx.id()); v.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
        versionMapper.insert(v);
    }

    private String write(List<QuestionOption> opts) {
        try {
            List<Map<String, Object>> l = new ArrayList<>();
            for (QuestionOption o : opts)
                l.add(R.m("key", o.getOptionKey(), "content", o.getContent(), "is_correct", o.getIsCorrect()));
            return json.writeValueAsString(l);
        } catch (Exception e) { throw new ApiException(Err.SERVER); }
    }

    private String answers(List<QuestionOption> opts) {
        try {
            List<String> l = new ArrayList<>();
            for (QuestionOption o : opts) if (o.getIsCorrect() == 1) l.add(o.getOptionKey());
            return json.writeValueAsString(l);
        } catch (Exception e) { throw new ApiException(Err.SERVER); }
    }
}