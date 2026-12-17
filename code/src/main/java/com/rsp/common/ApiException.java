package com.rsp.common;

public class ApiException extends RuntimeException {
    public final Err err;
    public ApiException(Err e) { super(e.msg); this.err = e; }
    public ApiException(Err e, String m) { super(m); this.err = e; }
}