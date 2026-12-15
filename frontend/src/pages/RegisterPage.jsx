import React from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { ShieldCheck, ArrowRight } from 'lucide-react';
import LanguageSwitcher from '../components/LanguageSwitcher';

/**
 * Backend does not expose public self-registration.
 * Accounts are created by ADMIN via POST /api/users (User Management).
 */
const RegisterPage = () => {
    const { t } = useTranslation();

    return (
        <div className="min-h-screen w-full flex flex-col lg:flex-row bg-white font-['Montserrat'] relative">
            <LanguageSwitcher />

            <div className="hidden lg:flex w-full lg:w-1/2 flex-col items-center justify-center p-8 lg:p-12 relative min-h-screen">
                <img
                    className="w-full max-w-xl object-contain mb-8 z-10"
                    src="/Pigit_full.png"
                    alt="Illustration main"
                />
            </div>

            <div className="w-full lg:w-1/2 flex items-center justify-center p-4 lg:p-0 min-h-screen lg:min-h-0">
                <div className="w-full h-full min-h-[calc(100vh-2rem)] lg:min-h-screen bg-[#0F6447] rounded-[40px] lg:rounded-none lg:rounded-l-[150px] flex items-center justify-center p-6 lg:p-12">
                    <div className="w-full max-w-lg bg-white shadow-2xl rounded-[30px] lg:rounded-[50px] p-6 sm:p-8 lg:p-12 flex flex-col gap-6 relative z-20">
                        <div className="text-center flex flex-col gap-1 lg:gap-2">
                            <p className="text-sm sm:text-base lg:text-xl font-bold text-black">{t('register_subtitle')}</p>
                            <h1 className="text-4xl lg:text-[50px] font-bold text-black leading-tight">{t('register_title')}</h1>
                        </div>

                        <div className="rounded-3xl border-2 border-[#DFEDE4] bg-[#F7FBF8] p-5 space-y-3">
                            <div className="w-12 h-12 rounded-2xl bg-[#EEF8F2] border border-[#CDE7D7] flex items-center justify-center">
                                <ShieldCheck className="text-[#0B4E3A]" size={24} />
                            </div>
                            <h2 className="text-base font-extrabold text-gray-900">Tài khoản do quản trị viên cấp</h2>
                            <p className="text-xs text-gray-600 leading-relaxed">
                                Pigit không mở đăng ký công khai. Chủ đại lý (ADMIN) tạo tài khoản nhân viên / khách hàng
                                trong mục <strong>Quản lý tài khoản</strong>, rồi gửi số điện thoại và mật khẩu tạm thời cho bạn.
                            </p>
                            <ul className="text-xs text-gray-600 list-disc pl-4 space-y-1">
                                <li>Nhân viên: dùng SĐT đã được cấp để đăng nhập.</li>
                                <li>Khách hàng: đăng nhập để xem cổng tra cứu đơn hàng &amp; công nợ.</li>
                                <li>Quên mật khẩu: nhờ ADMIN đặt lại trong hệ thống.</li>
                            </ul>
                        </div>

                        <Link
                            to="/login"
                            className="w-full h-[50px] bg-[#589B3D] hover:bg-[#4d8635] text-white rounded-[20px] text-lg font-medium shadow-lg transition-colors flex items-center justify-center gap-2"
                        >
                            {t('log_in_link')}
                            <ArrowRight size={18} />
                        </Link>

                        <div className="flex justify-center text-xs sm:text-sm lg:text-base font-medium">
                            <div className="text-[#8D8D8D]">
                                {t('already_have_account')}{' '}
                                <Link to="/login" className="text-[#0E6347] font-bold hover:underline cursor-pointer">
                                    {t('log_in_link')}
                                </Link>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    );
};

export default RegisterPage;
