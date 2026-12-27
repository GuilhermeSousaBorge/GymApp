package com.gymapp.shared.audit;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.UUID;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final Clock clock;

    public AuditService(AuditLogRepository auditLogRepository, Clock clock) {
        this.auditLogRepository = auditLogRepository;
        this.clock = clock;
    }

    public void record(UUID actorId, AuditAction action, UUID entityId, String reason){
        throw new UnsupportedOperationException("B16, passo 2: gravar a auditoria");
    }
}
