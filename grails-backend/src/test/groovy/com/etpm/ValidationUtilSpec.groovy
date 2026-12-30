package com.etpm

import com.etpm.config.ValidationUtil
import com.etpm.errors.BadRequestException
import spock.lang.Specification

import java.time.LocalDate

class ValidationUtilSpec extends Specification {

    def 'normalizes valid emails and rejects malformed ones'() {
        expect:
        ValidationUtil.validateEmail('  Alice@Company.COM ') == 'alice@company.com'

        when:
        ValidationUtil.validateEmail('not-an-email')

        then:
        thrown(BadRequestException)
    }

    def 'enforces password complexity policy'() {
        when:
        ValidationUtil.validatePassword('ValidPass123!')

        then:
        noExceptionThrown()

        when:
        ValidationUtil.validatePassword(weak)

        then:
        BadRequestException ex = thrown(BadRequestException)
        ex.errorCode == 'WEAK_PASSWORD'

        where:
        weak << ['short1A', 'alllowercase123', 'NoDigitsAtAll!']
    }

    def 'validates date ranges properly'() {
        given:
        LocalDate d1 = LocalDate.of(2026, 1, 10)
        LocalDate d2 = LocalDate.of(2026, 1, 20)

        when:
        ValidationUtil.validateDateRange(d1, d2, 'startDate', 'endDate')

        then:
        noExceptionThrown()

        when:
        ValidationUtil.validateDateRange(d2, d1, 'startDate', 'endDate')

        then:
        BadRequestException ex = thrown(BadRequestException)
        ex.errorCode == 'INVALID_DATE_RANGE'
    }

    def 'clamps pagination safely'() {
        expect:
        ValidationUtil.clampPagination(0, 500) == [1, 100] as int[]
        ValidationUtil.clampPagination(2, 0) == [2, 1] as int[]
        ValidationUtil.clampPagination(3, 25) == [3, 25] as int[]
    }

    def 'parses valid UUID and rejects invalid UUID'() {
        given:
        UUID expected = UUID.randomUUID()

        expect:
        ValidationUtil.parseUuid("  ${expected}  ", 'id') == expected

        when:
        ValidationUtil.parseUuid('not-a-uuid', 'projectId')

        then:
        BadRequestException ex = thrown(BadRequestException)
        ex.errorCode == 'INVALID_UUID'
    }
}
