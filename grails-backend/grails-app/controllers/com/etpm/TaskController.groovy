package com.etpm

import com.etpm.config.ValidationUtil
import com.etpm.controller.BaseApiController
import com.etpm.dto.ApiEnvelope
import com.etpm.dto.CreateTaskRequest
import com.etpm.dto.UpdateTaskRequest
import com.etpm.dto.UpdateTaskStatusRequest
import com.etpm.model.Permissions
import com.etpm.model.TaskHistoryRecord
import com.etpm.model.TaskRecord
import com.etpm.service.TaskService
import org.springframework.beans.factory.annotation.Autowired

class TaskController extends BaseApiController {

    @Autowired TaskService taskService

    def listByProject() {
        handleApi(request, response) {
            def p = currentPrincipal()
            UUID pid = ValidationUtil.parseUuid(params.id?.toString(), 'projectId')
            List<TaskRecord> tasks = taskService.listProjectTasks(
                p, pid,
                params.status?.toString(),
                params.priority?.toString(),
                params.assigneeId?.toString(),
                params.search?.toString()
            )
            writeJson(response, 200, ApiEnvelope.ok(tasks.collect { ApiEnvelope.taskDto(it) }))
        }
    }

    def create() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.TASKS_CREATE)
            UUID pid = ValidationUtil.parseUuid(params.id?.toString(), 'projectId')
            CreateTaskRequest req = parseJsonBody(request, CreateTaskRequest)
            TaskRecord created = taskService.createTask(p, pid, req, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 201, ApiEnvelope.ok(ApiEnvelope.taskDto(created)))
        }
    }

    def getById() {
        handleApi(request, response) {
            def p = currentPrincipal()
            UUID tid = ValidationUtil.parseUuid(params.id?.toString(), 'taskId')
            writeJson(response, 200, ApiEnvelope.ok(ApiEnvelope.taskDto(taskService.getTask(p, tid))))
        }
    }

    def update() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.TASKS_UPDATE)
            UUID tid = ValidationUtil.parseUuid(params.id?.toString(), 'taskId')
            UpdateTaskRequest req = parseJsonBody(request, UpdateTaskRequest)
            TaskRecord updated = taskService.updateTask(p, tid, req, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 200, ApiEnvelope.ok(ApiEnvelope.taskDto(updated)))
        }
    }

    def updateStatus() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.TASKS_UPDATE_STATUS)
            UUID tid = ValidationUtil.parseUuid(params.id?.toString(), 'taskId')
            UpdateTaskStatusRequest req = parseJsonBody(request, UpdateTaskStatusRequest)
            TaskRecord updated = taskService.updateTaskStatus(p, tid, req, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 200, ApiEnvelope.ok(ApiEnvelope.taskDto(updated)))
        }
    }

    def history() {
        handleApi(request, response) {
            def p = currentPrincipal()
            UUID tid = ValidationUtil.parseUuid(params.id?.toString(), 'taskId')
            List<TaskHistoryRecord> entries = taskService.getHistory(p, tid)
            writeJson(response, 200, ApiEnvelope.ok(entries.collect { ApiEnvelope.taskHistoryDto(it) }))
        }
    }
}
