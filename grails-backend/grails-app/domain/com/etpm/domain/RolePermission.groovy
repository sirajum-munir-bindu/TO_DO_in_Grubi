package com.etpm.domain

import groovy.transform.EqualsAndHashCode

import java.time.Instant

@EqualsAndHashCode(includes = ['roleId', 'permissionId'])
class RolePermission implements Serializable {
    private static final long serialVersionUID = 1L

    UUID roleId
    UUID permissionId
    Instant grantedAt

    static constraints = {
        roleId nullable: false
        permissionId nullable: false
        grantedAt nullable: true
    }

    static mapping = {
        table 'role_permissions'
        version false
        id composite: ['roleId', 'permissionId']
        roleId column: 'role_id', type: 'pg-uuid'
        permissionId column: 'permission_id', type: 'pg-uuid'
        grantedAt column: 'granted_at', insertable: false, updateable: false
    }
}
