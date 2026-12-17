package com.rsp.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rsp.common.*;
import com.rsp.entity.Chapter;
import com.rsp.entity.KnowledgePoint;
import com.rsp.entity.QuestionKnowledge;
import com.rsp.mapper.ChapterMapper;
import com.rsp.mapper.KnowledgePointMapper;
import com.rsp.mapper.QuestionKnowledgeMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class KnowledgeService {

    private final KnowledgePointMapper mapper;
    private final ChapterMapper chapterMapper;
    private final QuestionKnowledgeMapper qkMapper;
    private final AuditService audit;

    public KnowledgeService(KnowledgePointMapper m, ChapterMapper c,
                             QuestionKnowledgeMapper qk, AuditService au) {
        this.mapper = m;
        this.chapterMapper = c;
        this.qkMapper = qk;
        this.audit = au;
    }

    public PageResult<KnowledgePoint> list(long page, long size, Long chapterId, String keyword) {
        Page<KnowledgePoint> p = mapper.selectPage(new Page<>(page, size),
                Wrappers.<KnowledgePoint>lambdaQuery()
                        .eq(chapterId != null, KnowledgePoint::getChapterId, chapterId)
                        .and(keyword != null && !keyword.isBlank(),
                                w -> w.like(KnowledgePoint::getKnowledgeName, keyword))
                        .orderByAsc(KnowledgePoint::getChapterId)
                        .orderByAsc(KnowledgePoint::getSortNo));
        return new PageResult<>(p.getRecords(), p.getTotal(), page, size);
    }

    public KnowledgePoint get(Long id) {
        KnowledgePoint k = mapper.selectById(id);
        if (k == null) throw new ApiException(Err.NOTFOUND, "知识点不存在");
        return k;
    }

    @Transactional
    public Long create(KnowledgePoint k) {
        if (k.getKnowledgeName() == null || k.getKnowledgeName().isBlank())
            throw new ApiException(Err.PARAM, "知识点名称不能为空");
        Chapter ch = chapterMapper.selectById(k.getChapterId());
        if (ch == null) throw new ApiException(Err.PARAM, "章节不存在");
        if (k.getSortNo() == null) k.setSortNo(0);
        k.setKnowledgeId(null);
        mapper.insert(k);
        audit.log("KNOWLEDGE_CREATE", "knowledge", k.getKnowledgeId(), null, k.getKnowledgeName());
        return k.getKnowledgeId();
    }

    public void update(KnowledgePoint k) {
        KnowledgePoint old = mapper.selectById(k.getKnowledgeId());
        if (old == null) throw new ApiException(Err.NOTFOUND, "知识点不存在");
        if (k.getChapterId() != null && chapterMapper.selectById(k.getChapterId()) == null)
            throw new ApiException(Err.PARAM, "章节不存在");
        mapper.updateById(k);
        audit.log("KNOWLEDGE_UPDATE", "knowledge", k.getKnowledgeId(), null, k.getKnowledgeName());
    }

    @Transactional
    public void delete(Long id) {
        KnowledgePoint old = mapper.selectById(id);
        if (old == null) throw new ApiException(Err.NOTFOUND, "知识点不存在");
        Long used = qkMapper.selectCount(Wrappers.<QuestionKnowledge>lambdaQuery()
                .eq(QuestionKnowledge::getKnowledgeId, id));
        if (used != null && used > 0)
            throw new ApiException(Err.PARAM, "该知识点已被题目引用，不能删除");
        mapper.deleteById(id);
        audit.log("KNOWLEDGE_DELETE", "knowledge", id, null, old.getKnowledgeName());
    }
}
