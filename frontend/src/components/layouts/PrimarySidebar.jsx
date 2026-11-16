import React from 'react';
import { Link, useLocation } from 'react-router-dom';
import { LayoutGrid, BookOpen, Warehouse, Users, Truck, Settings, LogOut } from 'lucide-react';

const PrimarySidebar = () => {
    const location = useLocation();

    const isMenuPage = location.pathname === '/admin/menu' || location.pathname === '/admin/overview';
    const isLedgerPage = location.pathname === '/admin';
    const isFarmPage = location.pathname === '/admin/farm';
    const isUserPage = location.pathname === '/admin/employees' || location.pathname === '/admin/users';
    const isSettingsPage = location.pathname === '/admin/settings';

    const mainNav = [
        { name: 'Menu', path: '/admin/menu', icon: LayoutGrid, active: isMenuPage },
        { name: 'Sổ sách', path: '/admin', icon: BookOpen, active: isLedgerPage },
        { name: 'Trang trại', path: '/admin/farm', icon: Warehouse, active: isFarmPage },
        { name: 'Nhân sự', path: '/admin/users', icon: Users, active: isUserPage },
        { name: 'Vận chuyển', path: '/admin/delivery', icon: Truck },
    ];

    return (
        <aside className="w-[78px] bg-[#0B4E3A] flex flex-col items-center py-4 justify-between h-full shrink-0 select-none z-20">
            {/* Top Logo - Pigit_text_white.png - Clicking returns to Menu */}
            <div className="flex flex-col items-center gap-5 w-full">
                <Link 
                    to="/admin/menu" 
                    title="Về Menu phân hệ chính" 
                    className="group flex flex-col items-center cursor-pointer"
                >
                    <div className="w-[66px] h-[34px] px-1.5 py-1 rounded-xl bg-white/10 hover:bg-white/20 group-hover:scale-105 flex items-center justify-center transition-all border border-white/15 shadow-xs">
                        <img 
                            src="/Pigit_text_white.png" 
                            alt="Pigit Logo" 
                            className="w-full h-full object-contain filter drop-shadow-xs"
                            onError={(e) => {
                                e.target.style.display = 'none';
                                if (e.target.nextSibling) e.target.nextSibling.style.display = 'block';
                            }}
                        />
                        <span className="hidden text-white font-bold text-xs">PIGIT</span>
                    </div>
                </Link>

                {/* Primary Nav Items */}
                <nav className="flex flex-col items-center gap-2.5 w-full px-2">
                    {mainNav.map((item) => {
                        const Icon = item.icon;
                        const isActive = item.active;
                        return (
                            <Link
                                key={item.name}
                                to={item.path}
                                className={`w-full py-2.5 px-1 rounded-2xl flex flex-col items-center justify-center gap-1 transition-all ${
                                    isActive
                                        ? 'bg-[#18684F] text-white shadow-sm font-semibold'
                                        : 'text-emerald-100/70 hover:text-white hover:bg-white/10'
                                }`}
                                title={item.name}
                            >
                                <Icon size={20} strokeWidth={isActive ? 2.3 : 1.8} />
                                <span className="text-[11px] leading-tight text-center tracking-tight">{item.name}</span>
                            </Link>
                        );
                    })}
                </nav>
            </div>

            {/* Bottom Actions: Settings & Logout */}
            <div className="flex flex-col items-center gap-2 w-full px-2">
                <Link
                    to="/admin/settings"
                    className={`w-full py-2 px-1 rounded-xl flex flex-col items-center justify-center gap-1 transition-all ${
                        isSettingsPage
                            ? 'bg-[#18684F] text-white shadow-sm font-semibold'
                            : 'text-emerald-100/70 hover:text-white hover:bg-white/10'
                    }`}
                    title="Cài đặt tài khoản"
                >
                    <Settings size={19} strokeWidth={isSettingsPage ? 2.3 : 1.8} />
                    <span className="text-[10px]">Cài đặt</span>
                </Link>

                <Link
                    to="/login"
                    onClick={() => localStorage.removeItem('currentUser')}
                    className="w-full py-2 px-1 rounded-xl flex flex-col items-center justify-center gap-1 text-emerald-100/70 hover:text-rose-300 hover:bg-rose-500/10 transition-colors"
                    title="Thoát"
                >
                    <LogOut size={19} strokeWidth={1.8} />
                    <span className="text-[10px]">Thoát</span>
                </Link>
            </div>
        </aside>
    );
};

export default PrimarySidebar;
