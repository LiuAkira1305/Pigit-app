import React, { useEffect, useRef, useState } from 'react';
import { useLocation, Link, useNavigate } from 'react-router-dom';
import { Search, Calendar, Bell, CheckCheck, Menu, ChevronRight } from 'lucide-react';
import AnimatedIcon from '../common/AnimatedIcon';
import { apiFetch, getCurrentUser, openNotificationEventSource } from '../../services/api';

const NOTIF_META = {
    PIG_SICK: { badge: 'Sức khỏe trại', icon: 'siren', color: 'bg-rose-100 text-rose-700', path: '/admin/farm-ops?tab=QUARANTINE' },
    DELIVERY_MISMATCH: { badge: 'Giao hàng', icon: 'truck', color: 'bg-amber-100 text-amber-800', path: '/admin/delivery' },
    ORDER_AWAITING_CONFIRM: { badge: 'Sổ nháp', icon: 'ledger', color: 'bg-emerald-100 text-emerald-800', path: '/admin/drafts' },
    NEAR_EXPIRY: { badge: 'Kho cám', icon: 'clock', color: 'bg-orange-100 text-orange-800', path: '/admin/inventory' },
    LOW_STOCK: { badge: 'Nhập hàng', icon: 'package', color: 'bg-sky-100 text-sky-800', path: '/admin/inventory' },
};

const notifId = (n) => n.notificationId ?? n.notification_id;
const notifIsRead = (n) => Boolean(n.isRead ?? n.is_read);

