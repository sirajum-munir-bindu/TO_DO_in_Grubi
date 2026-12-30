package com.etpm.repository

import groovy.sql.GroovyRowResult
import groovy.sql.Sql
import groovy.transform.CompileStatic
import org.springframework.jdbc.datasource.DataSourceUtils
import org.springframework.stereotype.Component
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate

import javax.sql.DataSource
import java.sql.Connection
import java.sql.Date
import java.sql.Timestamp
import java.time.Instant
import java.time.LocalDate

@CompileStatic
@Component
class DbHelper {
    final DataSource dataSource
    private final TransactionTemplate txTemplate

    DbHelper(DataSource dataSource, PlatformTransactionManager txManager) {
        this.dataSource = dataSource
        this.txTemplate = new TransactionTemplate(txManager)
    }

    def <T> T withConnection(Closure<T> action) {
        Connection conn = DataSourceUtils.getConnection(dataSource)
        try {
            Sql sql = new Sql(conn)
            return action.call(sql)
        } finally {
            DataSourceUtils.releaseConnection(conn, dataSource)
        }
    }

    def <T> T withTransaction(Closure<T> action) {
        return txTemplate.execute { status ->
            return withConnection(action)
        }
    }

    static UUID toUuid(Object value) {
        if (value == null) return null
        if (value instanceof UUID) return (UUID) value
        return UUID.fromString(value.toString())
    }

    static Instant toInstant(Object value) {
        if (value == null) return null
        if (value instanceof Instant) return (Instant) value
        if (value instanceof Timestamp) return ((Timestamp) value).toInstant()
        if (value instanceof java.time.OffsetDateTime) return ((java.time.OffsetDateTime) value).toInstant()
        return Instant.parse(value.toString())
    }

    static LocalDate toLocalDate(Object value) {
        if (value == null) return null
        if (value instanceof LocalDate) return (LocalDate) value
        if (value instanceof Date) return ((Date) value).toLocalDate()
        return LocalDate.parse(value.toString())
    }

    static Timestamp toTimestamp(Instant instant) {
        return instant == null ? null : Timestamp.from(instant)
    }

    static Date toSqlDate(LocalDate localDate) {
        return localDate == null ? null : Date.valueOf(localDate)
    }

    static long toLong(Object value) {
        if (value == null) return 0L
        return ((Number) value).longValue()
    }

    static int toInt(Object value) {
        if (value == null) return 0
        return ((Number) value).intValue()
    }

    static boolean toBoolean(Object value) {
        if (value == null) return false
        if (value instanceof Boolean) return ((Boolean) value).booleanValue()
        return Boolean.parseBoolean(value.toString())
    }

    static List<String> parseRolesCsv(Object csv) {
        String s = csv?.toString() ?: ''
        if (s.isEmpty()) return []
        return s.split(',').findAll { String part -> !part.isEmpty() }.toList()
    }

    static Object getVal(GroovyRowResult row, String key) {
        return row.get(key)
    }
}
