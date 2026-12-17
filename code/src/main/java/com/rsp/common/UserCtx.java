package com.rsp.common;

public class UserCtx {
    private static final ThreadLocal<Long> H = new ThreadLocal<>();
    public static void set(Long id) { H.set(id); }
    public static Long id() {
        Long id = H.get();
        if (id == null) throw new ApiException(Err.UNAUTH);
        return id;
    }
    public static void clear() { H.remove(); }

    /** 公开接口用：未登录返回 null，不抛异常 */
    public static Long optionalId() { return H.get(); }
}