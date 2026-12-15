import React from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, ShieldAlert } from 'lucide-react';
import AnimatedIcon from '../components/common/AnimatedIcon';

/**
 * Backend has no public forgot-password API.
 * Password reset is ADMIN-only: POST /api/users/{id}/reset-password
 * Authenticated users can change password via PUT /api/auth/password.
 */
const ForgotPasswordPage = () => {
  return (
    <div className="min-h-screen bg-[#F4FAF6] flex items-center justify-center p-4 font-sans">
      <div className="card-friendly max-w-md w-full p-8 md:p-10 relative animate-pop">
        <div className="flex flex-col items-center text-center mb-6">
          <div className="w-16 h-16 rounded-3xl bg-[#EEF8F2] border-2 border-[#CDE7D7] flex items-center justify-center mb-4 animate-float">
            <AnimatedIcon name="sparkles" size={36} />
          </div>
          <h1 className="heading-friendly text-2xl font-extrabold text-gray-900">Quên mật khẩu?</h1>
          <p className="text-xs sm:text-sm text-gray-500 mt-1.5 leading-relaxed">
            Hệ thống chưa hỗ trợ tự khôi phục mật khẩu qua email. Việc đặt lại do quản trị viên thực hiện.
          </p>
        </div>

        <div className="p-5 rounded-3xl bg-amber-50 border-2 border-amber-200 text-left space-y-3">
          <div className="flex items-start gap-2">
            <ShieldAlert size={18} className="text-amber-700 shrink-0 mt-0.5" />
            <div className="space-y-2">
              <h3 className="heading-friendly text-sm font-extrabold text-gray-900">Cách lấy lại quyền đăng nhập</h3>
              <ol className="text-xs text-gray-700 leading-relaxed list-decimal pl-4 space-y-1.5">
                <li>Liên hệ Chủ đại lý / ADMIN của cửa hàng Pigit.</li>
                <li>ADMIN mở <strong>Quản lý tài khoản</strong> và chọn <strong>Đặt lại mật khẩu</strong> cho bạn.</li>
                <li>Đăng nhập bằng mật khẩu tạm thời, rồi đổi mật khẩu trong <strong>Cài đặt</strong>.</li>
              </ol>
            </div>
          </div>
        </div>

        <div className="mt-8 pt-6 border-t border-gray-100 text-center">
          <Link to="/login" className="inline-flex items-center gap-2 text-xs font-extrabold text-[#0B4E3A] hover:text-[#15803D] transition-colors">
            <ArrowLeft size={15} /> Quay lại trang đăng nhập
          </Link>
        </div>
      </div>
    </div>
  );
};

export default ForgotPasswordPage;
