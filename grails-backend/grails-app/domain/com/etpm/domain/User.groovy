package com.etpm.domain

import java.time.Instant

class User {
    UUID id
    String email
    String fullName
    String passwordHash
    Boolean isActive = true
    Instant lastLoginAt
    Instant createdAt
    Instant updatedAt
    Instant deletedAt

    static constraints = {
        email nullable: false, blank: false, maxSize: 255
        fullName nullable: false, blank: false, maxSize: 150
        passwordHash nullable: false, blank: false
        isActive nullable: false
        lastLoginAt nullable: true
        deletedAt nullable: true
    }

    static mapping = {
        table 'users'
        version false
        id column: 'id', generator: 'uuid2', type: 'pg-uuid'
        email column: 'email'
        fullName column: 'full_name'
        passwordHash column: 'password_hash', type: 'text'
        isActive column: 'is_active'
        lastLoginAt column: 'last_login_at'
        createdAt column: 'created_at', insertable: false, updateable: false
        updatedAt column: 'updated_at', insertable: false, updateable: false
        deletedAt column: 'deleted_at'
    }
}
