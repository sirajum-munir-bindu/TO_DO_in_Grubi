package com.etpm.dto

import groovy.transform.CompileStatic

import java.time.LocalDate

@CompileStatic
class LoginRequest {
    String email
    String password
}

@CompileStatic
class CreateUserRequest {
    String email
    String fullName
    String password
    List<String> roles = []
}

@CompileStatic
class UpdateUserRequest {
    String fullName
    Boolean isActive
}

@CompileStatic
class UpdateUserRolesRequest {
    List<String> roles = []
}

@CompileStatic
class CreateRoleRequest {
    String code
    String name
    String description
    List<String> permissionCodes = []
}

@CompileStatic
class UpdateRoleRequest {
    String name
    String description
    List<String> permissionCodes = []
}

@CompileStatic
class CreateProjectRequest {
    String name
    String description
    LocalDate startDate
    LocalDate endDate
    UUID managerId
    String status
    List<UUID> memberIds = []
}

@CompileStatic
class UpdateProjectRequest {
    String name
    String description
    LocalDate startDate
    LocalDate endDate
    String status
}

@CompileStatic
class RejectProjectRequest {
    String reason
}

@CompileStatic
class AssignManagerRequest {
    UUID managerId
}

@CompileStatic
class AddProjectMemberRequest {
    UUID userId
}

@CompileStatic
class CreateTaskRequest {
    String title
    String description
    UUID assigneeId
    String priority
    LocalDate startDate
    LocalDate dueDate
}

@CompileStatic
class UpdateTaskRequest {
    String title
    String description
    UUID assigneeId
    String priority
    LocalDate startDate
    LocalDate dueDate
}

@CompileStatic
class UpdateTaskStatusRequest {
    String status
    Integer version
    String note
}

@CompileStatic
class UpdateSystemSettingRequest {
    String key
    String value
}