const Header = ({ searchQuery, onSearchChange, onToggleMenu }) => {
    const location = useLocation();
    const navigate = useNavigate();
    const path = location.pathname;
    const sseRef = useRef(null);

    const [notifOpen, setNotifOpen] = useState(false);
    const [notifications, setNotifications] = useState([]);
    const [user, setUser] = useState(() => getCurrentUser() || { name: 'Pigit', role: '', avatarText: 'P' });

    const loadNotifications = async () => {
        try {
            const rows = await apiFetch('/notifications');
            setNotifications(Array.isArray(rows) ? rows : []);
        } catch {
            // keep empty if unavailable
        }
    };

    useEffect(() => {
        const refreshUser = () => {
            const u = getCurrentUser();
            if (u) setUser(u);
        };
        refreshUser();
        loadNotifications();
        window.addEventListener('storage', refreshUser);

        let cancelled = false;
        (async () => {
            try {
                const es = await openNotificationEventSource();
                if (cancelled) {
                    es.close();
                    return;
                }
                sseRef.current = es;
                es.onmessage = () => {
                    loadNotifications();
                };
                es.addEventListener('notification', () => {
                    loadNotifications();
                });
                es.onerror = () => {
                    // Fall back to polling; EventSource will retry itself
                };
            } catch {
                // SSE optional — polling below covers it
            }
        })();

        const poll = setInterval(loadNotifications, 60_000);

        return () => {
            cancelled = true;
            window.removeEventListener('storage', refreshUser);
            clearInterval(poll);
            if (sseRef.current) {
                sseRef.current.close();
                sseRef.current = null;
            }
        };
    }, [location.pathname]);

    const unreadCount = notifications.filter((n) => !notifIsRead(n)).length;

    const markAllAsRead = async () => {
        try {
            await apiFetch('/notifications/read-all', { method: 'POST' });
            setNotifications((prev) =>
                prev.map((n) => ({ ...n, isRead: true, is_read: true }))
            );
        } catch {
            // ignore
        }
    };

    const handleNotificationClick = async (notif) => {
        const id = notifId(notif);
        try {
            if (id != null) {
                await apiFetch(`/notifications/${id}/read`, { method: 'PATCH' });
                setNotifications((prev) =>
                    prev.map((n) =>
                        notifId(n) === id ? { ...n, isRead: true, is_read: true } : n
                    )
                );
            }
        } catch {
            // ignore
        }
        setNotifOpen(false);
        const meta = NOTIF_META[notif.type] || { path: '/admin' };
        navigate(meta.path);
    };

    const getRouteMeta = () => {
        if (path === '/admin/pos') return { group: 'Sổ sách & Kho cám', sub: 'Bán hàng & Ghi nợ', title: 'Lập Đơn Bán Cám & Ghi Nợ', icon: 'package', placeholder: 'Tìm tên khách hàng, mã cám...' };
        if (path === '/admin/drafts') return { group: 'Sổ sách & Kho cám', sub: 'Sổ nháp chờ duyệt', title: 'Duyệt Phiếu Sổ Nháp', icon: 'ledger', placeholder: 'Tìm mã phiếu nháp, tên khách...' };
        if (path === '/admin/debt') return { group: 'Sổ sách & Kho cám', sub: 'Công nợ & Báo cáo', title: 'Theo Dõi Công Nợ & Doanh Thu', icon: 'chart', placeholder: 'Tìm khách hàng đang nợ...' };
        if (path === '/admin/customers') return { group: 'Sổ sách & Kho cám', sub: 'Khách hàng', title: 'Danh Bạ Khách Hàng', icon: 'heart', placeholder: 'Tìm tên hộ nuôi, số điện thoại...' };
        if (path === '/admin/inventory') return { group: 'Sổ sách & Kho cám', sub: 'Kho cám & Bảng giá', title: 'Quản Lý Kho Cám & Giá Bán', icon: 'package', placeholder: 'Tìm lô hàng, tên cám...' };
        if (path === '/admin/farm') return { group: 'Trang trại Pigit', sub: 'Sơ đồ chuồng nuôi', title: 'Sơ Đồ Khu Chuồng Nuôi', icon: 'pig', placeholder: 'Tìm ô chuồng...' };
        if (path === '/admin/farm-ops') return { group: 'Trang trại Pigit', sub: 'Chăm sóc & Xuất bán', title: 'Nhật Ký Đàn Heo & Tăng Trọng', icon: 'seedling', placeholder: 'Tìm lứa heo, ô chuồng...' };
        if (path === '/admin/delivery') return { group: 'Giao hàng', sub: 'Điều phối xe tải', title: 'Xếp Chuyến Giao Cám & Theo Dõi Xe', icon: 'truck', placeholder: 'Tìm mã chuyến, tài xế...' };
        if (path === '/admin/hr') return { group: 'Nhân sự & Lương', sub: 'Chấm công & Bảng lương', title: 'Chấm Công, Lương Tháng & Thù Lao Xe', icon: 'coin', placeholder: 'Tìm nhân viên, tài xế...' };
        if (path === '/admin/portal') return { group: 'Khách hàng', sub: 'Cổng tra cứu trực tuyến', title: 'Cổng Thông Tin Dành Cho Khách Hàng', icon: 'star', placeholder: 'Tìm mã đơn hàng...' };
        if (path === '/admin/users' || path === '/admin/employees') return { group: 'Nhân sự & Lương', sub: 'Tài khoản & Vai trò', title: 'Quản Lý Tài Khoản Nhân Viên', icon: 'shield', placeholder: 'Tìm họ tên, SĐT...' };
        if (path === '/admin/settings') return { group: 'Tài khoản', sub: 'Cài đặt cá nhân', title: 'Hồ Sơ & Tùy Chỉnh Của Bạn', icon: 'sparkles', placeholder: 'Tìm mục cài đặt...' };
        if (path === '/admin/menu' || path === '/admin/overview') return { group: 'Pigit', sub: 'Không gian làm việc', title: 'Tổng Quan Hoạt Động Hôm Nay', icon: 'wave', placeholder: 'Tìm nhanh chức năng...' };
        return { group: 'Sổ sách & Kho cám', sub: 'Sổ chính', title: 'Sổ Chính Công Nợ & Giao Dịch', icon: 'money', placeholder: 'Tìm tên khách hàng, mã giao dịch...' };
    };

    const meta = getRouteMeta();

    return (
        <header className="h-[74px] bg-white border-b-2 border-[#E3EFE7] flex items-center justify-between px-4 sm:px-6 z-20 shrink-0 relative">
            <div className="flex items-center gap-3 min-w-0">
                <button
                    type="button"
                    onClick={onToggleMenu}
                    aria-label="Mở danh mục"
                    className="lg:hidden p-2 rounded-xl border border-[#D7EAE0] text-[#0B4E3A] hover:bg-[#EAF6EE] cursor-pointer"
                >
                    <Menu size={20} />
                </button>

                <AnimatedIcon name={meta.icon} size={32} className="hidden sm:block" />

                <div className="flex flex-col min-w-0">
                    <div className="flex items-center gap-1 text-xs text-gray-500 font-semibold">
                        <span className="truncate">{meta.group}</span>
                        <ChevronRight size={13} className="text-gray-400 shrink-0" />
                        <span className="text-[#15803D] truncate">{meta.sub}</span>
                    </div>
                    <h1 className="heading-friendly text-lg sm:text-[22px] font-extrabold text-[#0F291E] leading-tight truncate">
                        {meta.title}
                    </h1>
                </div>
            </div>

            <div className="hidden md:block relative w-64 lg:w-80">
                <Search size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-emerald-700/60" />
                <input
                    type="text"
                    placeholder={meta.placeholder}
                    value={searchQuery || ''}
                    onChange={(e) => onSearchChange && onSearchChange(e.target.value)}
                    className="w-full pl-9 pr-4 py-2 text-xs font-medium rounded-2xl border-2 border-[#DFEDE4] focus:outline-none focus:border-[#22C55E] transition-all text-gray-800 placeholder-gray-400 bg-[#F7FBF8]"
                />
            </div>

            <div className="flex items-center gap-2.5 sm:gap-3.5">
                <div className="hidden xl:flex items-center gap-2 px-3.5 py-1.5 rounded-2xl bg-[#F2F9F5] border-2 border-[#D9ECE0] text-xs font-bold text-[#0B4E3A]">
                    <Calendar size={14} className="text-[#16A34A]" />
                    <span>{new Date().toLocaleDateString('vi-VN')}</span>
                </div>

                <div className="relative">
                    <button
                        type="button"
                        onClick={() => setNotifOpen(!notifOpen)}
                        aria-label="Thông báo"
                        className="relative p-2.5 rounded-2xl bg-[#F4FAF6] border-2 border-[#DFEDE4] text-[#0B4E3A] hover:border-[#22C55E] transition-all cursor-pointer"
                    >
                        <Bell size={18} />
                        {unreadCount > 0 && (
                            <span className="absolute -top-1 -right-1 min-w-[20px] h-[20px] px-1 rounded-full bg-rose-500 text-white text-[10px] font-extrabold flex items-center justify-center ring-2 ring-white">
                                {unreadCount}
                            </span>
                        )}
                    </button>

                    {notifOpen && (
                        <div className="absolute right-0 mt-2.5 w-80 sm:w-96 bg-white rounded-3xl shadow-2xl border-2 border-[#D7EAE0] p-4 z-50 animate-pop">
                            <div className="flex items-center justify-between pb-3 border-b border-gray-100">
                                <div className="flex items-center gap-2">
                                    <AnimatedIcon name="bell" size={24} />
                                    <div>
                                        <h4 className="text-sm font-extrabold text-gray-900">Thông báo hệ thống</h4>
                                        <span className="text-[11px] font-medium text-gray-500">
                                            {unreadCount} tin mới chưa đọc
                                        </span>
                                    </div>
                                </div>
                                <button
                                    type="button"
                                    onClick={markAllAsRead}
                                    className="text-[11px] font-bold text-[#15803D] hover:underline flex items-center gap-1 cursor-pointer"
                                >
                                    <CheckCheck size={14} />
                                    <span>Đọc tất cả</span>
                                </button>
                            </div>

                            <div className="max-h-80 overflow-y-auto space-y-1.5 my-2">
                                {notifications.length === 0 ? (
                                    <p className="text-center py-6 text-xs text-gray-400">Chưa có thông báo mới.</p>
                                ) : (
                                    notifications.map((n) => {
                                        const info = NOTIF_META[n.type] || { badge: 'Hệ thống', icon: 'bell', color: 'bg-gray-100 text-gray-700' };
                                        const id = notifId(n);
                                        const read = notifIsRead(n);
                                        return (
                                            <button
                                                key={id}
                                                type="button"
                                                onClick={() => handleNotificationClick(n)}
                                                className={`w-full text-left p-3 rounded-2xl transition-all flex items-start gap-3 cursor-pointer ${
                                                    read ? 'opacity-70 hover:bg-gray-50' : 'bg-[#F1F9F4] hover:bg-[#E4F4EA] border border-[#CFE7D8]'
                                                }`}
                                            >
                                                <AnimatedIcon name={info.icon} size={22} className="mt-0.5" />
                                                <div className="flex-1 min-w-0">
                                                    <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${info.color}`}>
                                                        {info.badge}
                                                    </span>
                                                    <p className="text-xs font-bold text-gray-900 mt-1">{n.title}</p>
                                                </div>
                                            </button>
                                        );
                                    })
                                )}
                            </div>
                        </div>
                    )}
                </div>

                <Link
                    to="/admin/settings"
                    className="flex items-center gap-2.5 pl-2.5 border-l border-gray-200 hover:opacity-90 transition-opacity"
                >
                    <div className="w-10 h-10 rounded-2xl bg-[#0B4E3A] text-white flex items-center justify-center font-extrabold text-sm shadow-sm border-2 border-[#CBE4D5]">
                        {user.avatarText || (user.name ? user.name.charAt(0).toUpperCase() : 'P')}
                    </div>
                    <div className="hidden xl:flex flex-col text-left">
                        <span className="text-xs font-extrabold text-gray-900 leading-snug">{user.name}</span>
                        <span className="text-[11px] text-emerald-700 font-semibold">{user.role}</span>
                    </div>
                </Link>
            </div>
        </header>
    );
};

export default Header;
