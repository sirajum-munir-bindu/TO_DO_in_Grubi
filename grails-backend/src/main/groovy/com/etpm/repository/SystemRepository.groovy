package com.etpm.repository

import com.etpm.model.SystemSettingRecord
import groovy.sql.GroovyRowResult
import groovy.sql.Sql
import groovy.transform.CompileStatic
import org.springframework.stereotype.Repository

@CompileStatic
@Repository
class SystemRepository {
    private final DbHelper db

    SystemRepository(DbHelper db) {
        this.db = db
    }

    List<SystemSettingRecord> listSettings() {
        return db.withConnection { Sql sql ->
            List<GroovyRowResult> rows = sql.rows(
                '''
                SELECT setting_key, setting_value, description, updated_by, updated_at
                FROM system_settings
                ORDER BY setting_key ASC
                '''
            )
            return rows.collect { GroovyRowResult r -> mapRow(r) }
        }
    }

    SystemSettingRecord upsertSetting(String key, String value, UUID updatedBy) {
        return db.withConnection { Sql sql ->
            GroovyRowResult r = sql.firstRow(
                '''
                INSERT INTO system_settings (setting_key, setting_value, updated_by, updated_at)
                VALUES (?, ?, CAST(? AS uuid), NOW())
                ON CONFLICT (setting_key) DO UPDATE
                SET setting_value = EXCLUDED.setting_value,
                    updated_by    = EXCLUDED.updated_by,
                    updated_at    = NOW()
                RETURNING setting_key, setting_value, description, updated_by, updated_at
                ''',
                [key, value, updatedBy?.toString()]
            )
            return mapRow(r)
        }
    }

    private static SystemSettingRecord mapRow(GroovyRowResult r) {
        return new SystemSettingRecord(
            key        : (String) r.get('setting_key'),
            value      : (String) r.get('setting_value'),
            description: (String) r.get('description'),
            updatedBy  : DbHelper.toUuid(r.get('updated_by')),
            updatedAt  : DbHelper.toInstant(r.get('updated_at'))
        )
    }
}
