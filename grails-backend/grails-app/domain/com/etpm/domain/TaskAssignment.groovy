package com.etpm.domain

import java.time.Instant

class TaskAssignment {
    UUID id
    UUID taskId
    UUID userId
    Boolean isPrimary = true
    UUID assignedBy
    Instant assignedAt

    static constraints = {
        taskId nullable: false
        userId nullable: false
        isPrimary nullable: false
        assignedBy nullable: false
        assignedAt nullable: true
    }

    static mapping = {
        table 'task_assignments'
        version false
        id column: 'id', generator: 'uuid2', type: 'pg-uuid'
        taskId column: 'task_id', type: 'pg-uuid'
        userId column: 'user_id', type: 'pg-uuid'
        isPrimary column: 'is_primary'
        assignedBy column: 'assigned_by', type: 'pg-uuid'
        assignedAt column: 'assigned_at', insertable: false, updateable: false
    }
}
