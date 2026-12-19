package com.rsp.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rsp.common.*;
import com.rsp.entity.*;
import com.rsp.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

@Service
public class StoryService {

    private final StoryMapper storyMapper;
    private final ChapterMapper chapterMapper;
    private final MediaAssetMapper assetMapper;
    private final LevelMapper levelMapper;
    private final LevelProgressMapper progressMapper;
    private final AuditService audit;

    public StoryService(StoryMapper s, ChapterMapper c, MediaAssetMapper a,
                        LevelMapper l, LevelProgressMapper p, AuditService au) {
        this.storyMapper = s;
        this.chapterMapper = c;
        this.assetMapper = a;
        this.levelMapper = l;
        this.progressMapper = p;
        this.audit = au;
    }

    public PageResult<Map<String, Object>> list(long page, long size) {
        Page<Story> p = storyMapper.selectPage(new Page<>(page, size),
                Wrappers.<Story>lambdaQuery().eq(Story::getPublishStatus, 2)
                        .eq(Story::getIsDeleted, 0).orderByAsc(Story::getSortNo));
        Long uid = UserCtx.optionalId();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Story s : p.getRecords()) {
            rows.add(R.m("storyId", s.getStoryId(), "title", s.getTitle(), "summary", s.getSummary(),
                    "coverUrl", url(s.getCoverAssetId()), "chapterCount", chapterCount(s.getStoryId()),
                    "progressPercent", progressPercent(s.getStoryId(), uid)));
        }
        return new PageResult<>(rows, p.getTotal(), page, size);
    }

    public Object detail(Long id) {
        Story s = storyMapper.selectById(id);
        if (s == null || s.getPublishStatus() != 2 || s.getIsDeleted() == 1) {
            throw new ApiException(Err.NOTFOUND, "故事不存在");
        }
        Long uid = UserCtx.optionalId();
        List<Chapter> cs = chapters(id, 1);

        int totalLevels = 0;
        int totalPassed = 0;
        boolean prevChapterDone = true;
        List<Map<String, Object>> chapterRows = new ArrayList<>();

        for (Chapter c : cs) {
            List<Level> levels = levelsOfChapter(c.getChapterId());
            long passed = passedCount(levels, uid);
            totalLevels += levels.size();
            totalPassed += passed;

            chapterRows.add(R.m(
                    "chapterId", c.getChapterId(),
                    "title", c.getTitle(),
                    "sortNo", c.getSortNo(),
                    "sceneUrl", url(c.getSceneAssetId()),
                    "levelCount", levels.size(),
                    "passedLevelCount", passed,
                    "unlocked", prevChapterDone
            ));
            prevChapterDone = !levels.isEmpty() && passed >= levels.size();
        }

        int progress = totalLevels == 0 ? 0 : (int) Math.round(totalPassed * 100.0 / totalLevels);

        return R.m("storyId", s.getStoryId(),
                "title", s.getTitle(),
                "subtitle", s.getSubtitle(),
                "summary", s.getSummary(),
                "era", s.getEra(),
                "coverUrl", url(s.getCoverAssetId()),
                "chapterCount", cs.size(),
                "levelCount", totalLevels,
                "progressPercent", progress,
                "version", s.getVersion(),
                "chapters", chapterRows);
    }

    /** 后台详情：不限制发布状态，回显全部章节供编辑使用 */
    public Map<String, Object> adminDetail(Long id) {
        Story s = storyMapper.selectById(id);
        if (s == null || s.getIsDeleted() == 1) throw new ApiException(Err.NOTFOUND, "故事不存在");
        List<Chapter> cs = chapterMapper.selectList(Wrappers.<Chapter>lambdaQuery()
                .eq(Chapter::getStoryId, id).eq(Chapter::getIsDeleted, 0)
                .orderByAsc(Chapter::getSortNo));
        List<Map<String, Object>> chapterRows = new ArrayList<>();
        for (Chapter c : cs) {
            chapterRows.add(R.m("chapterId", c.getChapterId(), "title", c.getTitle(),
                    "sortNo", c.getSortNo(), "status", c.getStatus(), "version", c.getVersion()));
        }
        return R.m("storyId", s.getStoryId(), "title", s.getTitle(), "subtitle", s.getSubtitle(),
                "summary", s.getSummary(), "era", s.getEra(), "coverAssetId", s.getCoverAssetId(),
                "sortNo", s.getSortNo(), "publishStatus", s.getPublishStatus(),
                "version", s.getVersion(), "chapters", chapterRows);
    }

    @Transactional
    public Long create(Story s) {
        if (s.getTitle() == null || s.getTitle().isBlank()) throw new ApiException(Err.PARAM, "标题不能为空");
        s.setStoryId(null);
        s.setPublishStatus(0);
        s.setIsDeleted(0);
        if (s.getSortNo() == null) s.setSortNo(0);
        storyMapper.insert(s);
        audit.log("STORY_CREATE", "story", s.getStoryId(), null, s.getTitle());
        return s.getStoryId();
    }

    public void update(Story s) {
        Story old = storyMapper.selectById(s.getStoryId());
        if (old == null) throw new ApiException(Err.NOTFOUND, "故事不存在");
        s.setVersion((old.getVersion() == null ? 1 : old.getVersion()) + 1);
        storyMapper.updateById(s);
        audit.log("STORY_UPDATE", "story", s.getStoryId(), null, s.getTitle());
    }

    /** 后台分页：不限发布状态，返回编辑所需全部字段 */
    public PageResult<Map<String, Object>> adminList(long page, long size) {
        Page<Story> p = storyMapper.selectPage(new Page<>(page, size),
                Wrappers.<Story>lambdaQuery().eq(Story::getIsDeleted, 0)
                        .orderByAsc(Story::getSortNo));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Story s : p.getRecords()) {
            rows.add(R.m("storyId", s.getStoryId(), "title", s.getTitle(), "subtitle", s.getSubtitle(),
                    "summary", s.getSummary(), "era", s.getEra(), "sortNo", s.getSortNo(),
                    "publishStatus", s.getPublishStatus(), "version", s.getVersion()));
        }
        return new PageResult<>(rows, p.getTotal(), page, size);
    }

    @Transactional
    public void deleteStory(Long id) {
        Story old = storyMapper.selectById(id);
        if (old == null) throw new ApiException(Err.NOTFOUND, "故事不存在");
        long chapters = chapterMapper.selectCount(Wrappers.<Chapter>lambdaQuery()
                .eq(Chapter::getStoryId, id).eq(Chapter::getIsDeleted, 0));
        if (chapters > 0) throw new ApiException(Err.PARAM, "故事下仍有章节，不能删除");
        Story upd = new Story();
        upd.setStoryId(id);
        upd.setIsDeleted(1);
        upd.setDeletedAt(LocalDateTime.now(ZoneOffset.UTC));
        storyMapper.updateById(upd);
        audit.log("STORY_DELETE", "story", id, null, old.getTitle());
    }

    public List<Chapter> chapters(Long storyId, Integer status) {
        return chapterMapper.selectList(Wrappers.<Chapter>lambdaQuery()
                .eq(storyId != null, Chapter::getStoryId, storyId)
                .eq(status != null, Chapter::getStatus, status)
                .eq(Chapter::getIsDeleted, 0)
                .orderByAsc(Chapter::getStoryId).orderByAsc(Chapter::getSortNo));
    }

    @Transactional
    public Long createChapter(Chapter c) {
        if (c.getStoryId() == null || storyMapper.selectById(c.getStoryId()) == null) {
            throw new ApiException(Err.PARAM, "故事不存在");
        }
        if (c.getTitle() == null || c.getTitle().isBlank()) {
            throw new ApiException(Err.PARAM, "章节标题不能为空");
        }
        if (c.getSortNo() == null) c.setSortNo(0);
        long dup = chapterMapper.selectCount(Wrappers.<Chapter>lambdaQuery()
                .eq(Chapter::getStoryId, c.getStoryId())
                .eq(Chapter::getSortNo, c.getSortNo())
                .eq(Chapter::getIsDeleted, 0));
        if (dup > 0) throw new ApiException(Err.PARAM, "同一故事内章节序号重复");
        c.setChapterId(null);
        c.setIsDeleted(0);
        c.setVersion(1);
        if (c.getStatus() == null) c.setStatus(0);
        chapterMapper.insert(c);
        audit.log("CHAPTER_CREATE", "chapter", c.getChapterId(), null, c.getTitle());
        return c.getChapterId();
    }

    public void updateChapter(Chapter c) {
        Chapter old = chapterMapper.selectById(c.getChapterId());
        if (old == null) throw new ApiException(Err.NOTFOUND, "章节不存在");
        c.setVersion((old.getVersion() == null ? 1 : old.getVersion()) + 1);
        chapterMapper.updateById(c);
        audit.log("CHAPTER_UPDATE", "chapter", c.getChapterId(), null, c.getTitle());
    }

    public void deleteChapter(Long id) {
        if (chapterMapper.selectById(id) == null) {
            throw new ApiException(Err.NOTFOUND, "章节不存在");
        }
        long levels = levelMapper.selectCount(Wrappers.<Level>lambdaQuery()
                .eq(Level::getChapterId, id).eq(Level::getIsDeleted, 0));
        if (levels > 0) throw new ApiException(Err.PARAM, "章节下仍有关卡，不能删除");
        Chapter upd = new Chapter();
        upd.setChapterId(id);
        upd.setIsDeleted(1);
        upd.setDeletedAt(LocalDateTime.now(ZoneOffset.UTC));
        chapterMapper.updateById(upd);
        audit.log("CHAPTER_DELETE", "chapter", id, null, null);
    }

    // ------------------------------------------------------------------ 内部方法

    private List<Level> levelsOfChapter(Long chapterId) {
        return levelMapper.selectList(Wrappers.<Level>lambdaQuery()
                .eq(Level::getChapterId, chapterId)
                .eq(Level::getStatus, 1)
                .eq(Level::getIsDeleted, 0)
                .orderByAsc(Level::getSortNo));
    }

    private long passedCount(List<Level> levels, Long userId) {
        if (userId == null || levels.isEmpty()) return 0;
        List<Long> ids = levels.stream().map(Level::getLevelId).toList();
        Long c = progressMapper.selectCount(Wrappers.<LevelProgress>lambdaQuery()
                .eq(LevelProgress::getUserId, userId)
                .in(LevelProgress::getLevelId, ids)
                .eq(LevelProgress::getStatus, 3));
        return c == null ? 0 : c;
    }

    private int progressPercent(Long storyId, Long userId) {
        if (userId == null) return 0;
        int total = 0;
        int passed = 0;
        for (Chapter c : chapters(storyId, 1)) {
            List<Level> levels = levelsOfChapter(c.getChapterId());
            total += levels.size();
            passed += passedCount(levels, userId);
        }
        return total == 0 ? 0 : (int) Math.round(passed * 100.0 / total);
    }

    private long chapterCount(Long id) {
        return chapterMapper.selectCount(Wrappers.<Chapter>lambdaQuery()
                .eq(Chapter::getStoryId, id).eq(Chapter::getStatus, 1).eq(Chapter::getIsDeleted, 0));
    }

    private String url(Long assetId) {
        if (assetId == null) return null;
        MediaAsset a = assetMapper.selectById(assetId);
        return a == null ? null : a.getFileUrl();
    }
}
