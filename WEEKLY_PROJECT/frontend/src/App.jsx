import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from '@/context/AuthContext';
import { ThemeProvider } from '@/context/ThemeContext';
import { ProtectedRoute } from '@/routes/ProtectedRoute';
import { AppLayout } from '@/layouts/AppLayout';
import { LoginPage } from '@/pages/auth/LoginPage';
import { RegisterPage } from '@/pages/auth/RegisterPage';
import { ForgotPasswordPage } from '@/pages/auth/ForgotPasswordPage';
import { ResetPasswordPage } from '@/pages/auth/ResetPasswordPage';
import { AccessDeniedPage } from '@/pages/auth/AccessDeniedPage';
import { DashboardPage } from '@/pages/dashboard/DashboardPage';
import { RequestListPage } from '@/pages/requests/RequestListPage';
import { CreateRequestPage } from '@/pages/requests/CreateRequestPage';
import { RequestDetailPage } from '@/pages/requests/RequestDetailPage';
import { UsersPage } from '@/pages/admin/UsersPage';
import { CategoriesPage } from '@/pages/admin/CategoriesPage';
import { ReportsPage } from '@/pages/admin/ReportsPage';
import { AuditLogsPage } from '@/pages/admin/AuditLogsPage';

export default function App() {
  return (
    <ThemeProvider>
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            {/* Public Auth Routes */}
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/forgot-password" element={<ForgotPasswordPage />} />
            <Route path="/reset-password" element={<ResetPasswordPage />} />
            <Route path="/access-denied" element={<AccessDeniedPage />} />

            {/* Authenticated Application Routes */}
            <Route element={<ProtectedRoute />}>
              <Route element={<AppLayout />}>
                <Route path="/dashboard" element={<DashboardPage />} />
                <Route path="/requests" element={<RequestListPage />} />
                <Route path="/requests/:id" element={<RequestDetailPage />} />

                <Route element={<ProtectedRoute allowedRoles={['ADMIN', 'CUSTOMER']} />}>
                  <Route path="/requests/new" element={<CreateRequestPage />} />
                </Route>

                <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
                  <Route path="/admin/users" element={<UsersPage />} />
                  <Route path="/admin/categories" element={<CategoriesPage />} />
                  <Route path="/admin/reports" element={<ReportsPage />} />
                  <Route path="/admin/audit-logs" element={<AuditLogsPage />} />
                </Route>
              </Route>
            </Route>

            <Route path="*" element={<Navigate to="/dashboard" replace />} />
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </ThemeProvider>
  );
}
