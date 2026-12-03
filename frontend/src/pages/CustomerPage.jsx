import React, { useState, useEffect, useCallback } from 'react';
import {
  Search,
  Plus,
  Phone,
  MapPin,
  CheckCircle2,
  Edit3,
  X
} from 'lucide-react';
import AnimatedIcon from '../components/common/AnimatedIcon';
import { apiFetch, getCurrentUser } from '../services/api';

const formatVND = (val) => new Intl.NumberFormat('vi-VN').format(Math.abs(Math.round(Number(val) || 0))) + 'đ';

const sourceLabel = (src) => {
  switch (src) {
    case 'DRAFT_APPROVED': return 'Tại quầy';
    case 'DELIVERY_SUCCESS': return 'Xe giao';
    case 'ADMIN_DIRECT': return 'Ghi trực tiếp';
    case 'ADJUSTMENT': return 'Điều chỉnh';
    default: return src || 'Sổ chính';
  }
};

const mapCustomer = (c) => ({
  rawId: c.customer_id,
  id: `KH-${String(c.customer_id).padStart(4, '0')}`,
  name: c.full_name,
  phone: c.phone || '',
  address: c.address_text || '',
  tier: c.tier || 'Hộ chăn nuôi lẻ',
  creditLimit: Number(c.credit_limit || 50000000),
  currentDebt: Number(c.current_debt || 0),
  totalPaid: Number(c.total_paid || 0),
  hasPortalAccount: Boolean(c.user_id),
  isActive: Boolean(c.is_active),
  note: c.note || '',
  purchases: (c.purchases || []).map((p) => ({
    code: p.product_code,
    name: p.product_name,
    totalBags: Number(p.total_qty || 0),
    totalKg: Number(p.total_weight_kg || 0)
  })),
  recentLedgers: (c.recentLedgers || []).map((l) => ({
    id: `SC-${l.ledger_id}`,
    date: l.transaction_date || '',
    type: l.transaction_type,
    source: sourceLabel(l.source_type),
    amount: Number(l.amount || 0),
    desc: l.note || ''
  }))
});

