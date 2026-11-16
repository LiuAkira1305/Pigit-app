import React from 'react';
import { Link } from 'react-router-dom';
import { 
    BookOpen, 
    Warehouse, 
    Truck, 
    Users, 
    BarChart3, 
    ArrowRight, 
    Sparkles,
    ShieldCheck,
    Clock
} from 'lucide-react';

const MenuPage = () => {
    const modules = [
        {
            id: 'tacn',
            title: 'Module 1: Sổ sách TĂCN',
            subtitle: 'Thức ăn chăn nuôi & Công nợ',
            description: 'Quản lý Sổ chính bất biến, Sổ nháp, Ghi nợ khách hàng, Bút toán điều chỉnh và đối soát công nợ.',
            icon: BookOpen,
            path: '/admin',
            badge: 'Đang hoạt động',
            badgeColor: 'bg-emerald-50 text-emerald-700 border-emerald-200',
            stats: '1.284.500.000đ công nợ · 142 khách hàng',
            primary: true,
            features: ['Sổ chính (Ledger)', 'Sổ nháp duyệt nợ', 'Ghi nợ tự động', 'Nhật ký kiểm toán']
        },
        {
            id: 'farm',
            title: 'Module 2: Quản lý Trang trại',
            subtitle: 'Quản lý chuồng & Đàn heo',
            description: 'Sơ đồ mặt bằng chuồng trại trực quan, kéo thả bố trí ô chuồng, quản lý heo nái, heo thịt và cảm biến nhiệt ẩm IoT.',
            icon: Warehouse,
            path: '/admin/farm',
            badge: 'Sơ đồ trực quan',
            badgeColor: 'bg-emerald-50 text-emerald-700 border-emerald-200',
            stats: '1.250 con heo · 18 ô chuồng',
            primary: true,
            features: ['Sơ đồ chuồng kéo thả', 'Cảm biến nhiệt ẩm IoT', 'Theo dõi sức khỏe', 'Lịch cám & tiêm phòng']
        },
        {
            id: 'delivery',
            title: 'Module 3: Kho & Vận chuyển',
            subtitle: 'Điều phối giao cám & Xuất nhập kho',
            description: 'Theo dõi lộ trình shipper giao hàng, quản lý tồn kho cám các hãng CP, Anco, Cargill và biên bản nhận hàng.',
            icon: Truck,
            path: '/admin',
            badge: '3 đơn chờ giao',
            badgeColor: 'bg-amber-50 text-amber-700 border-amber-200',
            stats: '3 chuyến đang chạy · 742 bao trong tháng',
            primary: false,
            features: ['Điều phối xe tải', 'Xác nhận chữ ký', 'Quản lý tồn kho', 'Đối soát chuyến hàng']
        },
        {
            id: 'hr',
            title: 'Module 4: Quản lý Nhân sự',
            subtitle: 'Phân quyền & Đội ngũ vận hành',
            description: 'Quản lý danh sách nhân viên kho, kỹ thuật viên trại, tài xế giao hàng và phân quyền truy cập hệ thống.',
            icon: Users,
            path: '/admin',
            badge: 'Bảo mật',
            badgeColor: 'bg-purple-50 text-purple-700 border-purple-200',
            stats: '3 vai trò chính: Admin, Quản lý, Nhân viên',
            primary: false,
            features: ['Phân quyền theo vai trò', 'Nhật ký thao tác', 'Thông tin nhân sự', 'Chấm công ca trực']
        },
        {
            id: 'finance',
            title: 'Module 5: Báo cáo & Tài chính',
            subtitle: 'Thống kê doanh thu & Dòng tiền',
            description: 'Báo cáo tổng hợp doanh thu bán cám, biên lợi nhuận chăn nuôi heo và dự báo dòng tiền sắp tới.',
            icon: BarChart3,
            path: '/admin',
            badge: 'Sắp ra mắt',
            badgeColor: 'bg-gray-100 text-gray-600 border-gray-200',
            stats: 'Biểu đồ tăng trưởng · Dự báo tài chính',
            primary: false,
            features: ['Báo cáo công nợ', 'Phân tích chi phí cám', 'Lợi nhuận theo lứa heo', 'Xuất file Excel/PDF']
        }
    ];

    return (
        <div className="flex flex-col gap-6 max-w-[1500px] mx-auto pb-12 animate-in fade-in duration-200">
            {/* Header Banner */}
            <div className="bg-gradient-to-r from-[#0B4E3A] to-[#166549] text-white rounded-3xl p-6 sm:p-8 shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-6">
                <div>
                    <div className="inline-flex items-center gap-2 bg-white/10 px-3 py-1 rounded-full text-xs font-semibold text-emerald-200 mb-3 border border-white/10">
                        <Sparkles size={14} />
                        <span>Hệ thống Quản lý Trang trại & Thức ăn Pigit</span>
                    </div>
                    <h1 className="text-2xl sm:text-3xl font-extrabold tracking-tight">
                        Menu Phân Hệ Trung Tâm
                    </h1>
                    <p className="text-emerald-100/80 text-xs sm:text-sm mt-1.5 max-w-xl leading-relaxed">
                        Chào mừng bạn quay lại hệ thống. Vui lòng chọn phân hệ nghiệp vụ bạn muốn làm việc bên dưới để bắt đầu.
                    </p>
                </div>

                <div className="flex items-center gap-3">
                    <Link
                        to="/admin"
                        className="px-5 py-3 rounded-2xl bg-white text-[#0B4E3A] hover:bg-emerald-50 font-bold text-xs sm:text-sm shadow-sm transition-all flex items-center gap-2"
                    >
                        <span>Vào Sổ sách TĂCN</span>
                        <ArrowRight size={16} />
                    </Link>
                </div>
            </div>

            {/* Modules Grid */}
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
                {modules.map((mod) => {
                    const Icon = mod.icon;
                    return (
                        <Link
                            key={mod.id}
                            to={mod.path}
                            className={`group relative bg-white rounded-2xl p-6 border transition-all duration-200 flex flex-col justify-between hover:shadow-md hover:-translate-y-0.5 ${
                                mod.primary 
                                    ? 'border-emerald-200 ring-2 ring-emerald-500/10' 
                                    : 'border-gray-100 hover:border-gray-200'
                            }`}
                        >
                            <div>
                                {/* Top Row */}
                                <div className="flex items-center justify-between mb-4">
                                    <div className={`w-12 h-12 rounded-2xl flex items-center justify-center transition-all ${
                                        mod.primary 
                                            ? 'bg-[#0B4E3A] text-white shadow-sm group-hover:scale-105' 
                                            : 'bg-gray-100 text-gray-700 group-hover:bg-[#0B4E3A] group-hover:text-white'
                                    }`}>
                                        <Icon size={24} strokeWidth={2} />
                                    </div>
                                    <span className={`px-3 py-1 rounded-full text-[11px] font-bold border ${mod.badgeColor}`}>
                                        {mod.badge}
                                    </span>
                                </div>

                                {/* Title & Subtitle */}
                                <h3 className="text-base font-bold text-gray-900 group-hover:text-[#0B4E3A] transition-colors leading-snug">
                                    {mod.title}
                                </h3>
                                <p className="text-xs font-semibold text-emerald-800/80 mt-0.5">
                                    {mod.subtitle}
                                </p>
                                <p className="text-xs text-gray-500 mt-2.5 leading-relaxed line-clamp-3">
                                    {mod.description}
                                </p>

                                {/* Feature Tags */}
                                <div className="flex flex-wrap gap-1.5 mt-4">
                                    {mod.features.map((f, idx) => (
                                        <span key={idx} className="bg-gray-50 text-gray-600 text-[10px] font-medium px-2 py-0.5 rounded-md border border-gray-100">
                                            {f}
                                        </span>
                                    ))}
                                </div>
                            </div>

                            {/* Bottom Row */}
                            <div className="pt-5 mt-4 border-t border-gray-100 flex items-center justify-between">
                                <span className="text-[11px] text-gray-400 font-medium truncate max-w-[200px]">
                                    {mod.stats}
                                </span>
                                <span className="text-xs font-bold text-[#0B4E3A] flex items-center gap-1 group-hover:translate-x-1 transition-transform">
                                    <span>Truy cập</span>
                                    <ArrowRight size={14} />
                                </span>
                            </div>
                        </Link>
                    );
                })}
            </div>
        </div>
    );
};

export default MenuPage;

