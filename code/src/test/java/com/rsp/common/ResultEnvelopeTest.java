package com.rsp.common;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 统一响应信封的单元测试：字段齐全、成功与失败的 code 规则。
 */
class ResultEnvelopeTest {

    @Test
    void 成功响应包含四个字段且code为0() {
        Map<String, Object> r = R.ok(R.m("id", 1));
        assertEquals("0", r.get("code"));
        assertEquals("ok", r.get("message"));
        assertTrue(r.containsKey("data"));
        assertTrue(r.containsKey("traceId"));
    }

    @Test
    void 失败响应data为null并带业务码() {
        Map<String, Object> r = R.fail(Err.FORBID.code, "无权限");
        assertEquals("40301", r.get("code"));
        assertNull(r.get("data"));
    }

    @Test
    void 分页结构为list_total_page_size() {
        PageResult<String> p = new PageResult<>(java.util.List.of("a", "b"), 2, 1, 10);
        assertEquals(2, p.total());
        assertEquals(2, p.list().size());
        assertEquals(1, p.page());
        assertEquals(10, p.size());
    }
}
