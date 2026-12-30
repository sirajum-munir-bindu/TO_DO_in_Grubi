package com.etpm

import com.etpm.config.ValidationUtil
import com.etpm.controller.BaseApiController
import com.etpm.dto.ApiEnvelope
import com.etpm.dto.UpdateSystemSettingRequest
import com.etpm.model.AuditLogRecord
import com.etpm.model.PagedResult
import com.etpm.model.Permissions
import com.etpm.model.SystemSettingRecord
import com.etpm.repository.AuditRepository
import com.etpm.repository.SystemRepository
import org.springframework.beans.factory.annotation.Autowired

class SystemController extends BaseApiController {

    @Autowired AuditRepository auditRepository
    @Autowired SystemRepository systemRepository

    def auditLogs() {
        handleApi(request, response) {
            requirePermission(Permissions.AUDIT_READ)
            int page = parseIntParam(request.getParameter('page'), 1)
            int pageSize = parseIntParam(request.getParameter('pageSize'), 25)
            int[] pg = ValidationUtil.clampPagination(page, pageSize)

            String actorIdRaw = request.getParameter('actorId')
            UUID actorUuid = (actorIdRaw != null && !actorIdRaw.trim().isEmpty())
                ? ValidationUtil.parseUuid(actorIdRaw, 'actorId')
                : null

            PagedResult<AuditLogRecord> result = auditRepository.list(
                pg[0], pg[1], actorUuid, request.getParameter('entityType'), request.getParameter('action')
            )
            writeJson(response, 200, ApiEnvelope.paged(result, result.items.collect { ApiEnvelope.auditLogDto(it) }))
        }
    }

    def listSettings() {
        handleApi(request, response) {
            requirePermission(Permissions.SYSTEM_SETTINGS)
            List<SystemSettingRecord> settings = systemRepository.listSettings()
            writeJson(response, 200, ApiEnvelope.ok(settings.collect { ApiEnvelope.systemSettingDto(it) }))
        }
    }

    def updateSetting() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.SYSTEM_SETTINGS)
            UpdateSystemSettingRequest req = parseJsonBody(request, UpdateSystemSettingRequest)
            String key = ValidationUtil.requireNonBlank(req.key, 'key', 100)
            String rawVal = (req.value ?: '').trim()
            String value = rawVal.length() > 500 ? rawVal.substring(0, 500) : rawVal

            SystemSettingRecord updated = systemRepository.upsertSetting(key, value, p.userId)
            auditRepository.record(
                p.userId,
                'SYSTEM_SETTING_UPDATED',
                'system_setting',
                null,
                [key: key, value: value] as Map<String, Object>,
                request.remoteAddr,
                extractUserAgent(request)
            )
            writeJson(response, 200, ApiEnvelope.ok(ApiEnvelope.systemSettingDto(updated)))
        }
    }
}