const CustomerPage = () => {
  const user = getCurrentUser();
  const isAdmin = user?.roleCode === 'ADMIN';
  const canAdd = ['ADMIN', 'SENIOR_STAFF'].includes(user?.roleCode);

  const [customers, setCustomers] = useState([]);
  const [selectedId, setSelectedId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [searchQuery, setSearchQuery] = useState('');
  const [filterType, setFilterType] = useState('ALL');
  const [showAddModal, setShowAddModal] = useState(false);
  const [showLimitModal, setShowLimitModal] = useState(false);
  const [newLimit, setNewLimit] = useState(50000000);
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
    setTimeout(() => setToast(''), 3200);
  };

  const loadCustomers = useCallback(async () => {
    try {
      setLoading(true);
      const data = await apiFetch('/customers');
      const mapped = (data || []).map(mapCustomer);
      setCustomers(mapped);
      setSelectedId((prev) => (prev && mapped.some((m) => m.rawId === prev) ? prev : mapped[0]?.rawId || null));
    } catch (err) {
      triggerToast(err.message || 'Không tải được danh sách khách hàng.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadCustomers();
  }, [loadCustomers]);

  const selectedCustomer = customers.find((c) => c.rawId === selectedId) || customers[0] || null;

  const filteredCustomers = customers.filter((c) => {
    const q = searchQuery.toLowerCase();
    const matchSearch = c.name.toLowerCase().includes(q) ||
      c.phone.toLowerCase().includes(q) ||
      c.address.toLowerCase().includes(q);
    const ratio = c.creditLimit > 0 ? c.currentDebt / c.creditLimit : 0;
    const matchFilter =
      filterType === 'ALL' ||
      (filterType === 'OVER_LIMIT' && ratio >= 0.85) ||
      (filterType === 'PORTAL' && c.hasPortalAccount);
    return matchSearch && matchFilter;
  });

  const handleUpdateLimit = async (e) => {
    e.preventDefault();
    if (!selectedCustomer) return;
    try {
      await apiFetch(`/customers/${selectedCustomer.rawId}/credit-limit`, {
        method: 'PATCH',
        body: JSON.stringify({ creditLimit: Number(newLimit) })
      });
      setShowLimitModal(false);
      triggerToast(`Đã cập nhật hạn mức nợ mới cho ${selectedCustomer.name}!`);
      await loadCustomers();
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const handleAddCustomer = async (e) => {
    e.preventDefault();
    if (!newCust.name || !newCust.phone) return;
    try {
      const res = await apiFetch('/customers', {
        method: 'POST',
        body: JSON.stringify(newCust)
      });
      setShowAddModal(false);
      setNewCust({ name: '', phone: '', address: '', tier: 'Hộ chăn nuôi lẻ', creditLimit: 50000000, note: '' });
      triggerToast(res.message || 'Đã thêm khách hàng thành công!');
      await loadCustomers();
      if (res.customerId) setSelectedId(res.customerId);
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const totalDebt = customers.reduce((s, c) => s + c.currentDebt, 0);
  const totalPaid = customers.reduce((s, c) => s + c.totalPaid, 0);
  const portalCount = customers.filter((c) => c.hasPortalAccount).length;
  const warningCount = customers.filter((c) => c.creditLimit > 0 && c.currentDebt / c.creditLimit >= 0.85).length;
  const debtRatio = selectedCustomer && selectedCustomer.creditLimit > 0
    ? Math.round((selectedCustomer.currentDebt / selectedCustomer.creditLimit) * 100)
    : 0;

  return (
    <div className="space-y-6 animate-pop">
      {toast && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#0B4E3A] text-white px-5 py-3.5 rounded-2xl shadow-xl border border-emerald-400/30 flex items-center gap-3 text-xs font-bold">
          <CheckCircle2 size={18} className="text-emerald-300" />
          <span>{toast}</span>
        </div>
      )}

      {/* 4 KPI Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-gradient-to-br from-[#0B4E3A] to-[#136B4E] text-white rounded-3xl p-5 shadow-soft flex items-center justify-between">
          <div>
            <p className="text-xs text-emerald-100 font-bold">Tổng số khách hàng</p>
            <p className="heading-friendly text-[28px] font-extrabold tracking-tight mt-1">{customers.length} hộ/đại lý</p>
            <span className="text-[11px] text-emerald-200 mt-1 block">
              {portalCount} hộ đã có tài khoản tự tra cứu
            </span>
          </div>
          <div className="w-12 h-12 rounded-2xl bg-white/15 flex items-center justify-center">
            <AnimatedIcon name="heart" size={28} />
          </div>
        </div>

        <div className="card-friendly p-5 flex items-center justify-between">
          <div>
            <p className="text-xs text-gray-500 font-bold">Tổng công nợ phải thu</p>
            <p className="heading-friendly text-[26px] font-extrabold text-gray-900 tracking-tight mt-1">{formatVND(totalDebt)}</p>
            <span className="text-[11px] text-emerald-700 font-semibold mt-1 block">
              Khớp 100% với Sổ chính
            </span>
          </div>
          <div className="w-12 h-12 rounded-2xl bg-[#EEF8F2] flex items-center justify-center">
            <AnimatedIcon name="money" size={28} />
          </div>
        </div>

        <div className="card-friendly p-5 border-amber-200 flex items-center justify-between">
          <div>
            <p className="text-xs text-amber-700 font-bold">Sắp chạm / Vượt hạn mức nợ</p>
            <p className="heading-friendly text-[28px] font-extrabold text-amber-600 tracking-tight mt-1">{warningCount} khách</p>
            <span className="text-[11px] text-amber-700 font-semibold mt-1 block">
              Tự động nhắc khi lên đơn mới
            </span>
          </div>
          <div className="w-12 h-12 rounded-2xl bg-amber-50 flex items-center justify-center">
            <AnimatedIcon name="warning" size={28} />
          </div>
        </div>

        <div className="card-friendly p-5 flex items-center justify-between">
          <div>
            <p className="text-xs text-gray-500 font-bold">Tổng tiền khách đã trả</p>
            <p className="heading-friendly text-[26px] font-extrabold text-[#15803D] tracking-tight mt-1">{formatVND(totalPaid)}</p>
            <span className="text-[11px] text-gray-500 mt-1 block">
              Ghi nhận từ các phiếu thanh toán
            </span>
          </div>
          <div className="w-12 h-12 rounded-2xl bg-emerald-50 flex items-center justify-center">
            <AnimatedIcon name="trophy" size={28} />
          </div>
        </div>
      </div>

      {/* Main Master-Detail View */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        <div className="lg:col-span-7 card-friendly p-5">
          <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
            <div className="flex flex-wrap items-center gap-1.5 bg-[#F4FAF6] p-1 rounded-2xl border border-[#DFEDE4]">
              {[
                { id: 'ALL', label: `Tất cả (${customers.length})` },
                { id: 'OVER_LIMIT', label: 'Sắp / Vượt hạn mức' },
                { id: 'PORTAL', label: 'Có tài khoản tra cứu' }
              ].map((t) => (
                <button
                  key={t.id}
                  onClick={() => setFilterType(t.id)}
                  className={`px-3 py-1.5 rounded-xl text-xs font-bold transition-all cursor-pointer ${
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
                  className="w-full pl-8 pr-3 py-1.5 rounded-xl border-2 border-gray-200 text-xs focus:outline-none focus:border-[#22C55E]"
                />
              </div>
              {canAdd && (
                <button
                  onClick={() => setShowAddModal(true)}
                  className="btn-duo-leaf px-3.5 py-2 text-xs"
                >
                  <Plus size={15} strokeWidth={2.5} /> Thêm khách
                </button>
              )}
            </div>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-[#F6FBF8] text-gray-400 font-extrabold uppercase border-y border-gray-100">
                <tr>
                  <th className="py-3 px-3">Khách hàng &amp; Địa chỉ</th>
                  <th className="py-3 px-3">Nhóm khách</th>
                  <th className="py-3 px-3 text-right">Đang nợ</th>
                  <th className="py-3 px-3 text-right">Hạn mức nợ</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {loading && (
                  <tr>
                    <td colSpan={4} className="py-8 text-center text-gray-400 font-semibold">
                      Đang tải danh bạ khách hàng từ cơ sở dữ liệu...
                    </td>
                  </tr>
                )}
                {!loading && filteredCustomers.length === 0 && (
                  <tr>
                    <td colSpan={4} className="py-8 text-center text-gray-400 font-semibold">
                      Không tìm thấy khách hàng phù hợp.
                    </td>
                  </tr>
                )}
                {filteredCustomers.map((c) => {
                  const pct = c.creditLimit > 0 ? Math.round((c.currentDebt / c.creditLimit) * 100) : 0;
                  const isExceeded = c.currentDebt > c.creditLimit;
                  const isWarning = pct >= 85 && !isExceeded;
                  return (
                    <tr
                      key={c.rawId}
                      onClick={() => {
                        setSelectedId(c.rawId);
                        setNewLimit(c.creditLimit);
                      }}
                      className={`cursor-pointer transition-colors ${
                        selectedCustomer?.rawId === c.rawId
                          ? 'bg-[#EEF8F2] border-l-4 border-l-[#16A34A]'
                          : 'hover:bg-[#F8FCFA]'
                      }`}
                    >
                      <td className="py-3.5 px-3">
                        <p className="font-bold text-gray-900">{c.name}</p>
                        <p className="text-[11px] text-gray-500">{c.phone} · {c.address}</p>
                      </td>
                      <td className="py-3.5 px-3">
                        <span className="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-[#EEF6F2] text-[#0B4E3A] block w-fit">
                          {c.tier}
                        </span>
                        <span className="text-[10px] text-gray-400 mt-0.5 block">
                          {c.hasPortalAccount ? 'Đã cấp trang tra cứu' : 'Đặt hàng qua điện thoại'}
                        </span>
                      </td>
                      <td className="py-3.5 px-3 text-right">
                        <p className={`font-extrabold text-sm ${isExceeded ? 'text-rose-600' : isWarning ? 'text-amber-600' : 'text-gray-900'}`}>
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

        {/* Right: Customer Detail */}
        <div className="lg:col-span-5 card-friendly p-5 space-y-5">
          {!selectedCustomer ? (
            <p className="text-xs text-gray-400 text-center py-10">Chọn một khách hàng để xem chi tiết.</p>
          ) : (
            <>
              <div className="flex items-start justify-between pb-4 border-b border-gray-100">
                <div className="flex items-center gap-3">
                  <div className="w-12 h-12 rounded-2xl bg-[#0B4E3A] text-white font-extrabold text-base flex items-center justify-center shrink-0">
                    {selectedCustomer.name.split(' ').slice(-2).map((w) => w[0]).join('')}
                  </div>
                  <div>
                    <div className="flex items-center gap-2">
                      <h2 className="heading-friendly text-lg font-extrabold text-gray-900">{selectedCustomer.name}</h2>
                      <span className="text-[11px] font-bold text-gray-400">{selectedCustomer.id}</span>
                    </div>
                    <p className="text-xs text-gray-500 flex items-center gap-1 mt-0.5">
                      <Phone size={12} /> {selectedCustomer.phone} · <MapPin size={12} /> {selectedCustomer.address}
                    </p>
                  </div>
                </div>
                {isAdmin && (
                  <button
                    onClick={() => {
                      setNewLimit(selectedCustomer.creditLimit);
                      setShowLimitModal(true);
                    }}
                    className="btn-duo-soft px-3 py-1.5 text-xs shrink-0"
                  >
                    <Edit3 size={13} /> Chỉnh hạn mức
                  </button>
                )}
              </div>

              {/* Credit Limit Gauge Box */}
              <div className={`p-4 rounded-2xl border-2 space-y-2.5 ${
                debtRatio > 100
                  ? 'bg-rose-50/70 border-rose-200'
                  : debtRatio >= 85
                    ? 'bg-amber-50/70 border-amber-200'
                    : 'bg-[#F6FBF8] border-[#DFEDE4]'
              }`}>
                <div className="flex items-center justify-between text-xs">
                  <span className="font-extrabold text-gray-800">Tình hình hạn mức nợ</span>
                  <span className={`px-2.5 py-0.5 rounded-full text-[10px] font-bold ${
                    debtRatio > 100
                      ? 'bg-rose-600 text-white'
                      : debtRatio >= 85
                        ? 'bg-amber-500 text-white'
                        : 'bg-[#16A34A] text-white'
                  }`}>
                    Đã dùng {debtRatio}% hạn mức
                  </span>
                </div>

                <div className="grid grid-cols-3 gap-2 pt-1">
                  <div>
                    <span className="text-[10px] text-gray-500 block">Đang nợ</span>
                    <span className="text-sm font-extrabold text-gray-900">{formatVND(selectedCustomer.currentDebt)}</span>
                  </div>
                  <div>
                    <span className="text-[10px] text-gray-500 block">Hạn mức tối đa</span>
                    <span className="text-sm font-extrabold text-[#0B4E3A]">{formatVND(selectedCustomer.creditLimit)}</span>
                  </div>
                  <div>
                    <span className="text-[10px] text-gray-500 block">Còn được mua nợ</span>
                    <span className={`text-sm font-extrabold ${selectedCustomer.creditLimit - selectedCustomer.currentDebt < 0 ? 'text-rose-600' : 'text-[#15803D]'}`}>
                      {selectedCustomer.creditLimit - selectedCustomer.currentDebt < 0
                        ? `Vượt ${formatVND(selectedCustomer.currentDebt - selectedCustomer.creditLimit)}`
                        : formatVND(selectedCustomer.creditLimit - selectedCustomer.currentDebt)}
                    </span>
                  </div>
                </div>

                <div className="w-full h-3 bg-white rounded-full overflow-hidden border border-gray-200">
                  <div
                    className={`h-full rounded-full transition-all ${
                      debtRatio > 100 ? 'bg-rose-600' : debtRatio >= 85 ? 'bg-amber-500' : 'bg-[#22C55E]'
                    }`}
                    style={{ width: `${Math.min(100, debtRatio)}%` }}
                  />
                </div>
              </div>

              {/* Purchased Feed Summary */}
              <div>
                <h3 className="text-xs font-extrabold text-gray-400 uppercase tracking-wider mb-2.5">
                  Sản lượng cám đã mua
                </h3>
                {selectedCustomer.purchases.length === 0 ? (
                  <p className="text-xs text-gray-400 italic">Khách hàng chưa có đơn giao hoàn tất nào.</p>
                ) : (
                  <div className="grid grid-cols-2 gap-2.5">
                    {selectedCustomer.purchases.map((p) => (
                      <div key={p.code} className="p-3 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4] text-xs">
                        <p className="font-bold text-[#0B4E3A]">{p.name}</p>
                        <p className="heading-friendly text-base font-extrabold text-gray-900 mt-0.5">{p.totalBags} bao</p>
                        <span className="text-[10px] text-gray-500">Tổng khối lượng: {p.totalKg.toLocaleString('vi-VN')} kg</span>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              {/* Recent Ledger Entries */}
              <div>
                <h3 className="text-xs font-extrabold text-gray-400 uppercase tracking-wider mb-2.5">
                  Giao dịch gần đây trên Sổ chính
                </h3>
                <div className="space-y-2">
                  {selectedCustomer.recentLedgers.length === 0 && (
                    <p className="text-xs text-gray-400 italic">Chưa phát sinh giao dịch nào trên Sổ chính.</p>
                  )}
                  {selectedCustomer.recentLedgers.map((l) => (
                    <div key={l.id} className="p-3 rounded-2xl border border-gray-100 bg-[#FAFCFB] flex items-center justify-between text-xs">
                      <div>
                        <div className="flex items-center gap-2">
                          <span className="font-extrabold text-[#0B4E3A]">{l.id}</span>
                          <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-[#EEF6F2] text-[#0B4E3A]">
                            {l.source}
                          </span>
                        </div>
                        <p className="text-[11px] text-gray-500 mt-0.5">{l.desc}</p>
                      </div>
                      <div className="text-right">
                        <p className={`font-extrabold ${l.type === 'PAYMENT' ? 'text-[#16A34A]' : 'text-gray-900'}`}>
                          {l.type === 'PAYMENT' ? `-${formatVND(l.amount)}` : `+${formatVND(l.amount)}`}
                        </p>
                        <span className="text-[10px] text-gray-400">{l.date}</span>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            </>
          )}
        </div>
      </div>

      {/* Modal Điều chỉnh hạn mức nợ */}
      {showLimitModal && selectedCustomer && (
        <div className="fixed inset-0 z-50 bg-black/40 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl border-2 border-[#D7EAE0] shadow-2xl max-w-md w-full p-6 space-y-4 animate-pop">
            <div className="flex items-center justify-between pb-3 border-b border-gray-100">
              <h3 className="heading-friendly text-lg font-extrabold text-gray-900">Điều chỉnh hạn mức nợ tối đa</h3>
              <button onClick={() => setShowLimitModal(false)} className="text-gray-400 hover:text-gray-600 cursor-pointer">
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleUpdateLimit} className="space-y-4 text-xs">
              <div className="p-3.5 rounded-2xl bg-[#EEF8F2] text-[#0B4E3A] border border-[#CDE7D7]">
                Khách hàng: <strong>{selectedCustomer.name}</strong> · Đang nợ: <strong>{formatVND(selectedCustomer.currentDebt)}</strong>
              </div>
              <div>
                <label className="block font-bold text-gray-700 mb-1">Hạn mức nợ tối đa cho phép (VNĐ)</label>
                <input
                  type="number"
                  step="1000000"
                  value={newLimit}
                  onChange={(e) => setNewLimit(e.target.value)}
                  className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 text-sm font-extrabold text-[#0B4E3A] focus:border-[#22C55E] outline-none"
                />
              </div>
              <div className="flex gap-2 pt-2">
                <button type="button" onClick={() => setShowLimitModal(false)} className="flex-1 py-2.5 rounded-xl border border-gray-200 font-bold text-gray-600 cursor-pointer">
                  Hủy
                </button>
                <button type="submit" className="btn-duo-leaf flex-1 py-2.5 text-xs">
                  Lưu hạn mức mới
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Thêm Khách Hàng */}
      {showAddModal && (
        <div className="fixed inset-0 z-50 bg-black/40 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl border-2 border-[#D7EAE0] shadow-2xl max-w-md w-full p-6 space-y-4 animate-pop">
            <div className="flex items-center justify-between pb-3 border-b border-gray-100">
              <h3 className="heading-friendly text-lg font-extrabold text-gray-900">Thêm khách hàng mới</h3>
              <button onClick={() => setShowAddModal(false)} className="text-gray-400 hover:text-gray-600 cursor-pointer">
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
                  placeholder="Ví dụ: Trần Văn Nam"
                  className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 focus:border-[#22C55E] outline-none"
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
                    className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 focus:border-[#22C55E] outline-none"
                  />
                </div>
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Hạn mức nợ (VNĐ)</label>
                  <input
                    type="number"
                    value={newCust.creditLimit}
                    onChange={(e) => setNewCust({ ...newCust, creditLimit: Number(e.target.value) })}
                    className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 font-bold text-[#0B4E3A] focus:border-[#22C55E] outline-none"
                  />
                </div>
              </div>
              <div>
                <label className="block font-bold text-gray-700 mb-1">Địa chỉ giao hàng dễ nhận biết</label>
                <input
                  type="text"
                  required
                  value={newCust.address}
                  onChange={(e) => setNewCust({ ...newCust, address: e.target.value })}
                  placeholder="Thôn, xã, đặc điểm đường vào trại..."
                  className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 focus:border-[#22C55E] outline-none"
                />
              </div>
              <div className="flex gap-2 pt-2">
                <button type="button" onClick={() => setShowAddModal(false)} className="flex-1 py-2.5 rounded-xl border border-gray-200 font-bold text-gray-600 cursor-pointer">
                  Hủy
                </button>
                <button type="submit" className="btn-duo-leaf flex-1 py-2.5 text-xs">
                  Lưu khách hàng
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
