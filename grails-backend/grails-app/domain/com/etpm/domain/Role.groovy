package com.etpm.domain

import java.time.Instant

class Role {
    UUID id
    String code
    String name
    String description
    Boolean isSystem = false
    Instant createdAt
    Instant updatedAt

    static constraints = {
        code nullable: false, blank: false, maxSize: 64, unique: true
        name nullable: false, blank: false, maxSize: 120
        description nullable: true
        isSystem nullable: false
    }

    static mapping = {
        table 'roles'
        version false
        id column: 'id', generator: 'uuid2', type: 'pg-uuid'
        code column: 'code'
        name column: 'name'
        description column: 'description', type: 'text'
        isSystem column: 'is_system'
        createdAt column: 'created_at', insertable: false, updateable: false
        updatedAt column: 'updated_at', insertable: false, updateable: false
    }
}
