import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { KeyRound, Mail, ArrowLeft, Loader2, CheckCircle2 } from 'lucide-react';

const ForgotPasswordPage = () => {
  const [email, setEmail] = useState('');
  const [loading, setLoading] = useState(false);
  const [sentSuccess, setSentSuccess] = useState(false);
  const [error, setError] = useState('');
  const navigate = useNavigate();

  const handleSubmit = (e) => {
    e.preventDefault();
    if (!email.trim()) {
      setError('Vui lòng nhập địa chỉ email hoặc tên tài khoản');
      return;
    }
    setError('');
    setLoading(true);
    setTimeout(() => {
      setLoading(false);
      setSentSuccess(true);
    }, 1200);
  };

  return (
    <div className="min-h-screen bg-[#F7FAF8] flex items-center justify-center p-4 font-['Plus_Jakarta_Sans',sans-serif]">
      <div className="bg-white rounded-3xl border border-gray-100 shadow-xl max-w-md w-full p-8 md:p-10 relative">
        <div className="flex flex-col items-center text-center mb-6">
          <div className="w-14 h-14 rounded-2xl bg-[#EEF6F2] text-[#0B4E3A] flex items-center justify-center mb-4 shadow-xs">
            <KeyRound size={28} strokeWidth={2.2} />
          </div>
          <h1 className="text-2xl font-bold text-gray-900">Quên mật khẩu?</h1>
          <p className="text-xs sm:text-sm text-gray-500 mt-1.5 leading-relaxed">
            Nhập email gắn liền với tài khoản Pigit của bạn để nhận mã xác thực OTP khôi phục mật khẩu.
          </p>
        </div>

        {error && (
          <div className="mb-5 p-3 rounded-xl bg-rose-50 border border-rose-200 text-xs text-rose-700 font-medium">
            {error}
          </div>
        )}

        {sentSuccess ? (
          <div className="p-5 rounded-2xl bg-[#EEF6F2] border border-[#D9E9DF] text-center space-y-3">
            <div className="w-12 h-12 rounded-full bg-emerald-100 text-[#0B4E3A] flex items-center justify-center mx-auto">
              <CheckCircle2 size={24} />
            </div>
            <h3 className="text-sm font-bold text-gray-900">Đã gửi mã OTP thành công!</h3>
            <p className="text-xs text-gray-600">
              Vui lòng kiểm tra hộp thư đến của <span className="font-bold text-[#0B4E3A]">{email}</span> để nhận mã gồm 6 chữ số.
            </p>
            <div className="pt-2">
              <button
                onClick={() => setSentSuccess(false)}
                className="text-xs font-semibold text-[#0B4E3A] hover:underline"
              >
                Gửi lại mã khác
              </button>
            </div>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="space-y-5">
            <div>
              <label className="block text-xs font-semibold text-gray-700 uppercase tracking-wider mb-2">
                Email công vụ / Tên tài khoản
              </label>
              <div className="relative">
                <Mail className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" size={18} />
                <input
                  type="email"
                  value={email}
                  onChange={(e) => { setEmail(e.target.value); setError(''); }}
                  placeholder="admin@pigit.vn"
                  className="w-full pl-10 pr-4 py-3 rounded-xl border border-gray-200 text-sm focus:outline-none focus:border-[#0B4E3A] focus:ring-2 focus:ring-[#0B4E3A]/10 transition-all"
                />
              </div>
            </div>

            <button
              type="submit"
              disabled={loading}
              className="w-full py-3.5 rounded-xl bg-[#0B4E3A] hover:bg-[#18684F] text-white font-bold text-sm shadow-md shadow-[#0B4E3A]/20 transition-all flex items-center justify-center gap-2 cursor-pointer disabled:opacity-70"
            >
              {loading ? <Loader2 size={18} className="animate-spin" /> : 'Gửi mã xác thực OTP'}
            </button>
          </form>
        )}

        <div className="mt-8 pt-6 border-t border-gray-100 text-center">
          <Link to="/login" className="inline-flex items-center gap-2 text-xs font-bold text-[#0B4E3A] hover:text-[#18684F] transition-colors">
            <ArrowLeft size={15} /> Quay lại trang đăng nhập
          </Link>
        </div>
      </div>
    </div>
  );
};

export default ForgotPasswordPage;

