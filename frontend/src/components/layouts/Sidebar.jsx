import React from 'react';
import { Link, useLocation } from 'react-router-dom';
import { LayoutDashboard, Tractor, Warehouse, Truck, Users, LogOut } from 'lucide-react';

const Sidebar = () => {
    const location = useLocation();

    const menuItems = [
        { name: 'Tổng quan', path: '/admin/menu', icon: <LayoutDashboard size={20} /> },
        { name: 'Sổ sách & Kho', path: '/admin', icon: <Warehouse size={20} /> },
        { name: 'Trang trại', path: '/admin/farm', icon: <Tractor size={20} /> },
        { name: 'Giao hàng', path: '/admin/delivery', icon: <Truck size={20} /> },
        { name: 'Nhân sự', path: '/admin/hr', icon: <Users size={20} /> },
    ];

    return (
        <aside className="w-64 bg-[#0B4E3A] text-white hidden md:flex flex-col h-full font-sans">
            <div className="h-16 flex items-center justify-center border-b border-white/15">
                <Link to="/admin/menu">
                    <img src="/Pigit_text_white.png" alt="Pigit" className="h-8 object-contain hover:opacity-85 transition-opacity" />
                </Link>
            </div>

            <nav className="flex-1 py-6 px-4 flex flex-col gap-2">
                {menuItems.map((item) => (
                    <Link
                        key={item.name}
                        to={item.path}
                        className={`flex items-center gap-3 px-4 py-3 rounded-2xl transition-colors ${
                            location.pathname === item.path
                                ? 'bg-[#22C55E] text-white font-bold shadow-[0_3px_0_0_#15803D]'
                                : 'hover:bg-white/10 font-medium'
                        }`}
                    >
                        {item.icon}
                        <span>{item.name}</span>
                    </Link>
                ))}
            </nav>

            <div className="p-4 border-t border-white/15">
                <Link
                    to="/login"
                    onClick={() => localStorage.removeItem('currentUser')}
                    className="flex items-center justify-center gap-3 px-4 py-3 bg-white/10 hover:bg-rose-500/20 text-rose-200 border border-white/10 rounded-2xl transition-all font-bold"
                >
                    <LogOut size={20} />
                    <span>Đăng xuất</span>
                </Link>
            </div>
        </aside>
    );
};

export default Sidebar;
