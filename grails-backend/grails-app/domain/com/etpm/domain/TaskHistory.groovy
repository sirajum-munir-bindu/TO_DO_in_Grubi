package com.etpm.domain

import java.time.Instant

class TaskHistory {
    UUID id
    UUID taskId
    UUID projectId
    UUID changedBy
    String fromStatus
    String toStatus
    String note
    Instant changedAt

    static constraints = {
        taskId nullable: false
        projectId nullable: false
        changedBy nullable: false
        fromStatus nullable: true, inList: ['TODO', 'DOING', 'DONE']
        toStatus nullable: false, inList: ['TODO', 'DOING', 'DONE']
        note nullable: true
        changedAt nullable: true
    }

    static mapping = {
        table 'task_history'
        version false
        id column: 'id', generator: 'uuid2', type: 'pg-uuid'
        taskId column: 'task_id', type: 'pg-uuid'
        projectId column: 'project_id', type: 'pg-uuid'
        changedBy column: 'changed_by', type: 'pg-uuid'
        fromStatus column: 'from_status'
        toStatus column: 'to_status'
        note column: 'note', type: 'text'
        changedAt column: 'changed_at', insertable: false, updateable: false
    }
}
