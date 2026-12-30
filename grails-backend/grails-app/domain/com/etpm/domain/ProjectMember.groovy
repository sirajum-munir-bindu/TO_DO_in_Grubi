package com.etpm.domain

import groovy.transform.EqualsAndHashCode

import java.time.Instant

@EqualsAndHashCode(includes = ['projectId', 'userId'])
class ProjectMember implements Serializable {
    private static final long serialVersionUID = 1L

    UUID projectId
    UUID userId
    UUID addedBy
    Instant joinedAt

    static constraints = {
        projectId nullable: false
        userId nullable: false
        addedBy nullable: false
        joinedAt nullable: true
    }

    static mapping = {
        table 'project_members'
        version false
        id composite: ['projectId', 'userId']
        projectId column: 'project_id', type: 'pg-uuid'
        userId column: 'user_id', type: 'pg-uuid'
        addedBy column: 'added_by', type: 'pg-uuid'
        joinedAt column: 'joined_at', insertable: false, updateable: false
    }
}
