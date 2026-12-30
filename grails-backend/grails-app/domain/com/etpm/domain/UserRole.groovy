package com.etpm.domain

import groovy.transform.EqualsAndHashCode

import java.time.Instant

@EqualsAndHashCode(includes = ['userId', 'roleId'])
class UserRole implements Serializable {
    private static final long serialVersionUID = 1L

    UUID userId
    UUID roleId
    UUID assignedBy
    Instant assignedAt

    static constraints = {
        userId nullable: false
        roleId nullable: false
        assignedBy nullable: true
        assignedAt nullable: true
    }

    static mapping = {
        table 'user_roles'
        version false
        id composite: ['userId', 'roleId']
        userId column: 'user_id', type: 'pg-uuid'
        roleId column: 'role_id', type: 'pg-uuid'
        assignedBy column: 'assigned_by', type: 'pg-uuid'
        assignedAt column: 'assigned_at', insertable: false, updateable: false
    }
}
