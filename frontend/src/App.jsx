import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';

// Import Pages
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import ForgotPasswordPage from './pages/ForgotPasswordPage';
import DashboardPage from './pages/DashboardPage';
import MenuPage from './pages/MenuPage';
import SettingsPage from './pages/SettingsPage';
import FarmPage from './pages/FarmPage';
import UserManagementPage from './pages/UserManagementPage';
import InventoryAndProductPage from './pages/InventoryAndProductPage';
import CustomerPage from './pages/CustomerPage';
import PosDraftOrderPage from './pages/PosDraftOrderPage';
import DraftLedgerPage from './pages/DraftLedgerPage';
import DebtAndFinancePage from './pages/DebtAndFinancePage';

// Import Layouts
import AdminLayout from './components/layouts/AdminLayout';

function App() {
  return (
    <BrowserRouter>
      <Routes>
        {/* Các tuyến đường không cần Layout (Public Routes) */}
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/forgot-password" element={<ForgotPasswordPage />} />

        {/* Các tuyến đường cần Layout Quản trị (Protected Routes) */}
        <Route path="/admin" element={<AdminLayout />}>
          {/* STT 15: Sổ chính (Main Ledger) */}
          <Route index element={<DashboardPage />} />

          {/* STT 12: Ghi nợ cho khách / POS tạo Draft Order */}
          <Route path="pos" element={<PosDraftOrderPage />} />

          {/* STT 13 & 14: Sổ nháp & Duyệt Commit vào Sổ chính */}
          <Route path="drafts" element={<DraftLedgerPage />} />

          {/* STT 16 & 17: Tính sổ (Quản lý Công nợ, Tuổi nợ & Báo cáo Tài chính) */}
          <Route path="debt" element={<DebtAndFinancePage />} />

          {/* STT 11: Hồ sơ Khách hàng & Hạn mức tín dụng theta */}
          <Route path="customers" element={<CustomerPage />} />

          {/* STT 7, 8, 9, 10: Sản phẩm, Bậc giá, Tồn kho theo Lô & Nhập kho NSX */}
          <Route path="inventory" element={<InventoryAndProductPage />} />
          
          {/* STT 18: Sơ đồ trực quan trang trại đàn heo (Drag & Drop Barn Visualizer) */}
          <Route path="farm" element={<FarmPage />} />

          {/* STT 4: Quản lý Người dùng & Phân quyền RBAC, SSoD */}
          <Route path="users" element={<UserManagementPage />} />
          <Route path="employees" element={<UserManagementPage />} />

          {/* Menu Phân hệ trung tâm */}
          <Route path="menu" element={<MenuPage />} />
          <Route path="overview" element={<MenuPage />} />

          {/* Cài đặt tài khoản & Hệ thống */}
          <Route path="settings" element={<SettingsPage />} />
        </Route>

        {/* Chuyển hướng mặc định về Login nếu vào đường dẫn không tồn tại */}
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;
