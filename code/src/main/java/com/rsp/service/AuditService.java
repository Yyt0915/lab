package com.rsp.service;

import com.rsp.common.UserCtx;
import com.rsp.entity.AuditLog;
import com.rsp.mapper.AuditLogMapper;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final AuditLogMapper mapper;
    public AuditService(AuditLogMapper m) { this.mapper = m; }

    public void log(String action, String type, Long id, String before, String after) {
        AuditLog a = new AuditLog();
        a.setUserId(UserCtx.id()); a.setAction(action); a.setObjectType(type);
        a.setObjectId(id); a.setBeforeValue(before); a.setAfterValue(after); a.setIp("127.0.0.1");
        mapper.insert(a);
    }
}