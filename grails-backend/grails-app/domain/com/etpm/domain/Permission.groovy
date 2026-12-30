package com.etpm.domain

import java.time.Instant

class Permission {
    UUID id
    String code
    String resource
    String action
    String description
    Instant createdAt

    static constraints = {
        code nullable: false, blank: false, maxSize: 100, unique: true
        resource nullable: false, blank: false, maxSize: 64
        action nullable: false, blank: false, maxSize: 64
        description nullable: true
    }

    static mapping = {
        table 'permissions'
        version false
        id column: 'id', generator: 'uuid2', type: 'pg-uuid'
        code column: 'code'
        resource column: 'resource'
        action column: 'action'
        description column: 'description', type: 'text'
        createdAt column: 'created_at', insertable: false, updateable: false
    }
}
