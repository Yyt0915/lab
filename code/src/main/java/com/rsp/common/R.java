package com.rsp.common;

import org.slf4j.MDC;
import java.util.LinkedHashMap;
import java.util.Map;

public class R {
    public static Map<String, Object> ok(Object data) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", "0"); m.put("message", "ok"); m.put("data", data);
        m.put("traceId", MDC.get("traceId"));
        return m;
    }

    public static Map<String, Object> fail(String code, String msg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", code); m.put("message", msg); m.put("data", null);
        m.put("traceId", MDC.get("traceId"));
        return m;
    }

    public static Map<String, Object> m(Object... kv) {
        Map<String, Object> r = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) r.put((String) kv[i], kv[i + 1]);
        return r;
    }
}