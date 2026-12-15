import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, Plus } from 'lucide-react';
import AnimatedIcon from '../components/common/AnimatedIcon';
import { apiFetch, getCurrentUser, canAccessPath } from '../services/api';

const formatVND = (v) => new Intl.NumberFormat('vi-VN').format(Math.round(Number(v) || 0)) + 'đ';

const MenuPage = () => {
  const user = getCurrentUser();
  const roleCode = user?.roleCode || '';
  const firstName = (user?.name || user?.fullName || 'anh/chị').split(' ').slice(-1)[0];

  const [stats, setStats] = useState({
    pendingDrafts: 0,
    totalDebt: 0,
    totalCollected: 0,
    customerCount: 0,
    totalStockBags: 0,
    expiringLots: 0,
    totalPigs: 0,
    activeTrips: 0,
    mismatchOrders: 0,
    staffCount: 0
  });

  useEffect(() => {
    const safe = (p) => apiFetch(p).catch(() => null);
    Promise.all([
      canAccessPath(roleCode, '/admin/drafts') ? safe('/drafts') : null,
      canAccessPath(roleCode, '/admin/customers') ? safe('/customers') : null,
      canAccessPath(roleCode, '/admin/inventory') ? safe('/inventory/overview') : null,
      canAccessPath(roleCode, '/admin/farm') ? safe('/farm/overview') : null,
      canAccessPath(roleCode, '/admin/delivery') ? safe('/logistics/overview') : null,
      canAccessPath(roleCode, '/admin/hr') ? safe('/hr/overview') : null
    ]).then(([drafts, customers, inv, farm, logi, hr]) => {
      const pendingDrafts = (drafts || []).filter((d) => d.status === 'PENDING').length;
      const totalDebt = (customers || []).reduce((s, c) => s + Number(c.currentDebt ?? c.current_debt ?? 0), 0);
      const totalCollected = (customers || []).reduce((s, c) => s + Number(c.totalPaid ?? c.total_paid ?? 0), 0);
      const totalStockBags = (inv?.products || []).reduce(
        (s, p) => s + Number(p.homeStock ?? p.home_stock ?? 0) + Number(p.farmStock ?? p.farm_stock ?? 0),
        0
      );
      const expiringLots = (inv?.lots || []).filter((l) => {
        const days = Number(l.daysLeft ?? l.days_left ?? 99);
        return days <= 30 && days >= 0;
      }).length;
      const totalPigs = (farm?.pens || []).reduce((s, p) => s + Number(p.currentQty ?? p.current_qty ?? 0), 0);
      const activeTrips = (logi?.trips || []).filter(
        (t) => (t.tripStatus ?? t.trip_status) !== 'COMPLETED_LOCKED'
      ).length;
      const pendingOrders = logi?.pendingOrders || logi?.pending_orders || logi?.orders || [];
      const mismatchOrders = pendingOrders.filter(
        (o) => (o.orderStatus ?? o.order_status) === 'MISMATCH_QTY'
      ).length;
      const staffCount = (hr?.payrolls || []).length;

      setStats({
        pendingDrafts,
        totalDebt,
        totalCollected,
        customerCount: (customers || []).length,
        totalStockBags,
        expiringLots,
        totalPigs,
        activeTrips,
        mismatchOrders,
        staffCount
      });
    });
  }, [roleCode]);

  const canOpenMainLedger = canAccessPath(roleCode, '/admin');
  const ledgerWorkspacePath = canOpenMainLedger ? '/admin' : '/admin/pos';

  const workspaces = [
    {
      id: 'ledger-sales',
      title: 'Sổ sách & Bán cám',
      subtitle: canOpenMainLedger
        ? 'Ghi nợ nhanh, duyệt sổ nháp & sổ chính'
        : 'Bán hàng, ghi nợ & theo dõi sổ nháp chờ duyệt',
      description: 'Bán cám tại quầy hoặc giao tận trại, tự động tính chiết khấu cho đại lý và lưu lịch sử thu nợ rõ ràng.',
      animIcon: 'ledger',
      path: ledgerWorkspacePath,
      badge: `${stats.pendingDrafts} phiếu chờ duyệt`,
      badgeColor: 'bg-amber-100 text-amber-800 border-amber-200',
      accentBorder: 'hover:border-[#22C55E]',
      stats: `${formatVND(stats.totalDebt)} dư nợ · ${stats.customerCount} khách hàng`,
      features: canOpenMainLedger
        ? ['Sổ chính minh bạch', 'Bán hàng tại quầy', 'Duyệt phiếu nháp', 'Theo dõi thu nợ']
        : ['Bán hàng tại quầy', 'Lập phiếu nháp', 'Theo dõi công nợ', 'Xem khách hàng']
    },
    {
      id: 'inventory',
      title: 'Kho cám & Bảng giá',
      subtitle: 'Quản lý lô hàng, hạn dùng & giá sỉ lẻ',
      description: 'Tự động nhắc lô cám sắp hết hạn để xuất bán trước, kiểm soát tồn kho tại cửa hàng lẫn các khu trại.',
      animIcon: 'package',
      path: '/admin/inventory',
      badge: `${stats.totalStockBags.toLocaleString('vi-VN')} bao tồn`,
      badgeColor: 'bg-emerald-100 text-emerald-800 border-emerald-200',
      accentBorder: 'hover:border-amber-400',
      stats: `${stats.expiringLots} lô cận hạn cần ưu tiên xuất`,
      features: ['Tồn kho theo lô', 'Nhập cám từ hãng', 'Danh mục mặt hàng', 'Tính giá sỉ tự động']
    },
    {
      id: 'farm',
      title: 'Trang trại & Đàn heo',
      subtitle: 'Sơ đồ chuồng, cho ăn & theo dõi sức khỏe',
      description: 'Quan sát trực quan từng ô chuồng, ghi nhận lượng cám ăn mỗi ngày, tốc độ tăng cân và cảnh báo thú y kịp thời.',
      animIcon: 'pig',
      path: '/admin/farm',
      badge: `${stats.totalPigs} con heo`,
      badgeColor: 'bg-pink-100 text-pink-800 border-pink-200',
      accentBorder: 'hover:border-pink-400',
      stats: 'Theo dõi trực tiếp các khu chuồng',
      features: ['Sơ đồ chuồng trực quan', 'Nhật ký cho ăn', 'Cân xuất chuồng', 'Cảnh báo sức khỏe']
    },
    {
      id: 'delivery',
      title: 'Điều phối Giao hàng',
      subtitle: 'Gộp đơn theo tuyến & xác nhận giao tận nơi',
      description: 'Xếp các đơn cùng tuyến lên xe tải, theo dõi lộ trình tài xế và tự động cộng sổ nợ ngay khi giao xong.',
      animIcon: 'truck',
      path: '/admin/delivery',
      badge: `${stats.activeTrips} chuyến đang chạy`,
      badgeColor: 'bg-sky-100 text-sky-800 border-sky-200',
      accentBorder: 'hover:border-sky-400',
      stats: `${stats.mismatchOrders} đơn lệch số lượng cần xử lý`,
      features: ['Gộp đơn cùng tuyến', 'Phân công tài xế', 'Cập nhật điểm giao', 'Đối soát hàng lệch']
    },
    {
      id: 'hr',
      title: 'Nhân sự & Tiền lương',
      subtitle: 'Chấm công ca làm, tính lương & thù lao xe',
      description: 'Ghi nhận buổi làm của anh em trại và cửa hàng, tự động tổng hợp lương tháng cùng tiền chuyến của tài xế.',
      animIcon: 'coin',
      path: '/admin/hr',
      badge: `${stats.staffCount} bảng lương`,
      badgeColor: 'bg-amber-100 text-amber-800 border-amber-200',
      accentBorder: 'hover:border-amber-400',
      stats: 'Chốt lương minh bạch hàng tháng',
      features: ['Chấm công nhanh', 'Phiếu lương rõ ràng', 'Thù lao theo chuyến', 'Phân quyền nhân viên']
    },
    {
      id: 'portal',
      title: 'Khách hàng & Cổng tra cứu',
      subtitle: 'Danh bạ hộ nuôi & trang tự xem công nợ',
      description: 'Khách mua cám có thể tự xem hành trình xe giao tới trại, đối chiếu hóa đơn và lịch sử trả tiền.',
      animIcon: 'star',
      path: '/admin/portal',
      badge: `${stats.customerCount} hộ/đại lý`,
      badgeColor: 'bg-emerald-100 text-emerald-800 border-emerald-200',
      accentBorder: 'hover:border-[#22C55E]',
      stats: 'Minh bạch hóa đơn & công nợ 24/7',
      features: ['Theo dõi xe giao cám', 'Chi tiết đơn hàng', 'Sao kê công nợ', 'Bảo mật từng tài khoản']
    }
  ].filter((ws) => canAccessPath(roleCode, ws.path));

  return (
    <div className="flex flex-col gap-6 max-w-[1500px] mx-auto pb-12 animate-pop">
      {/* Friendly Mascot Hero Banner */}
      <div className="relative overflow-hidden bg-gradient-to-br from-[#0B4E3A] via-[#0F6447] to-[#167956] text-white rounded-[32px] p-6 sm:p-8 shadow-soft border-2 border-[#187D59]">
        <div className="relative z-10 flex flex-col lg:flex-row lg:items-center justify-between gap-6">
          <div className="flex flex-col sm:flex-row sm:items-center gap-5">
            <div className="w-20 h-20 sm:w-24 sm:h-24 rounded-3xl bg-white/15 border-2 border-white/25 p-2 flex items-center justify-center shrink-0 animate-float shadow-lg">
              <img
                src="/Pigit_image.png"
                alt="Linh vật Pigit"
                className="w-full h-full object-contain"
              />
            </div>

            <div>
              <div className="inline-flex items-center gap-2 bg-white/15 px-3.5 py-1 rounded-full text-xs font-bold text-emerald-100 mb-2 border border-white/15">
                <AnimatedIcon name="fire" size={18} />
                <span>Dữ liệu đồng bộ trực tiếp với hệ thống</span>
              </div>
              <h2 className="heading-friendly text-2xl sm:text-3xl font-extrabold tracking-tight">
                Chào ngày mới, {firstName}!
              </h2>
              <p className="text-emerald-100/90 text-xs sm:text-sm mt-1 max-w-xl leading-relaxed">
                Hiện có <strong className="text-amber-300">{stats.pendingDrafts} phiếu nháp</strong> đang chờ duyệt và <strong className="text-emerald-200">{stats.activeTrips} chuyến xe cám</strong> đang giao. Chọn khu vực bên dưới để bắt đầu làm việc nhé!
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-3 shrink-0">
            {canAccessPath(roleCode, '/admin/pos') && (
              <Link to="/admin/pos" className="btn-duo-leaf px-5 py-3 text-xs sm:text-sm">
                <Plus size={17} strokeWidth={2.6} />
                <span>Bán cám &amp; Ghi nợ ngay</span>
              </Link>
            )}
            {canOpenMainLedger && (
              <Link
                to="/admin"
                className="px-5 py-3 rounded-2xl bg-white text-[#0B4E3A] hover:bg-emerald-50 font-extrabold text-xs sm:text-sm shadow-[0_3px_0_0_#CBE4D5] active:translate-y-[2px] transition-all flex items-center gap-2"
              >
                <span>Mở Sổ chính</span>
                <ArrowRight size={16} />
              </Link>
            )}
          </div>
        </div>

        {/* Quick Daily Pulse Strip */}
        <div className="relative z-10 grid grid-cols-2 sm:grid-cols-4 gap-3 mt-6 pt-5 border-t border-white/15">
          <div className="bg-white/10 rounded-2xl px-4 py-3 flex items-center gap-3 border border-white/10">
            <AnimatedIcon name="money" size={28} />
            <div>
              <span className="text-[11px] text-emerald-200 block">Tổng dư nợ hiện tại</span>
              <span className="heading-friendly text-base sm:text-lg font-extrabold text-white">{formatVND(stats.totalDebt)}</span>
            </div>
          </div>
          <div className="bg-white/10 rounded-2xl px-4 py-3 flex items-center gap-3 border border-white/10">
            <AnimatedIcon name="package" size={28} />
            <div>
              <span className="text-[11px] text-emerald-200 block">Tổng tồn kho cám</span>
              <span className="heading-friendly text-base sm:text-lg font-extrabold text-white">{stats.totalStockBags.toLocaleString('vi-VN')} bao</span>
            </div>
          </div>
          <div className="bg-white/10 rounded-2xl px-4 py-3 flex items-center gap-3 border border-white/10">
            <AnimatedIcon name="pig" size={28} />
            <div>
              <span className="text-[11px] text-emerald-200 block">Đàn heo tại trại</span>
              <span className="heading-friendly text-base sm:text-lg font-extrabold text-white">{stats.totalPigs} con</span>
            </div>
          </div>
          <div className="bg-white/10 rounded-2xl px-4 py-3 flex items-center gap-3 border border-white/10">
            <AnimatedIcon name="trophy" size={28} />
            <div>
              <span className="text-[11px] text-emerald-200 block">Đã thu khách hàng</span>
              <span className="heading-friendly text-base sm:text-lg font-extrabold text-amber-300">{formatVND(stats.totalCollected)}</span>
            </div>
          </div>
        </div>
      </div>

      {/* Workspaces Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
        {workspaces.map((ws) => (
          <Link
            key={ws.id}
            to={ws.path}
            className={`group bg-white rounded-3xl p-6 border-2 border-[#DFEDE4] border-b-4 transition-all duration-200 flex flex-col justify-between hover:-translate-y-1 hover:shadow-soft ${ws.accentBorder}`}
          >
            <div>
              <div className="flex items-center justify-between mb-4">
                <div className="w-14 h-14 rounded-2xl bg-[#F2FAF5] border-2 border-[#D9ECE0] flex items-center justify-center group-hover:scale-110 transition-transform">
                  <AnimatedIcon name={ws.animIcon} size={36} />
                </div>
                <span className={`px-3 py-1 rounded-full text-[11px] font-extrabold border ${ws.badgeColor}`}>
                  {ws.badge}
                </span>
              </div>

              <h3 className="heading-friendly text-xl font-extrabold text-gray-900 group-hover:text-[#0B4E3A] transition-colors leading-snug">
                {ws.title}
              </h3>
              <p className="text-xs font-bold text-[#15803D] mt-0.5">{ws.subtitle}</p>
              <p className="text-xs text-gray-600 mt-2.5 leading-relaxed">{ws.description}</p>

              <div className="flex flex-wrap gap-1.5 mt-4">
                {ws.features.map((f, idx) => (
                  <span
                    key={idx}
                    className="bg-[#F6FBF8] text-[#1E4635] text-[11px] font-semibold px-2.5 py-1 rounded-xl border border-[#DFEDE4]"
                  >
                    {f}
                  </span>
                ))}
              </div>
            </div>

            <div className="pt-4 mt-5 border-t border-gray-100 flex items-center justify-between">
              <span className="text-[11px] text-gray-500 font-semibold truncate max-w-[210px]">
                {ws.stats}
              </span>
              <span className="text-xs font-extrabold text-[#15803D] flex items-center gap-1 group-hover:translate-x-1 transition-transform">
                <span>Mở ngay</span>
                <ArrowRight size={15} strokeWidth={2.5} />
              </span>
            </div>
          </Link>
        ))}
      </div>
    </div>
  );
};

export default MenuPage;
