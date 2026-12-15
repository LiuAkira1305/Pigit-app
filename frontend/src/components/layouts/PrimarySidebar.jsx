import React from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { LayoutGrid, BookOpen, Warehouse, Users, Truck, Settings, LogOut, HeartHandshake } from 'lucide-react';
import { apiFetch, clearAuthSession, getCurrentUser, canAccessPath } from '../../services/api';

const PrimarySidebar = () => {
    const location = useLocation();
    const navigate = useNavigate();
    const p = location.pathname;
    const user = getCurrentUser();
    const role = user?.roleCode || '';

    const isMenuPage = p === '/admin/menu' || p === '/admin/overview';
    const isFarmPage = p.startsWith('/admin/farm');
    const isUserPage = p === '/admin/employees' || p === '/admin/users' || p === '/admin/hr';
    const isDeliveryPage = p === '/admin/delivery';
    const isPortalPage = p === '/admin/portal';
    const isSettingsPage = p === '/admin/settings';
    const isLedgerPage = !isMenuPage && !isFarmPage && !isUserPage && !isDeliveryPage && !isPortalPage && !isSettingsPage;

    // Sổ chính (/admin) chỉ ADMIN; nhân viên vào module sổ sách qua POS / nháp
    const ledgerHome = canAccessPath(role, '/admin') ? '/admin' : '/admin/pos';

    const allNav = [
        { name: 'Tổng quan', path: '/admin/menu', icon: LayoutGrid, active: isMenuPage },
        { name: 'Sổ sách', path: ledgerHome, icon: BookOpen, active: isLedgerPage },
        { name: 'Trang trại', path: '/admin/farm', icon: Warehouse, active: isFarmPage },
        { name: 'Nhân sự', path: '/admin/hr', icon: Users, active: isUserPage },
        { name: 'Giao hàng', path: '/admin/delivery', icon: Truck, active: isDeliveryPage },
        { name: 'Cổng KH', path: '/admin/portal', icon: HeartHandshake, active: isPortalPage },
    ];

    const mainNav = allNav.filter((item) => {
        if (item.name === 'Sổ sách') {
            return canAccessPath(role, '/admin') || canAccessPath(role, '/admin/pos') || canAccessPath(role, '/admin/drafts');
        }
        return canAccessPath(role, item.path);
    });

    const handleLogout = async () => {
        try {
            await apiFetch('/auth/logout', { method: 'POST' });
        } catch {
            // ignore network error on logout
        }
        clearAuthSession();
        navigate('/login', { replace: true });
    };

    return (
        <aside className="w-[74px] sm:w-[82px] bg-[#0B4E3A] flex flex-col items-center py-4 justify-between h-full shrink-0 select-none z-20">
            <div className="flex flex-col items-center gap-5 w-full">
                <Link
                    to={user?.defaultRoute || '/admin'}
                    title="Về trang chính của bạn"
                    className="group flex flex-col items-center cursor-pointer"
                >
                    <div className="w-12 h-12 rounded-2xl bg-white/15 hover:bg-white/25 group-hover:scale-105 flex items-center justify-center transition-all border border-white/20 shadow-sm p-1.5">
                        <img
                            src="/Pigit_image.png"
                            alt="Pigit"
                            className="w-full h-full object-contain drop-shadow-sm"
                        />
                    </div>
                </Link>

                <nav aria-label="Điều hướng chính" className="flex flex-col items-center gap-2 w-full px-2">
                    {mainNav.map((item) => {
                        const Icon = item.icon;
                        const isActive = item.active;
                        return (
                            <Link
                                key={item.name}
                                to={item.path}
                                className={`w-full py-2.5 px-1 rounded-2xl flex flex-col items-center justify-center gap-1 transition-all ${
                                    isActive
                                        ? 'bg-[#22C55E] text-white shadow-[0_3px_0_0_#15803D] font-bold'
                                        : 'text-emerald-100/80 hover:text-white hover:bg-white/10 font-medium'
                                }`}
                                title={item.name}
                            >
                                <Icon size={20} strokeWidth={isActive ? 2.4 : 1.9} />
                                <span className="text-[11px] leading-tight text-center tracking-tight">{item.name}</span>
                            </Link>
                        );
                    })}
                </nav>
            </div>

            <div className="flex flex-col items-center gap-2 w-full px-2">
                <Link
                    to="/admin/settings"
                    className={`w-full py-2 px-1 rounded-2xl flex flex-col items-center justify-center gap-1 transition-all ${
                        isSettingsPage
                            ? 'bg-[#22C55E] text-white shadow-[0_3px_0_0_#15803D] font-bold'
                            : 'text-emerald-100/80 hover:text-white hover:bg-white/10'
                    }`}
                    title="Cài đặt tài khoản"
                >
                    <Settings size={19} strokeWidth={isSettingsPage ? 2.3 : 1.8} />
                    <span className="text-[10px]">Cài đặt</span>
                </Link>

                <button
                    type="button"
                    onClick={handleLogout}
                    className="w-full py-2 px-1 rounded-2xl flex flex-col items-center justify-center gap-1 text-emerald-100/80 hover:text-rose-200 hover:bg-rose-500/15 transition-colors cursor-pointer"
                    title="Đăng xuất"
                >
                    <LogOut size={19} strokeWidth={1.8} />
                    <span className="text-[10px]">Thoát</span>
                </button>
            </div>
        </aside>
    );
};

export default PrimarySidebar;
