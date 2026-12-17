package com.rsp.service;

import com.rsp.common.ApiException;
import com.rsp.common.UserCtx;
import com.rsp.common.Err;
import com.rsp.entity.Question;
import com.rsp.entity.QuestionOption;
import com.rsp.entity.QuestionVersion;
import com.rsp.mapper.LevelQuestionMapper;
import com.rsp.mapper.QuestionKnowledgeMapper;
import com.rsp.mapper.QuestionMapper;
import com.rsp.mapper.QuestionOptionMapper;
import com.rsp.mapper.QuestionSourceMapper;
import com.rsp.mapper.QuestionVersionMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 题目修改的单元测试：版本号递增、关卡指针同步、乐观锁冲突。
 */
@ExtendWith(MockitoExtension.class)
class QuestionServiceTest {

    @Mock
    private QuestionMapper questionMapper;
    @Mock
    private QuestionVersionMapper versionMapper;
    @Mock
    private QuestionOptionMapper optionMapper;
    @Mock
    private QuestionKnowledgeMapper qkMapper;
    @Mock
    private QuestionSourceMapper qsMapper;
    @Mock
    private LevelQuestionMapper lqMapper;
    @Mock
    private AuditService auditService;

    private QuestionService questionService;

    @BeforeEach
    void setUp() {
        UserCtx.set(1L);
        questionService = new QuestionService(questionMapper, versionMapper, optionMapper,
                qkMapper, qsMapper, lqMapper, auditService);
    }

    @AfterEach
    void tearDown() {
        UserCtx.clear();
    }

    private QuestionOption option(String key, int correct) {
        QuestionOption o = new QuestionOption();
        o.setOptionKey(key);
        o.setContent(key + " 选项");
        o.setIsCorrect(correct);
        return o;
    }

    private Question question(int version) {
        Question q = new Question();
        q.setQuestionId(1L);
        q.setQuestionType(1);
        q.setStem("中共一大召开于哪一年？");
        q.setDifficulty(1);
        q.setAnalysis("1921 年");
        q.setVersion(version);
        return q;
    }

    @Test
    @DisplayName("修改题目：生成新版本并同步关卡指针")
    void updateCreatesNewVersionAndSyncsLevelPointer() {
        Question old = question(1);
        old.setCurrentVersion(1);
        when(questionMapper.selectById(1L)).thenReturn(old);
        when(questionMapper.update(any(Question.class), any())).thenReturn(1);

        questionService.update(question(1),
                List.of(option("A", 0), option("B", 1)),
                List.of(1L), List.of(1L));

        ArgumentCaptor<QuestionVersion> captor = ArgumentCaptor.forClass(QuestionVersion.class);
        verify(versionMapper).insert(captor.capture());
        assertEquals(2, captor.getValue().getVersion(), "新版本号应为 2");
        verify(lqMapper).syncVersion(1L, 2);
        verify(questionMapper).updateById(any(Question.class));
    }

    @Test
    @DisplayName("用旧 version 修改：返回 40905 冲突")
    void updateWithStaleVersionConflicts() {
        when(questionMapper.selectById(1L)).thenReturn(question(1));
        when(questionMapper.update(any(Question.class), any())).thenReturn(0);

        ApiException ex = assertThrows(ApiException.class,
                () -> questionService.update(question(1),
                        List.of(option("A", 0), option("B", 1)),
                        List.of(1L), List.of(1L)));
        assertEquals(Err.CONFLICT, ex.err);
    }

    @Test
    @DisplayName("单选题给两个正确答案：参数校验拒绝")
    void invalidSingleChoiceRejected() {
        when(questionMapper.selectById(1L)).thenReturn(question(1));
        ApiException ex = assertThrows(ApiException.class,
                () -> questionService.update(question(1),
                        List.of(option("A", 1), option("B", 1)),
                        List.of(1L), List.of(1L)));
        assertEquals(Err.PARAM, ex.err);
    }

    @Test
    @DisplayName("多选题只给一个正确答案：参数校验拒绝")
    void invalidMultiChoiceRejected() {
        Question q = question(1);
        q.setQuestionType(2);
        when(questionMapper.selectById(1L)).thenReturn(question(1));

        ApiException ex = assertThrows(ApiException.class,
                () -> questionService.update(q,
                        List.of(option("A", 1), option("B", 0)),
                        List.of(1L), List.of(1L)));
        assertEquals(Err.PARAM, ex.err);
    }
}
