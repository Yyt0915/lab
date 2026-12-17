package com.rsp.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rsp.common.*;
import com.rsp.entity.QuestionSource;
import com.rsp.entity.SourceMaterial;
import com.rsp.mapper.QuestionSourceMapper;
import com.rsp.mapper.SourceMaterialMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SourceService {

    private final SourceMaterialMapper mapper;
    private final QuestionSourceMapper qsMapper;
    private final AuditService audit;

    public SourceService(SourceMaterialMapper m, QuestionSourceMapper qs, AuditService au) {
        this.mapper = m;
        this.qsMapper = qs;
        this.audit = au;
    }

    public PageResult<SourceMaterial> list(long page, long size, String keyword, Integer sourceType) {
        Page<SourceMaterial> p = mapper.selectPage(new Page<>(page, size),
                Wrappers.<SourceMaterial>lambdaQuery()
                        .eq(sourceType != null, SourceMaterial::getSourceType, sourceType)
                        .and(keyword != null && !keyword.isBlank(),
                                w -> w.like(SourceMaterial::getTitle, keyword))
                        .orderByAsc(SourceMaterial::getSourceId));
        return new PageResult<>(p.getRecords(), p.getTotal(), page, size);
    }

    public SourceMaterial get(Long id) {
        SourceMaterial s = mapper.selectById(id);
        if (s == null) throw new ApiException(Err.NOTFOUND, "史料来源不存在");
        return s;
    }

    @Transactional
    public Long create(SourceMaterial s) {
        if (s.getTitle() == null || s.getTitle().isBlank())
            throw new ApiException(Err.PARAM, "标题不能为空");
        if (s.getSourceType() == null) s.setSourceType(1);
        if (s.getVerified() == null) s.setVerified(0);
        s.setSourceId(null);
        if (s.getVerified() == 1) s.setVerifiedBy(UserCtx.id());
        mapper.insert(s);
        audit.log("SOURCE_CREATE", "source", s.getSourceId(), null, s.getTitle());
        return s.getSourceId();
    }

    public void update(SourceMaterial s) {
        SourceMaterial old = mapper.selectById(s.getSourceId());
        if (old == null) throw new ApiException(Err.NOTFOUND, "史料来源不存在");
        if (s.getVerified() != null && s.getVerified() == 1) s.setVerifiedBy(UserCtx.id());
        mapper.updateById(s);
        audit.log("SOURCE_UPDATE", "source", s.getSourceId(), null, s.getTitle());
    }

    @Transactional
    public void delete(Long id) {
        SourceMaterial old = mapper.selectById(id);
        if (old == null) throw new ApiException(Err.NOTFOUND, "史料来源不存在");
        Long used = qsMapper.selectCount(Wrappers.<QuestionSource>lambdaQuery()
                .eq(QuestionSource::getSourceId, id));
        if (used != null && used > 0)
            throw new ApiException(Err.PARAM, "该史料已被题目引用，不能删除");
        mapper.deleteById(id);
        audit.log("SOURCE_DELETE", "source", id, null, old.getTitle());
    }
}
