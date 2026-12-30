package com.etpm.domain

import java.time.Instant
import java.time.LocalDate

class Task {
    UUID id
    UUID projectId
    String title
    String description = ''
    UUID createdBy
    String priority = 'MEDIUM'
    String status = 'TODO'
    LocalDate startDate
    LocalDate dueDate
    Instant completedAt
    Integer version = 1
    Instant createdAt
    Instant updatedAt

    static constraints = {
        projectId nullable: false
        title nullable: false, blank: false, maxSize: 200
        description nullable: false
        createdBy nullable: false
        priority nullable: false, inList: ['LOW', 'MEDIUM', 'HIGH', 'URGENT']
        status nullable: false, inList: ['TODO', 'DOING', 'DONE']
        startDate nullable: true
        dueDate nullable: true
        completedAt nullable: true
        version nullable: false, min: 1
    }

    static mapping = {
        table 'tasks'
        version 'version'
        id column: 'id', generator: 'uuid2', type: 'pg-uuid'
        projectId column: 'project_id', type: 'pg-uuid'
        title column: 'title'
        description column: 'description', type: 'text'
        createdBy column: 'created_by', type: 'pg-uuid'
        priority column: 'priority'
        status column: 'status'
        startDate column: 'start_date'
        dueDate column: 'due_date'
        completedAt column: 'completed_at'
        createdAt column: 'created_at', insertable: false, updateable: false
        updatedAt column: 'updated_at', insertable: false, updateable: false
    }
}
