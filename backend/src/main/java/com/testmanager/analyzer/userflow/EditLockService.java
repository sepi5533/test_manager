package com.testmanager.analyzer.userflow;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.userflow.persist.UserFlowMapper;

import lombok.extern.slf4j.Slf4j;

/**
 * Soft edit lock per flow key (step3 8.5): one editor at a time, expires after
 * {@code analyzer.hitl.lock-ttl-minutes}, extended by the screen's heartbeat. An expired lock can be
 * taken by anyone; there is no forced release until an admin role exists (13장).
 */
@Slf4j
@Service
public class EditLockService {

    private final UserFlowMapper uf;
    private final AnalyzerProperties props;

    public EditLockService(UserFlowMapper uf, AnalyzerProperties props) {
        this.uf = uf;
        this.props = props;
    }

    /** Acquires a free or expired lock, or extends the caller's own; HITL-002 when another user holds it. */
    public Map<String, Object> acquire(String projectCode, String flowKeyHash, String user, String clientId) {
        String cid = clientId == null || clientId.isBlank() ? "api" : Uf.cut(clientId, 64);
        int ttl = props.getHitl().getLockTtlMinutes();
        boolean ok;
        try {
            ok = uf.insertLock(projectCode, flowKeyHash, user, cid, ttl) == 1;
        } catch (DataIntegrityViolationException dup) {
            ok = false;
        }
        if (!ok && uf.refreshLock(projectCode, flowKeyHash, user, cid, ttl) == 0) {
            throw conflict(projectCode, flowKeyHash);
        }
        return view(uf.findLock(projectCode, flowKeyHash), user);
    }

    /** Heartbeat: extends the caller's lock (or retakes it when it expired and nobody else took it). */
    public Map<String, Object> refresh(String projectCode, String flowKeyHash, String user, String clientId) {
        Map<String, Object> cur = uf.findLock(projectCode, flowKeyHash);
        if (cur == null) {
            return acquire(projectCode, flowKeyHash, user, clientId);
        }
        if (!user.equals(cur.get("lockedBy"))) {
            throw conflict(projectCode, flowKeyHash);
        }
        uf.refreshLock(projectCode, flowKeyHash, user, clientId == null || clientId.isBlank() ? "api" : Uf.cut(clientId, 64),
                props.getHitl().getLockTtlMinutes());
        return view(uf.findLock(projectCode, flowKeyHash), user);
    }

    public void release(String projectCode, String flowKeyHash, String user) {
        uf.deleteLock(projectCode, flowKeyHash, user);
    }

    /** HITL-002 unless {@code user} holds a live lock (E8). */
    public void requireHeld(String projectCode, String flowKeyHash, String user) {
        Map<String, Object> cur = uf.findLock(projectCode, flowKeyHash);
        if (cur == null || !user.equals(cur.get("lockedBy"))) {
            throw conflict(projectCode, flowKeyHash);
        }
    }

    public Map<String, Object> current(String projectCode, String flowKeyHash, String user) {
        Map<String, Object> cur = uf.findLock(projectCode, flowKeyHash);
        return cur == null ? null : view(cur, user);
    }

    private HitlException conflict(String projectCode, String flowKeyHash) {
        Map<String, Object> cur = uf.findLock(projectCode, flowKeyHash);
        HitlException e = new HitlException(ErrorCode.HITL_002,
                cur == null ? "편집 잠금이 없음 (편집을 다시 시작하세요)" : "다른 사용자가 편집 중");
        if (cur != null) {
            e.with("lockedBy", cur.get("lockedBy")).with("expiresAt", String.valueOf(cur.get("expiresAt")));
        }
        return e;
    }

    private static Map<String, Object> view(Map<String, Object> cur, String user) {
        if (cur == null) {
            return null;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("lockedBy", cur.get("lockedBy"));
        out.put("lockedAt", String.valueOf(cur.get("lockedAt")));
        out.put("expiresAt", String.valueOf(cur.get("expiresAt")));
        out.put("mine", user != null && user.equals(cur.get("lockedBy")));
        return out;
    }

    /** Expired lock rows are removed hourly (10.5). */
    @Scheduled(cron = "${analyzer.hitl.lock-purge-cron:0 0 * * * *}")
    public void purgeExpired() {
        try {
            int n = uf.purgeExpiredLocks();
            if (n > 0) {
                log.info("purged {} expired user-flow locks", n);
            }
        } catch (RuntimeException e) {
            log.warn("lock purge failed: {}", e.getMessage());
        }
    }
}
