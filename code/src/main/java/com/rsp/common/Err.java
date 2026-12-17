package com.rsp.common;

public enum Err {
    PARAM("40001", 400, "参数非法"),
    UNAUTH("40101", 401, "未登录或令牌失效"),
    FORBID("40301", 403, "无权限"),
    OTHER("40302", 403, "越权访问他人数据"),
    DISABLED("40303", 403, "账号被禁用或注销"),
    NOTFOUND("40401", 404, "资源不存在"),
    CONFLICT("40905", 409, "数据已被修改，请刷新重试"),
    TOOMANY("42901", 429, "请求过于频繁"),
    ATTEMPT_LIMIT("41001", 410, "当日答题次数已用完"),
    ATTEMPT_CLOSED("41002", 410, "尝试已超时或已结算"),
    QUESTION_MISMATCH("41003", 410, "题目不属于本次尝试"),
    OPTION_INVALID("41004", 410, "选项选择非法"),
    SNAPSHOT_MISSING("50002", 500, "题目版本快照缺失"),
    SERVER("50001", 500, "服务异常");

    public final String code; public final int http; public final String msg;
    Err(String c, int h, String m) { code = c; http = h; msg = m; }
}