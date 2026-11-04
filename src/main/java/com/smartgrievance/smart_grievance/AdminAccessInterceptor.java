
package com.smartgrievance.smart_grievance;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AdminAccessInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws IOException {

        String path = request.getRequestURI();
        String method = request.getMethod();

        boolean adminPage = "/admin.html".equals(path);

        // Protect the admin dashboard and administrative APIs.
        boolean adminApi =
                path.startsWith("/admin/");

        // The dashboard uses this endpoint to load all grievances.
        boolean allGrievances =
                "/grievances".equals(path)
                && "GET".equalsIgnoreCase(method);

        // Only administrators should change grievance status.
        boolean updateStatus =
                path.matches("/grievances/\\d+/status")
                && "PUT".equalsIgnoreCase(method);

        boolean protectedRequest =
                adminPage || adminApi
                || allGrievances || updateStatus;

        if (!protectedRequest) {
            return true;
        }

        HttpSession session = request.getSession(false);

        if (session == null
                || session.getAttribute("loggedInUserId") == null) {

            deny(request, response);
            return false;
        }

        Object role =
                session.getAttribute("loggedInUserRole");

        if (role == null
                || !"ADMIN".equalsIgnoreCase(role.toString().trim())) {

            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN,
                    "Administrator access required."
            );
            return false;
        }

        return true;
    }

    private void deny(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        String path = request.getRequestURI();

        if ("/admin.html".equals(path)) {
            response.sendRedirect(
                    request.getContextPath() + "/login.html"
            );
        } else {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Please log in to continue."
            );
        }
    }
}
