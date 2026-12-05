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
    Utensils,
    Layers,
    ShieldCheck,
    Clock,
    DollarSign,
    TrendingUp,
    ShieldAlert,
    HeartHandshake
} from 'lucide-react';
import AnimatedIcon from '../common/AnimatedIcon';
import { getCurrentUser, canAccessPath } from '../../services/api';

const SubSidebar = () => {
    const location = useLocation();
    const p = location.pathname;
    const search = location.search;
    const user = getCurrentUser();
    const role = user?.roleCode || '';

    const isFarmModule = p.startsWith('/admin/farm');
    const isUserModule = p === '/admin/users' || p === '/admin/employees' || p === '/admin/hr';

    const ledgerItems = [
        { id: 'so-chinh', name: 'Sổ chính', icon: BookText, isLocked: true, path: '/admin' },
        { id: 'ghi-no', name: 'Bán hàng & Ghi nợ', icon: FileEdit, path: '/admin/pos' },
        { id: 'so-nhap', name: 'Sổ nháp chờ duyệt', icon: FileText, path: '/admin/drafts' },
        { id: 'van-chuyen', name: 'Chuyến xe giao hàng', icon: Truck, path: '/admin/delivery' },
        { id: 'tinh-so', name: 'Công nợ & Báo cáo', icon: Calculator, path: '/admin/debt' },
        { id: 'khach-hang', name: 'Khách hàng thân thiết', icon: Users, path: '/admin/customers' },
        { id: 'san-pham-kho', name: 'Kho cám & Bảng giá', icon: Boxes, path: '/admin/inventory' },
        { id: 'customer-portal', name: 'Cổng khách hàng', icon: HeartHandshake, path: '/admin/portal' },
    ];

    const farmItems = [
        { id: 'so-do', name: 'Sơ đồ chuồng nuôi', icon: Warehouse, path: '/admin/farm' },
        { id: 'lua-heo', name: 'Đàn heo & Xuất bán', icon: Layers, path: '/admin/farm-ops?tab=BATCHES' },
        { id: 'fcr-adg', name: 'Tăng trọng & Hiệu quả', icon: TrendingUp, path: '/admin/farm-ops?tab=METRICS' },
        { id: 'tieu-thu-cam', name: 'Nhật ký cho ăn', icon: Utensils, path: '/admin/farm-ops?tab=WORKER_MOBILE' },
        { id: 'cach-ly', name: 'Theo dõi sức khỏe', icon: ShieldAlert, path: '/admin/farm-ops?tab=QUARANTINE' },
    ];

    const hrItems = [
        { id: 'bang-luong', name: 'Bảng lương tháng', icon: DollarSign, path: '/admin/hr?tab=PAYROLL' },
        { id: 'cham-cong', name: 'Chấm công & Hồ sơ', icon: Clock, path: '/admin/hr?tab=ATTENDANCE' },
        { id: 'thu-lao-shipper', name: 'Thù lao tài xế', icon: Truck, path: '/admin/hr?tab=SHIPPER_RATES' },
        { id: 'ds-user', name: 'Tài khoản & Vai trò', icon: ShieldCheck, path: '/admin/users' },
    ];

    const rawItems = isUserModule ? hrItems : (isFarmModule ? farmItems : ledgerItems);
    const currentItems = rawItems.filter((item) => canAccessPath(role, item.path));

    const checkActive = (item) => {
        if (item.path.includes('?tab=')) {
            const [basePath, query] = item.path.split('?');
            if (p !== basePath) return false;
            if (!search) {
                return item.id === 'lua-heo' || item.id === 'bang-luong';
            }
            return search.includes(query);
        }
        return p === item.path;
    };

    return (
        <aside className="w-[248px] bg-[#EAF6EE] border-r-2 border-[#D7EAE0] flex flex-col justify-between p-4 shrink-0 h-full select-none">
            <div className="flex flex-col gap-4">
                <div className="pt-1 px-1.5 flex items-center gap-2.5">
                    <AnimatedIcon
                        name={isUserModule ? 'trophy' : isFarmModule ? 'pig' : 'ledger'}
                        size={30}
                    />
                    <div>
                        <span className="text-[11px] font-bold text-emerald-700/80 tracking-wide block">
                            {isUserModule ? 'Đội ngũ vận hành' : isFarmModule ? 'Chăn nuôi khép kín' : 'Kinh doanh cửa hàng'}
                        </span>
                        <h2 className="heading-friendly text-[20px] font-extrabold text-[#0B4E3A] leading-tight">
                            {isUserModule ? 'Nhân sự & Lương' : isFarmModule ? 'Trang trại Pigit' : 'Sổ sách & Kho cám'}
                        </h2>
                    </div>
                </div>

                <nav aria-label="Danh mục con" className="flex flex-col gap-1.5">
                    {currentItems.map((item) => {
                        const Icon = item.icon;
                        const isActive = checkActive(item);
                        return (
                            <Link
                                key={item.id}
                                to={item.path}
                                className={`w-full flex items-center justify-between px-3.5 py-2.5 rounded-2xl text-left transition-all text-xs font-bold ${
                                    isActive
                                        ? 'bg-white text-[#0B4E3A] border-2 border-[#CBE4D5] shadow-[0_3px_0_0_#CBE4D5]'
                                        : 'text-[#255441] hover:bg-white/70 border-2 border-transparent'
                                }`}
                            >
                                <div className="flex items-center gap-2.5 min-w-0">
                                    <Icon size={17} className={isActive ? 'text-[#16A34A]' : 'text-emerald-700/75'} />
                                    <span className="truncate">{item.name}</span>
                                </div>

                                {item.isLocked && (
                                    <Lock size={13} className="text-[#0B4E3A] shrink-0" />
                                )}
                            </Link>
                        );
                    })}
                </nav>
            </div>

            <div className="bg-gradient-to-br from-[#0B4E3A] to-[#13684D] text-white rounded-3xl p-4 shadow-soft border border-white/10">
                <div className="flex items-center justify-between">
                    <span className="text-[11px] text-emerald-200 font-semibold">
                        Phiên đang đăng nhập
                    </span>
                    <AnimatedIcon name="shield" size={22} />
                </div>
                <p className="heading-friendly text-base font-extrabold text-white mt-1 truncate">
                    {user?.name || 'Người dùng Pigit'}
                </p>
                <span className="text-[11px] text-emerald-200/90 mt-0.5 block">
                    Vai trò: {user?.role || 'Thành viên'}
                </span>
            </div>
        </aside>
    );
};

export default SubSidebar;
