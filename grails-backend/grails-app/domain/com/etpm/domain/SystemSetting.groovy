package com.etpm.domain

import java.time.Instant

class SystemSetting {
    String id
    String settingValue
    String description
    UUID updatedBy
    Instant updatedAt

    static constraints = {
        id nullable: false, blank: false, maxSize: 100
        settingValue nullable: false
        description nullable: true
        updatedBy nullable: true
        updatedAt nullable: true
    }

    static mapping = {
        table 'system_settings'
        version false
        id column: 'setting_key', generator: 'assigned'
        settingValue column: 'setting_value', type: 'text'
        description column: 'description', type: 'text'
        updatedBy column: 'updated_by', type: 'pg-uuid'
        updatedAt column: 'updated_at', insertable: false, updateable: false
    }
}
