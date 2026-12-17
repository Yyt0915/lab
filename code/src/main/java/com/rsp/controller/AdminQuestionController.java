package com.rsp.controller;

import com.rsp.common.R;
import com.rsp.entity.Question;
import com.rsp.entity.QuestionOption;
import com.rsp.service.QuestionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/questions")
@PreAuthorize("hasAuthority('question:manage')")
public class AdminQuestionController {

    public record QuestionReq(Integer questionType, Integer difficulty, String stem, Long stemAssetId,
                              String analysis, List<QuestionOption> options,
                              List<Long> knowledgeIds, List<Long> sources, Integer version) {}

    private final QuestionService service;

    public AdminQuestionController(QuestionService s) { this.service = s; }

    @GetMapping
    public Map<String, Object> list(@RequestParam(defaultValue = "1") long page,
                                    @RequestParam(defaultValue = "10") long size,
                                    @RequestParam(required = false) Integer questionType,
                                    @RequestParam(required = false) Integer difficulty,
                                    @RequestParam(required = false) String keyword) {
        return R.ok(service.page(page, Math.min(size, 50), questionType, difficulty, keyword));
    }

    /**
     * 题目详情。人员1 契约表 10 只写了 GET 列表与 PUT，编辑页需要回显选项、知识点、
     * 引用原文和 version，因此补这个只读接口；不修改任何已定接口的字段与语义。
     */
    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable Long id) {
        return R.ok(service.detail(id));
    }

    @PostMapping
    public Map<String, Object> create(@RequestBody QuestionReq r) {
        Question q = new Question();
        q.setQuestionType(r.questionType()); q.setDifficulty(r.difficulty());
        q.setStem(r.stem()); q.setStemAssetId(r.stemAssetId()); q.setAnalysis(r.analysis());
        Long id = service.create(q, r.options(), r.knowledgeIds(), r.sources());
        return R.ok(R.m("questionId", id, "version", 1, "status", 0));
    }

    @PutMapping("/{id}")
    public Map<String, Object> update(@PathVariable Long id, @RequestBody QuestionReq r) {
        Question q = new Question();
        q.setQuestionId(id); q.setQuestionType(r.questionType()); q.setDifficulty(r.difficulty());
        q.setStem(r.stem()); q.setStemAssetId(r.stemAssetId()); q.setAnalysis(r.analysis());
        q.setVersion(r.version());
        service.update(q, r.options(), r.knowledgeIds(), r.sources());
        return R.ok(null);
    }
}