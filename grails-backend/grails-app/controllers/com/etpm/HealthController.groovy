package com.etpm

import com.etpm.cache.ValkeyCacheService
import com.etpm.controller.BaseApiController
import groovy.sql.Sql
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.datasource.DataSourceUtils

import javax.sql.DataSource
import java.sql.Connection

class HealthController extends BaseApiController {
    static responseFormats = ['json']

    @Autowired DataSource dataSource
    @Autowired ValkeyCacheService valkey

    def live() {
        writeJson(response, 200, [status: 'UP'])
    }

    def ready() {
        boolean dbOk = false
        Connection conn = null
        try {
            conn = DataSourceUtils.getConnection(dataSource)
            Sql sql = new Sql(conn)
            dbOk = sql.firstRow('SELECT 1 AS ok') != null
        } catch (Exception ignored) {
            dbOk = false
        } finally {
            if (conn != null) {
                DataSourceUtils.releaseConnection(conn, dataSource)
            }
        }

        boolean valkeyOk = valkey.isHealthy()
        Map<String, Object> payload = [
            status: dbOk ? 'UP' : 'DOWN',
            checks: [
                postgresql: dbOk ? 'UP' : 'DOWN',
                valkey    : valkeyOk ? 'UP' : 'DEGRADED'
            ]
        ] as Map<String, Object>

        writeJson(response, dbOk ? 200 : 503, payload)
    }
}
