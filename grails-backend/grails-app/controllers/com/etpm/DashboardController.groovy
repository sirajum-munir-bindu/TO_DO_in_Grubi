package com.etpm

import com.etpm.controller.BaseApiController
import com.etpm.model.Permissions
import com.etpm.service.DashboardService
import org.springframework.beans.factory.annotation.Autowired

class DashboardController extends BaseApiController {

    @Autowired DashboardService dashboardService

    def superAdmin() {
        handleApi(request, response) {
            requirePermission(Permissions.DASHBOARD_SUPER_ADMIN)
            writeJson(response, 200, [data: dashboardService.superAdminDashboard()])
        }
    }

    def admin() {
        handleApi(request, response) {
            requirePermission(Permissions.DASHBOARD_ADMIN)
            writeJson(response, 200, [data: dashboardService.adminDashboard()])
        }
    }

    def manager() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.DASHBOARD_MANAGER)
            writeJson(response, 200, [data: dashboardService.managerDashboard(p.userId)])
        }
    }

    def employee() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.DASHBOARD_EMPLOYEE)
            writeJson(response, 200, [data: dashboardService.employeeDashboard(p.userId)])
        }
    }
}
