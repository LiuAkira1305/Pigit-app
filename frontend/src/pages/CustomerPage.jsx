import React, { useState } from 'react';
import {
  Users,
  Search,
  Plus,
  Phone,
  MapPin,
  CreditCard,
  ShieldAlert,
  CheckCircle2,
  FileText,
  TrendingUp,
  UserCheck,
  AlertTriangle,
  Edit3,
  X
} from 'lucide-react';

const initialCustomers = [
  {
    id: 'KH-0101',
    name: 'Lê Văn Hùng',
    phone: '0905 214 387',
    address: 'Thôn 3, Hòa Phong, Hòa Vang',
    tier: 'Trại vệ tinh / Gia công',
    creditLimit: 80000000, // theta_u
    currentDebt: 54650000, // L_u(t)
    totalPaid: 142000000,
    hasPortalAccount: true,
    isActive: true,
    note: 'Nuôi 3 chuồng heo thịt, xuất lứa định kỳ tháng 12 ÂL',
    purchases: [
      { code: 'CP-551', name: 'CP 551 (25kg)', totalBags: 140, totalKg: 3500 },
      { code: 'AC-9104', name: 'Anco 9104 (25kg)', totalBags: 85, totalKg: 2125 }
    ],
    recentLedgers: [
      { id: 'SC-1184', date: '26/09 ÂL · 04/11', type: 'DEBT', source: 'Nguồn A', amount: 13650000, desc: '20 bao CP 551 · 10 bao Anco 9104' },
      { id: 'SC-1140', date: '18/09 ÂL · 27/10', type: 'PAYMENT', source: 'Tính sổ', amount: -20000000, desc: 'Thanh toán tiền mặt đợt 1' },
      { id: 'SC-1102', date: '05/09 ÂL · 14/10', type: 'DEBT', source: 'Nguồn B', amount: 31000000, desc: '60 bao Cargill 566 (Chuyến CH-0899)' }
    ]
  },
  {
    id: 'KH-0102',
    name: 'Phạm Thị Lan',
    phone: '0914 882 190',
    address: 'Gần cầu Hào Lễ, Điện Thọ',
    tier: 'Đại lý cấp 1 (VIP)',
    creditLimit: 150000000,
    currentDebt: 146800000, // 97.8% of theta_u -> Near limit warning!
    totalPaid: 390000000,
    hasPortalAccount: true,
    isActive: true,
    note: 'Đại lý phân phối khu vực Điện Bàn, thanh toán mỗi đầu tháng',
    purchases: [
      { code: 'CG-566', name: 'Cargill 566 (40kg)', totalBags: 320, totalKg: 12800 },
      { code: 'CP-551', name: 'CP 551 (25kg)', totalBags: 210, totalKg: 5250 }
    ],
    recentLedgers: [
      { id: 'SC-1183', date: '26/09 ÂL · 04/11', type: 'DEBT', source: 'Nguồn B', amount: 20800000, desc: '40 bao Cargill 566 · Chuyến CH-0912' },
      { id: 'SC-1155', date: '20/09 ÂL · 29/10', type: 'DEBT', source: 'Nguồn A', amount: 48000000, desc: '100 bao CP 551' }
    ]
  },
  {
    id: 'KH-0103',
    name: 'Võ Minh Tuấn',
    phone: '0983 115 602',
    address: 'Xóm Đông, Điện Thọ, Điện Bàn',
    tier: 'Hộ chăn nuôi lẻ',
    creditLimit: 40000000,
    currentDebt: 18500000,
    totalPaid: 65000000,
    hasPortalAccount: false, // Đặt qua điện thoại, chưa gắn user_id
    isActive: true,
    note: 'Khách gọi điện đặt hàng trực tiếp, trả tiền mặt cho Shipper hoặc tại quầy',
    purchases: [
      { code: 'DH-7602', name: 'De Heus 7602 (25kg)', totalBags: 60, totalKg: 1500 }
    ],
    recentLedgers: [
      { id: 'SC-1182', date: '25/09 ÂL · 03/11', type: 'PAYMENT', source: 'Tính sổ', amount: -15000000, desc: 'Trả nợ tiền mặt tại cửa hàng' }
    ]
  },
  {
    id: 'KH-0104',
    name: 'Nguyễn Thị Hoa',
    phone: '0935 719 404',
    address: 'Thôn Phong Nam, Hòa Châu',
    tier: 'Trại vệ tinh / Gia công',
    creditLimit: 60000000,
    currentDebt: 64480000, // Exceeded theta_u!
    totalPaid: 82000000,
    hasPortalAccount: true,
    isActive: true,
    note: 'Đã vượt hạn mức tín dụng 4.480.000đ - Cần Admin duyệt nếu mua thêm',
    purchases: [
      { code: 'CP-551', name: 'CP 551 (25kg)', totalBags: 115, totalKg: 2875 },
      { code: 'JF-102', name: 'Japfa 102 (25kg)', totalBags: 45, totalKg: 1125 }
    ],
    recentLedgers: [
      { id: 'SC-1181', date: '25/09 ÂL · 03/11', type: 'DEBT', source: 'Admin · Lệch SL', amount: 11480000, desc: '28/30 bao CP 551 (Bút toán xử lý lệch)' }
    ]
  }
];

