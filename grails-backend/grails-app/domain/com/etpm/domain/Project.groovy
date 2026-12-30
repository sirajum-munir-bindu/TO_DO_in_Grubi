package com.etpm.domain

import java.time.Instant
import java.time.LocalDate

class Project {
    UUID id
    String name
    String description = ''
    LocalDate startDate
    LocalDate endDate
    UUID managerId
    String status = 'PLANNING'
    String approvalStatus = 'PENDING_APPROVAL'
    UUID approvedBy
    Instant approvedAt
    String rejectionReason
    UUID createdBy
    Instant createdAt
    Instant updatedAt
    Instant archivedAt

    static constraints = {
        name nullable: false, blank: false, maxSize: 180
        description nullable: false
        startDate nullable: true
        endDate nullable: true
        managerId nullable: true
        status nullable: false, inList: ['PLANNING', 'ACTIVE', 'ON_HOLD', 'COMPLETED', 'ARCHIVED']
        approvalStatus nullable: false, inList: ['PENDING_APPROVAL', 'APPROVED', 'REJECTED']
        approvedBy nullable: true
        approvedAt nullable: true
        rejectionReason nullable: true
        createdBy nullable: false
        archivedAt nullable: true
    }

    static mapping = {
        table 'projects'
        version false
        id column: 'id', generator: 'uuid2', type: 'pg-uuid'
        name column: 'name'
        description column: 'description', type: 'text'
        startDate column: 'start_date'
        endDate column: 'end_date'
        managerId column: 'manager_id', type: 'pg-uuid'
        status column: 'status'
        approvalStatus column: 'approval_status'
        approvedBy column: 'approved_by', type: 'pg-uuid'
        approvedAt column: 'approved_at'
        rejectionReason column: 'rejection_reason', type: 'text'
        createdBy column: 'created_by', type: 'pg-uuid'
        createdAt column: 'created_at', insertable: false, updateable: false
        updatedAt column: 'updated_at', insertable: false, updateable: false
        archivedAt column: 'archived_at'
    }
}
