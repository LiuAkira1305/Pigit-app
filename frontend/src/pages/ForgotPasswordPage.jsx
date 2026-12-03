import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { Mail, ArrowLeft, Loader2 } from 'lucide-react';
import AnimatedIcon from '../components/common/AnimatedIcon';

const ForgotPasswordPage = () => {
  const [email, setEmail] = useState('');
  const [loading, setLoading] = useState(false);
  const [sentSuccess, setSentSuccess] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = (e) => {
    e.preventDefault();
    if (!email.trim()) {
      setError('Vui lòng nhập email hoặc tên đăng nhập của bạn');
      return;
    }
    setError('');
    setLoading(true);
    setTimeout(() => {
      setLoading(false);
      setSentSuccess(true);
    }, 900);
  };

  return (
    <div className="min-h-screen bg-[#F4FAF6] flex items-center justify-center p-4 font-sans">
      <div className="card-friendly max-w-md w-full p-8 md:p-10 relative animate-pop">
        <div className="flex flex-col items-center text-center mb-6">
          <div className="w-16 h-16 rounded-3xl bg-[#EEF8F2] border-2 border-[#CDE7D7] flex items-center justify-center mb-4 animate-float">
            <AnimatedIcon name="sparkles" size={36} />
          </div>
          <h1 className="heading-friendly text-2xl font-extrabold text-gray-900">Quên mật khẩu?</h1>
          <p className="text-xs sm:text-sm text-gray-500 mt-1.5 leading-relaxed">
            Nhập địa chỉ email đăng nhập của bạn để nhận mã xác nhận khôi phục mật khẩu nhé.
          </p>
        </div>

        {error && (
          <div className="mb-5 p-3 rounded-2xl bg-rose-50 border border-rose-200 text-xs text-rose-700 font-bold">
            {error}
          </div>
        )}

        {sentSuccess ? (
          <div className="p-5 rounded-3xl bg-[#EEF8F2] border-2 border-[#CDE7D7] text-center space-y-3">
            <div className="flex justify-center">
              <AnimatedIcon name="check" size={36} />
            </div>
            <h3 className="heading-friendly text-base font-extrabold text-gray-900">Đã gửi mã khôi phục!</h3>
            <p className="text-xs text-gray-600 leading-relaxed">
              Vui lòng kiểm tra hộp thư của <span className="font-bold text-[#0B4E3A]">{email}</span> để lấy mã gồm 6 chữ số.
            </p>
            <div className="pt-1">
              <button
                onClick={() => setSentSuccess(false)}
                className="text-xs font-bold text-[#15803D] hover:underline cursor-pointer"
              >
                Nhập lại địa chỉ email khác
              </button>
            </div>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="space-y-5">
            <div>
              <label className="block text-xs font-bold text-gray-700 mb-2">
                Email hoặc tên đăng nhập
              </label>
              <div className="relative">
                <Mail className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" size={18} />
                <input
                  type="text"
                  value={email}
                  onChange={(e) => { setEmail(e.target.value); setError(''); }}
                  placeholder="Ví dụ: admin@pigit.vn"
                  className="w-full pl-10 pr-4 py-3 rounded-2xl border-2 border-gray-200 text-sm focus:outline-none focus:border-[#22C55E] transition-all"
                />
              </div>
            </div>

            <button
              type="submit"
              disabled={loading}
              className="btn-duo-leaf w-full py-3.5 text-sm disabled:opacity-70"
            >
              {loading ? <Loader2 size={18} className="animate-spin" /> : 'Gửi mã khôi phục'}
            </button>
          </form>
        )}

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
