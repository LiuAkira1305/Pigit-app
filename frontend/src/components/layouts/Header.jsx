import React, { useEffect, useState } from 'react';
import { useLocation, Link } from 'react-router-dom';
import { Search, Calendar, Bell } from 'lucide-react';

const Header = ({ searchQuery, onSearchChange }) => {
    const location = useLocation();
    const path = location.pathname;

    const getRouteMeta = () => {
        if (path === '/admin/pos') {
            return {
                group: 'Sổ sách TĂCN',
                sub: 'Ghi nợ cho khách (POS)',
                title: 'Tạo Đơn Hàng Nháp & Kiểm Tra Hạn Mức θ',
                placeholder: 'Tìm khách hàng, mã cám CP, Cargill...'
            };
        }
        if (path === '/admin/drafts') {
            return {
                group: 'Sổ sách TĂCN',
                sub: 'Sổ nháp & Duyệt Commit',
                title: 'Thẩm Định Sổ Nháp (Draft Ledger Review)',
                placeholder: 'Tìm mã nháp DN-xxxx, tên khách hàng...'
            };
        }
        if (path === '/admin/debt') {
            return {
                group: 'Sổ sách TĂCN',
                sub: 'Tính sổ & Báo cáo',
                title: 'Quản Lý Tuổi Nợ & Báo Cáo Tài Chính',
                placeholder: 'Tìm khách nợ quá hạn, mã đàn heo...'
            };
        }
        if (path === '/admin/customers') {
            return {
                group: 'Sổ sách TĂCN',
                sub: 'Khách hàng',
                title: 'Hồ Sơ Khách Hàng & Trần Tín Dụng (θ)',
                placeholder: 'Tìm tên đại lý, SĐT, địa chỉ thôn xã...'
            };
        }
        if (path === '/admin/inventory') {
            return {
                group: 'Sổ sách TĂCN',
                sub: 'Sản phẩm & Kho',
                title: 'Quản Lý Lô Tồn Kho FIFO & Bậc Giá Cám',
                placeholder: 'Tìm mã lô LOT-xxxx, mã cám, hãng SX...'
            };
        }
        if (path === '/admin/farm') {
            return {
                group: 'Trang trại Pigit',
                sub: 'Sơ đồ đàn heo',
                title: 'Sơ đồ Trang Trại & Chuồng Nuôi',
                placeholder: 'Tìm ô chuồng, giống heo...'
            };
        }
        if (path === '/admin/users' || path === '/admin/employees') {
            return {
                group: 'Pigit Hệ thống',
                sub: 'Quản lý nhân sự & RBAC',
                title: 'Quản lý Tài Khoản & Phân Quyền (SSoD)',
                placeholder: 'Tìm người dùng, email, role...'
            };
        }
        if (path === '/admin/settings') {
            return {
                group: 'Pigit Hệ thống',
                sub: 'Cài đặt tài khoản',
                title: 'Cài đặt tài khoản (Settings)',
                placeholder: 'Tìm mục cài đặt, bảo mật...'
            };
        }
        if (path === '/admin/menu' || path === '/admin/overview') {
            return {
                group: 'Pigit Hệ thống',
                sub: 'Menu Phân hệ',
                title: 'Menu Phân Hệ Trung Tâm',
                placeholder: 'Tìm phân hệ, chức năng...'
            };
        }
        return {
            group: 'Sổ sách TĂCN',
            sub: 'Sổ chính',
            title: 'Sổ chính (Ledger)',
            placeholder: 'Tìm khách hàng, mã bút toán'
        };
    };

    const meta = getRouteMeta();

    const [user, setUser] = useState({
        name: 'Nguyễn Văn Phúc',
        role: 'Admin',
        avatarText: 'P',
        avatarBg: '#0B4E3A',
        avatarColor: '#ffffff',
        avatarImage: ''
    });

    useEffect(() => {
        const loadUser = () => {
            const storedUser = localStorage.getItem('currentUser');
            if (storedUser) {
                try {
                    const parsed = JSON.parse(storedUser);
                    setUser({
                        name: parsed.name || 'Nguyễn Văn Phúc',
                        role: parsed.role || 'Admin',
                        avatarText: parsed.avatarText || (parsed.name ? parsed.name.charAt(0) : 'P'),
                        avatarBg: parsed.avatarBg || '#0B4E3A',
                        avatarColor: parsed.avatarColor || '#ffffff',
                        avatarImage: parsed.avatarImage || ''
                    });
                } catch (e) {
                    // Keep default
                }
            }
        };

        loadUser();
        window.addEventListener('storage', loadUser);
        return () => window.removeEventListener('storage', loadUser);
    }, [location.pathname]);

    return (
        <header className="h-[74px] bg-white border-b border-gray-100 flex items-center justify-between px-6 z-10 shrink-0">
            {/* Left: Breadcrumb & Title */}
            <div className="flex flex-col">
                <div className="flex items-center gap-1.5 text-xs text-gray-400 font-medium">
                    <span>{meta.group}</span>
                    <span>&gt;</span>
                    <span className="text-gray-600">{meta.sub}</span>
                </div>
                <h1 className="text-xl sm:text-[22px] font-bold text-gray-900 leading-tight">
                    {meta.title}
                </h1>
            </div>

            {/* Middle: Search Box */}
            <div className="relative w-72 lg:w-80">
                <Search size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" />
                <input
                    type="text"
                    placeholder={meta.placeholder}
                    value={searchQuery || ''}
                    onChange={(e) => onSearchChange && onSearchChange(e.target.value)}
                    className="w-full pl-9 pr-4 py-2 text-xs rounded-xl border border-gray-200 focus:outline-none focus:border-[#0B4E3A] focus:ring-1 focus:ring-[#0B4E3A]/20 transition-all text-gray-800 placeholder-gray-400 bg-gray-50/50"
                />
            </div>

            {/* Right: Date Picker, Notification & Profile Link */}
            <div className="flex items-center gap-4">
                <button 
                    type="button"
                    className="hidden sm:flex items-center gap-2 px-3 py-1.5 rounded-xl border border-gray-200 text-xs font-semibold text-gray-700 hover:bg-gray-50 transition-colors shadow-2xs"
                >
                    <Calendar size={14} className="text-[#0B4E3A]" />
                    <span>26/09 ÂL - 04/11/2026</span>
                </button>

                <button 
                    type="button"
                    className="relative p-2 rounded-xl text-gray-500 hover:text-gray-700 hover:bg-gray-100 transition-colors"
                    title="Thông báo"
                >
                    <Bell size={18} />
                    <span className="absolute top-1.5 right-1.5 w-2 h-2 rounded-full bg-rose-500 ring-2 ring-white"></span>
                </button>

                <Link 
                    to="/admin/settings"
                    className="flex items-center gap-3 pl-2 border-l border-gray-200 hover:opacity-85 transition-opacity"
                    title="Tùy chỉnh thông tin trong Cài đặt"
                >
                    <div 
                        className="w-9 h-9 rounded-full flex items-center justify-center font-bold text-sm shadow-xs transition-transform hover:scale-105 shrink-0 overflow-hidden"
                        style={{ 
                            backgroundColor: user.avatarBg,
                            color: user.avatarColor
                        }}
                    >
                        {user.avatarImage ? (
                            <img src={user.avatarImage} alt="Avatar" className="w-full h-full object-cover" />
                        ) : (
                            user.avatarText
                        )}
                    </div>
                    <div className="hidden xl:flex flex-col text-left">
                        <span className="text-xs font-bold text-gray-900 leading-snug">{user.name}</span>
                        <span className="text-[11px] text-gray-500 font-medium capitalize">{user.role}</span>
                    </div>
                </Link>
            </div>
        </header>
    );
};

export default Header;