const formatVND = (val) => new Intl.NumberFormat('vi-VN').format(Math.abs(Math.round(val))) + 'đ';

const CustomerPage = () => {
  const [customers, setCustomers] = useState(initialCustomers);
  const [selectedCustomer, setSelectedCustomer] = useState(initialCustomers[0]);
  const [searchQuery, setSearchQuery] = useState('');
  const [filterType, setFilterType] = useState('ALL');
  const [showAddModal, setShowAddModal] = useState(false);
  const [showLimitModal, setShowLimitModal] = useState(false);
  const [newLimit, setNewLimit] = useState(selectedCustomer.creditLimit);
  const [toast, setToast] = useState('');

  const [newCust, setNewCust] = useState({
    name: '',
    phone: '',
    address: '',
    tier: 'Hộ chăn nuôi lẻ',
    creditLimit: 50000000,
    note: ''
  });

  const triggerToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(''), 3000);
  };

  const filteredCustomers = customers.filter((c) => {
    const matchSearch = c.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
      c.phone.includes(searchQuery) ||
      c.address.toLowerCase().includes(searchQuery.toLowerCase());
    const ratio = c.currentDebt / c.creditLimit;
    const matchFilter =
      filterType === 'ALL' ||
      (filterType === 'OVER_LIMIT' && ratio >= 0.9) ||
      (filterType === 'PORTAL' && c.hasPortalAccount);
    return matchSearch && matchFilter;
  });

  const handleUpdateLimit = (e) => {
    e.preventDefault();
    const updatedList = customers.map((c) =>
      c.id === selectedCustomer.id ? { ...c, creditLimit: Number(newLimit) } : c
    );
    setCustomers(updatedList);
    setSelectedCustomer({ ...selectedCustomer, creditLimit: Number(newLimit) });
    setShowLimitModal(false);
    triggerToast(`Đã cập nhật hạn mức tín dụng θ cho khách hàng ${selectedCustomer.name}!`);
  };

  const handleAddCustomer = (e) => {
    e.preventDefault();
    if (!newCust.name || !newCust.phone) return;
    const created = {
      id: `KH-010${customers.length + 1}`,
      ...newCust,
      currentDebt: 0,
      totalPaid: 0,
      hasPortalAccount: false,
      isActive: true,
      purchases: [],
      recentLedgers: []
    };
    setCustomers([created, ...customers]);
    setSelectedCustomer(created);
    setShowAddModal(false);
    triggerToast(`Đã tạo hồ sơ khách hàng ${created.name} thành công!`);
  };

  const debtRatio = Math.round((selectedCustomer.currentDebt / selectedCustomer.creditLimit) * 100);

  return (
    <div className="space-y-6">
      {toast && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#0B4E3A] text-white px-5 py-3.5 rounded-2xl shadow-xl border border-emerald-400/30 flex items-center gap-3 text-xs font-bold">
          <CheckCircle2 size={18} className="text-emerald-300" />
          <span>{toast}</span>
        </div>
      )}

      {/* 4 KPI Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-[#0B4E3A] text-white rounded-2xl p-5 shadow-xs flex items-center justify-between">
          <div>
            <p className="text-xs text-emerald-200/90 font-semibold">Tổng hồ sơ khách hàng</p>
            <p className="text-[26px] font-black tracking-tight mt-1">142 hộ/đại lý</p>
            <span className="text-[11px] text-emerald-300 mt-1 block">
              116 tài khoản tự tra cứu Portal
            </span>
          </div>
          <div className="w-11 h-11 rounded-xl bg-white/10 flex items-center justify-center">
            <Users size={22} />
          </div>
        </div>

        <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-xs flex items-center justify-between">
          <div>
            <p className="text-xs text-gray-400 font-semibold">Tổng dư nợ phải thu (`v_customer_balances`)</p>
            <p className="text-[24px] font-black text-gray-900 tracking-tight mt-1">1.284.500.000đ</p>
            <span className="text-[11px] text-emerald-700 font-semibold mt-1 block">
              Khớp 100% với Sổ chính
            </span>
          </div>
          <div className="w-11 h-11 rounded-xl bg-[#EEF6F2] text-[#0B4E3A] flex items-center justify-center">
            <CreditCard size={22} />
          </div>
        </div>

        <div className="bg-white rounded-2xl p-5 border border-amber-200/80 shadow-xs flex items-center justify-between">
          <div>
            <p className="text-xs text-amber-700 font-bold">Chạm / Vượt hạn mức tín dụng &theta;_u</p>
            <p className="text-[26px] font-black text-amber-600 tracking-tight mt-1">9 khách</p>
            <span className="text-[11px] text-amber-700 font-semibold mt-1 block">
              Tự động chặn ghi nợ mới ở POS
            </span>
          </div>
          <div className="w-11 h-11 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center">
            <ShieldAlert size={22} />
          </div>
        </div>

        <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-xs flex items-center justify-between">
          <div>
            <p className="text-xs text-gray-400 font-semibold">Tổng tiền khách đã thanh toán</p>
            <p className="text-[24px] font-black text-emerald-700 tracking-tight mt-1">3.679.000.000đ</p>
            <span className="text-[11px] text-gray-500 mt-1 block">
              Không tính bút toán điều chỉnh
            </span>
          </div>
          <div className="w-11 h-11 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center">
            <TrendingUp size={22} />
          </div>
        </div>
      </div>

      {/* Main Master-Detail View: Customer List (7 cols) + Customer Profile & Credit Limit Inspector (5 cols) */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        {/* Left: Customer List (STT 11a) */}
        <div className="lg:col-span-7 bg-white rounded-2xl border border-gray-100 shadow-xs p-5">
          <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
            <div className="flex items-center gap-1.5 bg-[#F7FAF8] p-1 rounded-xl border border-gray-200">
              {[
                { id: 'ALL', label: 'Tất cả (142)' },
                { id: 'OVER_LIMIT', label: 'Sắp/Vượt hạn mức θ' },
                { id: 'PORTAL', label: 'Đã cấp App Portal' }
              ].map((t) => (
                <button
                  key={t.id}
                  onClick={() => setFilterType(t.id)}
                  className={`px-3 py-1.5 rounded-lg text-xs font-bold transition-all cursor-pointer ${
                    filterType === t.id ? 'bg-[#0B4E3A] text-white' : 'text-gray-600 hover:text-gray-900'
                  }`}
                >
                  {t.label}
                </button>
              ))}
            </div>

            <div className="flex items-center gap-2">
              <div className="relative w-48">
                <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" />
                <input
                  type="text"
                  placeholder="Tìm tên, SĐT, thôn xã..."
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  className="w-full pl-8 pr-3 py-1.5 rounded-xl border border-gray-200 text-xs focus:outline-none focus:border-[#0B4E3A]"
                />
              </div>
              <button
                onClick={() => setShowAddModal(true)}
                className="px-3.5 py-2 rounded-xl bg-[#0B4E3A] hover:bg-[#18684F] text-white text-xs font-bold flex items-center gap-1.5 cursor-pointer"
              >
                <Plus size={15} /> Thêm khách
              </button>
            </div>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-[#F7FAF8] text-gray-400 font-bold uppercase border-y border-gray-100">
                <tr>
                  <th className="py-3 px-3">Khách hàng & Địa chỉ</th>
                  <th className="py-3 px-3">Hạng & Portal</th>
                  <th className="py-3 px-3 text-right">Dư nợ hiện tại L_u(t)</th>
                  <th className="py-3 px-3 text-right">Hạn mức &theta;_u</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {filteredCustomers.map((c) => {
                  const pct = Math.round((c.currentDebt / c.creditLimit) * 100);
                  const isExceeded = c.currentDebt > c.creditLimit;
                  const isWarning = pct >= 85 && !isExceeded;
                  return (
                    <tr
                      key={c.id}
                      onClick={() => {
                        setSelectedCustomer(c);
                        setNewLimit(c.creditLimit);
                      }}
                      className={`cursor-pointer transition-colors ${
                        selectedCustomer.id === c.id
                          ? 'bg-[#EEF6F2]/80 border-l-4 border-l-[#0B4E3A]'
                          : 'hover:bg-gray-50'
                      }`}
                    >
                      <td className="py-3.5 px-3">
                        <p className="font-bold text-gray-900">{c.name}</p>
                        <p className="text-[11px] text-gray-500">{c.phone} · {c.address}</p>
                      </td>
                      <td className="py-3.5 px-3">
                        <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-[#EEF6F2] text-[#0B4E3A] block w-fit">
                          {c.tier}
                        </span>
                        <span className="text-[10px] text-gray-400 mt-0.5 block">
                          {c.hasPortalAccount ? '✓ Có tài khoản Portal' : 'Đặt qua ĐT (Chưa có TK)'}
                        </span>
                      </td>
                      <td className="py-3.5 px-3 text-right">
                        <p className={`font-black text-sm ${isExceeded ? 'text-rose-600' : isWarning ? 'text-amber-600' : 'text-gray-900'}`}>
                          {formatVND(c.currentDebt)}
                        </p>
                        <span className={`text-[10px] font-bold ${isExceeded ? 'text-rose-600' : isWarning ? 'text-amber-600' : 'text-emerald-600'}`}>
                          {pct}% hạn mức
                        </span>
                      </td>
                      <td className="py-3.5 px-3 text-right font-semibold text-gray-600">
                        {formatVND(c.creditLimit)}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>

        {/* Right: Customer Detail Page Inspector (STT 11b) */}
        <div className="lg:col-span-5 bg-white rounded-2xl border border-gray-100 shadow-xs p-5 space-y-5">
          <div className="flex items-start justify-between pb-4 border-b border-gray-100">
            <div className="flex items-center gap-3">
              <div className="w-12 h-12 rounded-2xl bg-[#0B4E3A] text-white font-black text-base flex items-center justify-center shrink-0">
                {selectedCustomer.name.split(' ').slice(-2).map(w => w[0]).join('')}
              </div>
              <div>
                <div className="flex items-center gap-2">
                  <h2 className="text-base font-black text-gray-900">{selectedCustomer.name}</h2>
                  <span className="text-[11px] font-bold text-gray-400">{selectedCustomer.id}</span>
                </div>
                <p className="text-xs text-gray-500 flex items-center gap-1 mt-0.5">
                  <Phone size={12} /> {selectedCustomer.phone} · <MapPin size={12} /> {selectedCustomer.address}
                </p>
              </div>
            </div>
            <button
              onClick={() => setShowLimitModal(true)}
              className="px-3 py-1.5 rounded-xl bg-[#EEF6F2] hover:bg-emerald-100 text-[#0B4E3A] text-xs font-bold flex items-center gap-1 cursor-pointer shrink-0"
            >
              <Edit3 size={13} /> Sửa &theta;_u
            </button>
          </div>

          {/* Credit Limit Gauge Box (Eq. 2.11) */}
          <div className={`p-4 rounded-2xl border space-y-2.5 ${
            debtRatio > 100
              ? 'bg-rose-50/70 border-rose-200'
              : debtRatio >= 85
                ? 'bg-amber-50/70 border-amber-200'
                : 'bg-[#F7FAF8] border-gray-100'
          }`}>
            <div className="flex items-center justify-between text-xs">
              <span className="font-bold text-gray-700">Kiểm soát Trần Tín Dụng (&theta;_u - Eq. 2.11)</span>
              <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                debtRatio > 100
                  ? 'bg-rose-600 text-white'
                  : debtRatio >= 85
                    ? 'bg-amber-500 text-white'
                    : 'bg-[#0B4E3A] text-white'
              }`}>
                Đã dùng {debtRatio}% hạn mức
              </span>
            </div>

            <div className="grid grid-cols-3 gap-2 pt-1">
              <div>
                <span className="text-[10px] text-gray-500 block">Dư nợ hiện tại L_u(t)</span>
                <span className="text-sm font-black text-gray-900">{formatVND(selectedCustomer.currentDebt)}</span>
              </div>
              <div>
                <span className="text-[10px] text-gray-500 block">Trần tín dụng &theta;_u</span>
                <span className="text-sm font-black text-[#0B4E3A]">{formatVND(selectedCustomer.creditLimit)}</span>
              </div>
              <div>
                <span className="text-[10px] text-gray-500 block">Hạn mức còn lại</span>
                <span className={`text-sm font-black ${selectedCustomer.creditLimit - selectedCustomer.currentDebt < 0 ? 'text-rose-600' : 'text-emerald-700'}`}>
                  {selectedCustomer.creditLimit - selectedCustomer.currentDebt < 0
                    ? `Vượt ${formatVND(selectedCustomer.currentDebt - selectedCustomer.creditLimit)}`
                    : formatVND(selectedCustomer.creditLimit - selectedCustomer.currentDebt)}
                </span>
              </div>
            </div>

            <div className="w-full h-2.5 bg-white rounded-full overflow-hidden border border-gray-200">
              <div
                className={`h-full rounded-full transition-all ${
                  debtRatio > 100 ? 'bg-rose-600' : debtRatio >= 85 ? 'bg-amber-500' : 'bg-[#0B4E3A]'
                }`}
                style={{ width: `${Math.min(100, debtRatio)}%` }}
              />
            </div>
          </div>

          {/* Purchased Feed Summary (`v_customer_purchases`) */}
          <div>
            <h3 className="text-xs font-bold text-gray-400 uppercase tracking-wider mb-2.5">
              Sản lượng cám đã mua (`v_customer_purchases`)
            </h3>
            <div className="grid grid-cols-2 gap-2.5">
              {selectedCustomer.purchases.map((p) => (
                <div key={p.code} className="p-3 rounded-xl bg-[#F7FAF8] border border-gray-100 text-xs">
                  <p className="font-bold text-[#0B4E3A]">{p.name}</p>
                  <p className="text-sm font-black text-gray-900 mt-0.5">{p.totalBags} bao</p>
                  <span className="text-[10px] text-gray-400">Tổng khối lượng: {p.totalKg.toLocaleString('vi-VN')} kg</span>
                </div>
              ))}
            </div>
          </div>

          {/* Recent Ledger Entries for this customer */}
          <div>
            <h3 className="text-xs font-bold text-gray-400 uppercase tracking-wider mb-2.5">
              Lịch sử Sổ chính gần nhất (`main_ledgers`)
            </h3>
            <div className="space-y-2">
              {selectedCustomer.recentLedgers.map((l) => (
                <div key={l.id} className="p-3 rounded-xl border border-gray-100 flex items-center justify-between text-xs">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-bold text-gray-900">{l.id}</span>
                      <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-[#EEF6F2] text-[#0B4E3A]">
                        {l.source}
                      </span>
                    </div>
                    <p className="text-[11px] text-gray-500 mt-0.5">{l.desc}</p>
                  </div>
                  <div className="text-right">
                    <p className={`font-black ${l.type === 'PAYMENT' ? 'text-emerald-600' : 'text-gray-900'}`}>
                      {l.type === 'PAYMENT' ? `-${formatVND(l.amount)}` : `+${formatVND(l.amount)}`}
                    </p>
                    <span className="text-[10px] text-gray-400">{l.date}</span>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>

      {/* Modal Điều chỉnh hạn mức tín dụng theta_u */}
      {showLimitModal && (
        <div className="fixed inset-0 z-50 bg-black/40 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl border border-gray-100 shadow-2xl max-w-md w-full p-6 space-y-4">
            <div className="flex items-center justify-between pb-3 border-b border-gray-100">
              <h3 className="text-base font-bold text-gray-900">Cấu hình Hạn mức Tín dụng (&theta;_u)</h3>
              <button onClick={() => setShowLimitModal(false)} className="text-gray-400 hover:text-gray-600">
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleUpdateLimit} className="space-y-4 text-xs">
              <div className="p-3.5 rounded-xl bg-[#EEF6F2] text-[#0B4E3A]">
                Khách hàng: <strong>{selectedCustomer.name}</strong> · Dư nợ hiện tại: <strong>{formatVND(selectedCustomer.currentDebt)}</strong>
              </div>
              <div>
                <label className="block font-bold text-gray-700 mb-1">Trần tín dụng tối đa cho phép (&theta;_u - VNĐ)</label>
                <input
                  type="number"
                  step="1000000"
                  value={newLimit}
                  onChange={(e) => setNewLimit(e.target.value)}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-gray-200 text-sm font-black text-[#0B4E3A]"
                />
              </div>
              <div className="flex gap-2 pt-2">
                <button type="button" onClick={() => setShowLimitModal(false)} className="flex-1 py-2.5 rounded-xl border border-gray-200 font-bold text-gray-600">
                  Hủy
                </button>
                <button type="submit" className="flex-1 py-2.5 rounded-xl bg-[#0B4E3A] text-white font-bold">
                  Lưu hạn mức &theta;_u
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Thêm Khách Hàng */}
      {showAddModal && (
        <div className="fixed inset-0 z-50 bg-black/40 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl border border-gray-100 shadow-2xl max-w-md w-full p-6 space-y-4">
            <div className="flex items-center justify-between pb-3 border-b border-gray-100">
              <h3 className="text-base font-bold text-gray-900">Tạo Hồ Sơ Khách Hàng Mới (`customers`)</h3>
              <button onClick={() => setShowAddModal(false)} className="text-gray-400 hover:text-gray-600">
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleAddCustomer} className="space-y-3.5 text-xs">
              <div>
                <label className="block font-bold text-gray-700 mb-1">Họ và tên chủ trại / đại lý</label>
                <input
                  type="text"
                  required
                  value={newCust.name}
                  onChange={(e) => setNewCust({ ...newCust, name: e.target.value })}
                  placeholder="VD: Trần Văn Nam"
                  className="w-full px-3.5 py-2 rounded-xl border border-gray-200"
                />
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Số điện thoại</label>
                  <input
                    type="text"
                    required
                    value={newCust.phone}
                    onChange={(e) => setNewCust({ ...newCust, phone: e.target.value })}
                    placeholder="0905 xxx xxx"
                    className="w-full px-3.5 py-2 rounded-xl border border-gray-200"
                  />
                </div>
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Hạn mức tín dụng &theta;_u</label>
                  <input
                    type="number"
                    value={newCust.creditLimit}
                    onChange={(e) => setNewCust({ ...newCust, creditLimit: Number(e.target.value) })}
                    className="w-full px-3.5 py-2 rounded-xl border border-gray-200 font-bold text-[#0B4E3A]"
                  />
                </div>
              </div>
              <div>
                <label className="block font-bold text-gray-700 mb-1">Địa chỉ giao hàng tự do (`address_text`)</label>
                <input
                  type="text"
                  required
                  value={newCust.address}
                  onChange={(e) => setNewCust({ ...newCust, address: e.target.value })}
                  placeholder="Thôn, xã, đặc điểm nhận diện đường vào trại..."
                  className="w-full px-3.5 py-2 rounded-xl border border-gray-200"
                />
              </div>
              <div className="flex gap-2 pt-2">
                <button type="button" onClick={() => setShowAddModal(false)} className="flex-1 py-2.5 rounded-xl border border-gray-200 font-bold text-gray-600">
                  Hủy
                </button>
                <button type="submit" className="flex-1 py-2.5 rounded-xl bg-[#0B4E3A] text-white font-bold">
                  Lưu hồ sơ khách
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default CustomerPage;

