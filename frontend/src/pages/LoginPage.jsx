import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { Loader2, AlertCircle, ShieldCheck, KeyRound, Copy, CheckCheck } from 'lucide-react';
import LanguageSwitcher from '../components/LanguageSwitcher';
import { apiFetch, setAuthSession } from '../services/api';

const QUICK_ACCOUNTS = [
    { label: 'Chủ đại lý', phone: '0905214387', pass: 'admin123' },
    { label: 'NV Cao cấp', phone: '0912345678', pass: '123456' },
    { label: 'NV Cửa hàng', phone: '0935112890', pass: '123456' },
    { label: 'NV Trại heo', phone: '0987654321', pass: '123456' },
    { label: 'Tài xế giao', phone: '0933445566', pass: '123456' },
    { label: 'Khách hàng', phone: '0905888111', pass: '123456' },
];

const LoginPage = () => {
    const [identifier, setIdentifier] = useState('0905214387');
    const [password, setPassword] = useState('admin123');
    const [showPassword, setShowPassword] = useState(false);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState('');
    const [mfa, setMfa] = useState(null); // { mfaToken, setupRequired, otpAuthUri, manualSecret, message }
    const [otpCode, setOtpCode] = useState('');
    const [copiedSecret, setCopiedSecret] = useState(false);
    const { t } = useTranslation();
    const navigate = useNavigate();

    const completeLogin = (res) => {
        setAuthSession(res.token, res.user, res.expiresInSeconds);
        navigate(res.user?.defaultRoute || '/admin', { replace: true });
    };

    const doLogin = async (idValue, passValue) => {
        setError('');
        setLoading(true);
        try {
            const res = await apiFetch('/auth/login', {
                method: 'POST',
                body: JSON.stringify({ identifier: idValue, password: passValue })
            });
            if (res.mfaRequired) {
                setMfa({
                    mfaToken: res.mfaToken,
                    setupRequired: Boolean(res.mfaSetupRequired),
                    otpAuthUri: res.otpAuthUri || '',
                    manualSecret: res.manualSecret || '',
                    message: res.message || 'Nhập mã OTP từ ứng dụng xác thực.'
                });
                setOtpCode('');
                return;
            }
            if (!res.token || !res.user) {
                throw new Error(res.message || 'Đăng nhập không trả về phiên làm việc.');
            }
            completeLogin(res);
        } catch (err) {
            setError(err.message || 'Không thể kết nối máy chủ đăng nhập.');
        } finally {
            setLoading(false);
        }
    };

    const doVerifyMfa = async (e) => {
        e.preventDefault();
        if (!mfa?.mfaToken) return;
        const code = otpCode.replace(/\D/g, '').slice(0, 6);
        if (code.length !== 6) {
            setError('Mã OTP phải gồm đúng 6 chữ số.');
            return;
        }
        setError('');
        setLoading(true);
        try {
            const res = await apiFetch('/auth/mfa/verify', {
                method: 'POST',
                body: JSON.stringify({ mfaToken: mfa.mfaToken, code })
            });
            if (!res.token || !res.user) {
                throw new Error(res.message || 'Xác thực MFA thất bại.');
            }
            setMfa(null);
            completeLogin(res);
        } catch (err) {
            setError(err.message || 'Mã OTP không hợp lệ.');
        } finally {
            setLoading(false);
        }
    };

    const handleLogin = (e) => {
        e.preventDefault();
        doLogin(identifier, password);
    };

    const copySecret = async () => {
        if (!mfa?.manualSecret) return;
        try {
            await navigator.clipboard.writeText(mfa.manualSecret);
            setCopiedSecret(true);
            setTimeout(() => setCopiedSecret(false), 2000);
        } catch {
            setError('Không sao chép được mã bí mật.');
        }
    };

    const qrSrc = mfa?.otpAuthUri
        ? `https://api.qrserver.com/v1/create-qr-code/?size=180x180&data=${encodeURIComponent(mfa.otpAuthUri)}`
        : '';

    return (
        <div className="min-h-screen w-full flex flex-col lg:flex-row bg-white font-['Montserrat'] relative">
            <LanguageSwitcher />

            <div className="hidden lg:flex w-full lg:w-1/2 flex-col items-center justify-center p-8 lg:p-12 relative min-h-screen">
                <img
                    className="w-full max-w-xl object-contain mb-8 z-10"
                    src="/Pigit_full.png"
                    alt="Pigit"
                />
            </div>

            <div className="w-full lg:w-1/2 flex items-center justify-center p-4 lg:p-0 min-h-screen lg:min-h-0">
                <div className="w-full h-full min-h-[calc(100vh-2rem)] lg:min-h-screen bg-[#0F6447] rounded-[40px] lg:rounded-none lg:rounded-l-[150px] flex flex-col items-center justify-center p-6 lg:p-12">
                    <img
                        src="/Pigit_text_white.png"
                        alt="Pigit Logo"
                        className="block lg:hidden w-48 sm:w-64 object-contain mb-8"
                    />
                    <div className="w-full max-w-lg bg-white shadow-2xl rounded-[30px] lg:rounded-[50px] p-6 sm:p-8 lg:p-10 flex flex-col gap-5 relative z-20">
                        <div className="text-center flex flex-col gap-1">
                            <p className="text-sm sm:text-base font-bold text-[#0F6447]">
                                {mfa ? 'Xác thực 2 lớp' : t('login_subtitle')}
                            </p>
                            <h1 className="heading-friendly text-3xl lg:text-[46px] font-extrabold text-gray-900 leading-tight">
                                {mfa ? (mfa.setupRequired ? 'Kích hoạt MFA' : 'Nhập mã OTP') : t('login_title')}
                            </h1>
                        </div>

                        {error && (
                            <div className="p-3.5 rounded-2xl bg-rose-50 border border-rose-200 text-rose-700 text-xs font-bold flex items-center gap-2">
                                <AlertCircle size={16} className="shrink-0" />
                                <span>{error}</span>
                            </div>
                        )}

                        {mfa ? (
                            <form className="flex flex-col gap-4 w-full" onSubmit={doVerifyMfa}>
                                <p className="text-xs text-gray-600 leading-relaxed">{mfa.message}</p>

                                {mfa.setupRequired && (
                                    <div className="rounded-2xl border-2 border-[#DFEDE4] bg-[#F7FBF8] p-4 flex flex-col items-center gap-3">
                                        {qrSrc && (
                                            <img
                                                src={qrSrc}
                                                alt="QR MFA"
                                                className="w-[180px] h-[180px] rounded-xl border border-[#CDE7D7] bg-white"
                                            />
                                        )}
                                        <p className="text-[11px] text-gray-600 text-center">
                                            Quét QR bằng Google Authenticator / Authy, hoặc nhập mã thủ công bên dưới.
                                        </p>
                                        {mfa.manualSecret && (
                                            <div className="w-full flex items-center gap-2">
                                                <code className="flex-1 text-[11px] font-bold tracking-wider bg-white border border-gray-200 rounded-xl px-3 py-2 break-all">
                                                    {mfa.manualSecret}
                                                </code>
                                                <button
                                                    type="button"
                                                    onClick={copySecret}
                                                    className="shrink-0 p-2 rounded-xl border border-gray-200 hover:bg-gray-50 cursor-pointer"
                                                    title="Sao chép"
                                                >
                                                    {copiedSecret ? <CheckCheck size={16} className="text-emerald-600" /> : <Copy size={16} />}
                                                </button>
                                            </div>
                                        )}
                                    </div>
                                )}

                                <div className="flex flex-col gap-1">
                                    <label className="text-sm font-bold text-gray-800">Mã OTP 6 số</label>
                                    <div className="relative w-full">
                                        <KeyRound size={16} className="absolute left-4 top-1/2 -translate-y-1/2 text-gray-400" />
                                        <input
                                            type="text"
                                            inputMode="numeric"
                                            autoComplete="one-time-code"
                                            required
                                            maxLength={6}
                                            placeholder="000000"
                                            value={otpCode}
                                            onChange={(e) => setOtpCode(e.target.value.replace(/\D/g, '').slice(0, 6))}
                                            className="w-full h-[48px] rounded-2xl border-2 border-gray-200 pl-10 pr-4 text-sm tracking-[0.35em] font-extrabold text-center text-gray-800 outline-none focus:border-[#16A34A] transition-all"
                                        />
                                    </div>
                                </div>

                                <button
                                    type="submit"
                                    disabled={loading || otpCode.length !== 6}
                                    className="btn-duo-leaf w-full h-[50px] text-base mt-1 disabled:opacity-70"
                                >
                                    {loading ? <Loader2 size={20} className="animate-spin" /> : 'Xác nhận & đăng nhập'}
                                </button>

                                <button
                                    type="button"
                                    disabled={loading}
                                    onClick={() => { setMfa(null); setOtpCode(''); setError(''); }}
                                    className="text-xs font-bold text-[#0E6347] hover:underline cursor-pointer"
                                >
                                    Quay lại đăng nhập
                                </button>
                            </form>
                        ) : (
                            <>
                                <form className="flex flex-col gap-4 w-full" onSubmit={handleLogin}>
                                    <div className="flex flex-col gap-1">
                                        <label className="text-sm font-bold text-gray-800">Số điện thoại hoặc Email</label>
                                        <input
                                            type="text"
                                            required
                                            placeholder="0905214387 hoặc admin@pigit.vn"
                                            value={identifier}
                                            onChange={(e) => setIdentifier(e.target.value)}
                                            className="w-full h-[48px] rounded-2xl border-2 border-gray-200 px-4 text-sm text-gray-800 outline-none focus:border-[#16A34A] transition-all"
                                        />
                                    </div>

                                    <div className="flex flex-col gap-1">
                                        <label className="text-sm font-bold text-gray-800">{t('password_label')}</label>
                                        <div className="relative w-full">
                                            <input
                                                type={showPassword ? 'text' : 'password'}
                                                required
                                                placeholder={t('password_placeholder')}
                                                value={password}
                                                onChange={(e) => setPassword(e.target.value)}
                                                className="w-full h-[48px] rounded-2xl border-2 border-gray-200 px-4 pr-12 text-sm text-gray-800 outline-none focus:border-[#16A34A] transition-all"
                                            />
                                            <button
                                                type="button"
                                                onClick={() => setShowPassword(!showPassword)}
                                                className="absolute right-4 top-1/2 -translate-y-1/2 text-gray-500 hover:text-gray-700 focus:outline-none cursor-pointer"
                                            >
                                                {showPassword ? 'Ẩn' : 'Hiện'}
                                            </button>
                                        </div>
                                    </div>

                                    <div className="flex flex-row justify-between items-center text-xs sm:text-sm font-medium">
                                        <div className="text-gray-500">
                                            {t('no_account')} <Link to="/register" className="text-[#0E6347] font-bold hover:underline cursor-pointer">{t('sign_up_link')}</Link>
                                        </div>
                                        <Link to="/forgot-password" className="text-[#0E6347] font-bold hover:underline cursor-pointer">{t('forgot_password')}</Link>
                                    </div>

                                    <button
                                        type="submit"
                                        disabled={loading}
                                        className="btn-duo-leaf w-full h-[50px] text-base mt-1 disabled:opacity-70"
                                    >
                                        {loading ? <Loader2 size={20} className="animate-spin" /> : t('login_btn')}
                                    </button>
                                </form>

                                <div className="pt-3 border-t border-gray-100">
                                    <div className="flex items-center gap-1.5 text-[11px] font-bold text-gray-500 mb-2">
                                        <ShieldCheck size={14} className="text-[#16A34A]" />
                                        <span>Chọn nhanh tài khoản kiểm thử phân quyền (6 vai trò):</span>
                                    </div>
                                    <div className="grid grid-cols-3 gap-1.5">
                                        {QUICK_ACCOUNTS.map((acc) => (
                                            <button
                                                key={acc.phone}
                                                type="button"
                                                onClick={() => {
                                                    setIdentifier(acc.phone);
                                                    setPassword(acc.pass);
                                                }}
                                                className={`px-2 py-1.5 rounded-xl text-[11px] font-bold border transition-all cursor-pointer ${
                                                    identifier === acc.phone
                                                        ? 'bg-[#EEF8F2] border-[#16A34A] text-[#0B4E3A]'
                                                        : 'bg-gray-50 border-gray-200 text-gray-600 hover:bg-gray-100'
                                                }`}
                                            >
                                                {acc.label}
                                            </button>
                                        ))}
                                    </div>
                                </div>
                            </>
                        )}
                    </div>
                </div>
            </div>
        </div>
    );
};

export default LoginPage;
