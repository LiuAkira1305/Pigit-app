import React from 'react';
import { useLocation, Link } from 'react-router-dom';
import { 
    BookText, 
    FileEdit, 
    FileText, 
    Truck, 
    Calculator, 
    Users, 
    Boxes, 
    Lock,
    Warehouse,
    Thermometer,
    Syringe,
    Utensils,
    Layers,
    ShieldCheck,
    Clock,
    DollarSign
} from 'lucide-react';

const SubSidebar = () => {
    const location = useLocation();
    const isFarmModule = location.pathname === '/admin/farm';
    const isUserModule = location.pathname === '/admin/users' || location.pathname === '/admin/employees';

    // Module 1 items (Sổ sách TĂCN - Commerce & Ledger)
    const module1Items = [
        { id: 'so-chinh', name: 'Sổ chính', icon: BookText, isLocked: true, path: '/admin' },
        { id: 'ghi-no', name: 'Ghi nợ cho khách', icon: FileEdit, path: '/admin/pos' },
        { id: 'so-nhap', name: 'Sổ nháp', icon: FileText, badge: 4, badgeColor: 'bg-rose-100 text-rose-600', path: '/admin/drafts' },
        { id: 'van-chuyen', name: 'Đơn cần vận chuyển', icon: Truck, badge: 3, badgeColor: 'bg-[#22C55E] text-white', path: '/admin/drafts' },
        { id: 'tinh-so', name: 'Tính sổ', icon: Calculator, path: '/admin/debt' },
        { id: 'khach-hang', name: 'Khách hàng', icon: Users, path: '/admin/customers' },
        { id: 'san-pham-kho', name: 'Sản phẩm & Kho', icon: Boxes, path: '/admin/inventory' },
    ];

    // Module 2 items (Quản lý Trang trại)
    const module2Items = [
        { id: 'so-do', name: 'Sơ đồ chuồng nuôi', icon: Warehouse, path: '/admin/farm', active: true },
        { id: 'heo-thit', name: 'Đàn heo thương phẩm', icon: Layers, badge: 'Khu A', badgeColor: 'bg-emerald-100 text-emerald-800', path: '/admin/farm' },
        { id: 'heo-nai', name: 'Nái & Heo con cai sữa', icon: Layers, badge: 'Khu B', badgeColor: 'bg-sky-100 text-sky-800', path: '/admin/farm' },
        { id: 'moi-truong', name: 'Cảm biến môi trường IoT', icon: Thermometer, badge: '26.5°C', badgeColor: 'bg-amber-100 text-amber-800', path: '/admin/farm' },
        { id: 'tiem-phong', name: 'Lịch tiêm vắc-xin', icon: Syringe, badge: 3, badgeColor: 'bg-rose-100 text-rose-600', path: '/admin/farm' },
        { id: 'tieu-thu-cam', name: 'Khẩu phần & Ăn cám', icon: Utensils, path: '/admin/farm' },
    ];

    // Module 5 items (Nhân sự & Phân quyền)
    const module5Items = [
        { id: 'ds-user', name: 'Hồ sơ người dùng', icon: Users, badge: 142, badgeColor: 'bg-emerald-100 text-emerald-800', path: '/admin/users' },
        { id: 'rbac-ssod', name: 'Phân quyền & SSoD', icon: ShieldCheck, badge: 'Chuẩn', badgeColor: 'bg-teal-100 text-teal-800', path: '/admin/users' },
        { id: 'cham-cong', name: 'Chấm công & Ca trực', icon: Clock, path: '/admin/users' },
        { id: 'don-gia', name: 'Đơn giá chuyến Shipper', icon: DollarSign, badge: 'Theo chuyến', badgeColor: 'bg-amber-100 text-amber-800', path: '/admin/users' },
        { id: 'audit-log', name: 'Nhật ký kiểm toán', icon: FileText, path: '/admin/users' },
    ];

    const currentItems = isUserModule ? module5Items : (isFarmModule ? module2Items : module1Items);

    return (
        <aside className="w-[245px] bg-[#EEF6F2] border-r border-[#D9E9DF] flex flex-col justify-between p-4 shrink-0 h-full select-none">
            <div className="flex flex-col gap-5">
                {/* Module Title */}
                <div className="pt-1 px-1">
                    <span className="text-[11px] font-bold text-emerald-800/80 tracking-wider uppercase block">
                        {isUserModule ? 'MODULE 5' : (isFarmModule ? 'MODULE 2' : 'MODULE 1')}
                    </span>
                    <h2 className="text-[19px] font-bold text-[#0B4E3A] leading-snug">
                        {isUserModule ? 'Nhân sự & Bảo mật' : (isFarmModule ? 'Quản trị Trang trại' : 'Sổ sách TĂCN')}
                    </h2>
                </div>

                {/* Sub Menu List */}
                <nav className="flex flex-col gap-1.5">
                    {currentItems.map((item, idx) => {
                        const Icon = item.icon;
                        const isActive = isUserModule 
                            ? idx === 0 
                            : isFarmModule 
                                ? idx === 0 
                                : location.pathname === item.path && item.id !== 'van-chuyen';
                        return (
                            <Link
                                key={item.id}
                                to={item.path}
                                className={`w-full flex items-center justify-between px-3 py-2.5 rounded-xl text-left transition-all text-xs font-semibold ${
                                    isActive
                                        ? 'bg-white text-[#0B4E3A] shadow-sm'
                                        : 'text-[#2D5A46] hover:bg-white/60'
                                }`}
                            >
                                <div className="flex items-center gap-2.5 min-w-0">
                                    <Icon size={17} className={isActive ? 'text-[#0B4E3A]' : 'text-emerald-700/80'} />
                                    <span className="truncate">{item.name}</span>
                                </div>

                                {item.isLocked && (
                                    <Lock size={13} className="text-[#0B4E3A] shrink-0" />
                                )}

                                {item.badge && (
                                    <span className={`px-2 py-0.5 rounded-full text-[11px] font-bold leading-none shrink-0 ${item.badgeColor}`}>
                                        {item.badge}
                                    </span>
                                )}
                            </Link>
                        );
                    })}
                </nav>
            </div>

            {/* Bottom Summary Widget */}
            {isUserModule ? (
                <div className="bg-[#0B4E3A] text-white rounded-2xl p-4 shadow-sm">
                    <span className="text-[11px] text-emerald-200/90 font-medium block">
                        Tổng tài khoản hệ thống
                    </span>
                    <p className="text-[18px] font-bold tracking-tight text-white mt-0.5">
                        142 Tài khoản
                    </p>
                    <span className="text-[11px] text-emerald-300/80 mt-1 block">
                        18 nhân sự · 8 tài xế · 116 KH
                    </span>
                </div>
            ) : isFarmModule ? (
                <div className="bg-[#0B4E3A] text-white rounded-2xl p-4 shadow-sm">
                    <span className="text-[11px] text-emerald-200/90 font-medium block">
                        Tổng quy mô đàn heo
                    </span>
                    <p className="text-[18px] font-bold tracking-tight text-white mt-0.5">
                        1.250 con heo
                    </p>
                    <span className="text-[11px] text-emerald-300/80 mt-1 block">
                        Lấp đầy 90% · 18 ô chuồng
                    </span>
                </div>
            ) : (
                <div className="bg-[#0B4E3A] text-white rounded-2xl p-4 shadow-sm">
                    <span className="text-[11px] text-emerald-200/90 font-medium block">
                        Tổng nợ khách hàng
                    </span>
                    <p className="text-[18px] font-bold tracking-tight text-white mt-0.5">
                        1.284.500.000đ
                    </p>
                    <span className="text-[11px] text-emerald-300/80 mt-1 block">
                        142 khách hàng đang nợ
                    </span>
                </div>
            )}
        </aside>
    );
};

export default SubSidebar;
