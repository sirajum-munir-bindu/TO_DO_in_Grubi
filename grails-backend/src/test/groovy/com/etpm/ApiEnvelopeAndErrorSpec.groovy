package com.etpm

import com.etpm.dto.ApiEnvelope
import com.etpm.errors.ConflictException
import com.etpm.errors.ErrorResponseHelper
import com.etpm.model.ApprovalStatus
import com.etpm.model.PagedResult
import com.etpm.model.ProjectRecord
import com.etpm.model.ProjectStatus
import org.postgresql.util.PSQLException
import org.postgresql.util.PSQLState
import org.springframework.mock.web.MockHttpServletRequest
import spock.lang.Specification

import java.time.Instant

class ApiEnvelopeAndErrorSpec extends Specification {

    def 'ApiEnvelope.paged computes meta accurately'() {
        given:
        PagedResult<String> pr = new PagedResult<>(['a', 'b'], 2, 2, 5L)

        when:
        Map<String, Object> env = ApiEnvelope.paged(pr, pr.items)

        then:
        env.data == ['a', 'b']
        env.meta == [page: 2, pageSize: 2, total: 5L, totalPages: 3L]
    }

    def 'ApiEnvelope.projectDto computes taskCounts and progressPercent'() {
        given:
        ProjectRecord p = new ProjectRecord(
            id            : UUID.randomUUID(),
            name          : 'Core API',
            description   : 'Migration',
            status        : ProjectStatus.ACTIVE,
            approvalStatus: ApprovalStatus.APPROVED,
            createdBy     : UUID.randomUUID(),
            memberCount   : 4,
            todoCount     : 1,
            doingCount    : 1,
            doneCount     : 2,
            createdAt     : Instant.parse('2026-01-01T00:00:00Z'),
            updatedAt     : Instant.parse('2026-01-02T00:00:00Z')
        )

        when:
        Map<String, Object> dto = ApiEnvelope.projectDto(p)

        then:
        dto.status == 'ACTIVE'
        dto.approvalStatus == 'APPROVED'
        dto.progressPercent == 50
        dto.taskCounts == [todo: 1, doing: 1, done: 2, total: 4]
        dto.createdAt == '2026-01-01T00:00:00Z'
    }

    def 'ErrorResponseHelper maps AppException and preserves requestId'() {
        given:
        MockHttpServletRequest req = new MockHttpServletRequest('PATCH', '/api/tasks/123/status')
        req.addHeader('X-Request-Id', 'req-abc-123')
        ConflictException ex = new ConflictException('Already doing', 'ONE_DOING_TASK_PER_PROJECT', [blockingTaskId: 't1'])

        when:
        ErrorResponseHelper.ResolvedError resolved = ErrorResponseHelper.resolveException(req, ex)

        then:
        resolved.status == 409
        resolved.body.error.code == 'ONE_DOING_TASK_PER_PROJECT'
        resolved.body.error.message == 'Already doing'
        resolved.body.error.details == [blockingTaskId: 't1']
        resolved.body.error.requestId == 'req-abc-123'
    }

    def 'ErrorResponseHelper maps PostgreSQL SQLSTATE 23505, 23503, and 22P02'() {
        given:
        MockHttpServletRequest req = new MockHttpServletRequest('POST', '/api/users')

        expect:
        ErrorResponseHelper.resolveException(req, new PSQLException('dup', PSQLState.UNIQUE_VIOLATION)).status == 409
        ErrorResponseHelper.resolveException(req, new PSQLException('fk', PSQLState.FOREIGN_KEY_VIOLATION)).status == 409
        ErrorResponseHelper.resolveException(req, new PSQLException('uuid', PSQLState.INVALID_PARAMETER_VALUE)).status == 500
        ErrorResponseHelper.resolveException(req, new PSQLException('uuid', PSQLState.DATA_ERROR) {
            @Override
            String getSQLState() { '22P02' }
        }).status == 400
    }
}
