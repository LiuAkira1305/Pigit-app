import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';

import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import ForgotPasswordPage from './pages/ForgotPasswordPage';
import DashboardPage from './pages/DashboardPage';
import MenuPage from './pages/MenuPage';
import SettingsPage from './pages/SettingsPage';
import FarmPage from './pages/FarmPage';
import FarmOperationsPage from './pages/FarmOperationsPage';
import LogisticsDeliveryPage from './pages/LogisticsDeliveryPage';
import UserManagementPage from './pages/UserManagementPage';
import InventoryAndProductPage from './pages/InventoryAndProductPage';
import CustomerPage from './pages/CustomerPage';
import PosDraftOrderPage from './pages/PosDraftOrderPage';
import DraftLedgerPage from './pages/DraftLedgerPage';
import DebtAndFinancePage from './pages/DebtAndFinancePage';
import HrAndPayrollPage from './pages/HrAndPayrollPage';
import CustomerPortalPage from './pages/CustomerPortalPage';

import AdminLayout from './components/layouts/AdminLayout';
import ProtectedRoute from './components/common/ProtectedRoute';

function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/forgot-password" element={<ForgotPasswordPage />} />

        <Route
          path="/admin"
          element={
            <ProtectedRoute>
              <AdminLayout />
            </ProtectedRoute>
          }
        >
          <Route
            index
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'SENIOR_STAFF', 'COMPANY_STAFF']}>
                <DashboardPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="pos"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'SENIOR_STAFF', 'COMPANY_STAFF']}>
                <PosDraftOrderPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="drafts"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'SENIOR_STAFF', 'COMPANY_STAFF']}>
                <DraftLedgerPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="debt"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'SENIOR_STAFF']}>
                <DebtAndFinancePage />
              </ProtectedRoute>
            }
          />
          <Route
            path="customers"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'SENIOR_STAFF', 'COMPANY_STAFF']}>
                <CustomerPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="inventory"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'SENIOR_STAFF', 'COMPANY_STAFF', 'FARM_STAFF']}>
                <InventoryAndProductPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="farm"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'SENIOR_STAFF', 'FARM_STAFF']}>
                <FarmPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="farm-ops"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'SENIOR_STAFF', 'FARM_STAFF']}>
                <FarmOperationsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="delivery"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'SENIOR_STAFF', 'SHIPPER']}>
                <LogisticsDeliveryPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="hr"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'SENIOR_STAFF', 'COMPANY_STAFF', 'FARM_STAFF', 'SHIPPER']}>
                <HrAndPayrollPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="portal"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'CUSTOMER']}>
                <CustomerPortalPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="users"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <UserManagementPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="employees"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <UserManagementPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="menu"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'SENIOR_STAFF']}>
                <MenuPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="overview"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'SENIOR_STAFF']}>
                <MenuPage />
              </ProtectedRoute>
            }
          />
          <Route path="settings" element={<SettingsPage />} />
        </Route>

        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;
