import React, { useState } from 'react';
import {
  ShoppingBag,
  UserCheck,
  ShieldAlert,
  CheckCircle2,
  Plus,
  Minus,
  Trash2,
  Truck,
  Store,
  CreditCard,
  Printer,
  Send,
  Sparkles,
  Search,
  AlertTriangle
} from 'lucide-react';

const catalogProducts = [
  { id: 1, code: 'CP-551', name: 'Cám Heo Tập Ăn CP 551', weightKg: 25, basePrice: 480000, stock: 340, fifoLot: 'LOT-2609-04 (HSD 18/11)' },
  { id: 2, code: 'CG-566', name: 'Cám Heo Thịt Siêu Nạc Cargill 566', weightKg: 40, basePrice: 520000, stock: 120, fifoLot: 'LOT-2609-01 (HSD 12/11)' },
  { id: 3, code: 'AC-9104', name: 'Cám Heo Vỗ Béo Anco 9104', weightKg: 25, basePrice: 405000, stock: 450, fifoLot: 'LOT-2610-05 (HSD 20/12)' },
  { id: 4, code: 'DH-7602', name: 'Cám Heo Nái Nuôi Con De Heus 7602', weightKg: 25, basePrice: 450000, stock: 65, fifoLot: 'LOT-2610-11 (HSD 22/12)' },
  { id: 5, code: 'JF-102', name: 'Đậm Đặc Heo Thịt Japfa 102', weightKg: 25, basePrice: 590000, stock: 145, fifoLot: 'LOT-2610-14 (HSD 28/12)' },
];

const posCustomers = [
  { id: 'KH-0101', name: 'Lê Văn Hùng', phone: '0905 214 387', address: 'Thôn 3, Hòa Phong', tier: 'Trại vệ tinh', tierDiscount: 3.5, currentDebt: 54650000, creditLimit: 80000000 },
  { id: 'KH-0102', name: 'Phạm Thị Lan', phone: '0914 882 190', address: 'Gần cầu Hào Lễ, Điện Thọ', tier: 'Đại lý VIP', tierDiscount: 6.0, currentDebt: 146800000, creditLimit: 150000000 },
  { id: 'KH-0103', name: 'Võ Minh Tuấn', phone: '0983 115 602', address: 'Xóm Đông, Điện Thọ', tier: 'Hộ nuôi lẻ', tierDiscount: 0, currentDebt: 18500000, creditLimit: 40000000 },
  { id: 'KH-0104', name: 'Nguyễn Thị Hoa', phone: '0935 719 404', address: 'Thôn Phong Nam, Hòa Châu', tier: 'Trại vệ tinh', tierDiscount: 3.5, currentDebt: 64480000, creditLimit: 60000000 },
];

const formatVND = (val) => new Intl.NumberFormat('vi-VN').format(Math.round(val)) + 'đ';

const PosDraftOrderPage = () => {
  const [selectedCustomer, setSelectedCustomer] = useState(posCustomers[0]);
  const [cart, setCart] = useState([
    { ...catalogProducts[0], qty: 20 },
    { ...catalogProducts[2], qty: 10 }
  ]);
  const [deliveryMode, setDeliveryMode] = useState('COUNTER_PICKUP'); // COUNTER_PICKUP (Nguồn A - Sổ nháp) | TRUCK_DELIVERY (Nguồn B - Đơn vận chuyển)
  const [cashDeposit, setCashDeposit] = useState(0);
  const [orderNote, setOrderNote] = useState('Khách lấy cám đợt 2 cho lứa heo Khu A');
  const [searchProd, setSearchProd] = useState('');
  const [toast, setToast] = useState('');

  const triggerToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(''), 3500);
  };

  const addToCart = (prod) => {
    const existing = cart.find(item => item.id === prod.id);
    if (existing) {
      setCart(cart.map(item => item.id === prod.id ? { ...item, qty: item.qty + 5 } : item));
    } else {
      setCart([...cart, { ...prod, qty: 10 }]);
    }
  };

  const updateQty = (id, nextQty) => {
    if (nextQty <= 0) {
      setCart(cart.filter(item => item.id !== id));
    } else {
      setCart(cart.map(item => item.id === id ? { ...item, qty: nextQty } : item));
    }
  };

  // Volume discount helper (Eq 2.9)
  const getVolDiscount = (qty) => {
    if (qty >= 100) return 25000;
    if (qty >= 50) return 18000;
    if (qty >= 20) return 10000;
    return 0;
  };

  const getUnitSnapshotPrice = (prod, qty) => {
    const afterTier = prod.basePrice * (1 - selectedCustomer.tierDiscount / 100);
    return Math.round(afterTier - getVolDiscount(qty));
  };

  const totalBags = cart.reduce((sum, i) => sum + i.qty, 0);
  const totalWeightKg = cart.reduce((sum, i) => sum + i.qty * i.weightKg, 0);
  const subTotalAmount = cart.reduce((sum, i) => sum + i.qty * getUnitSnapshotPrice(i, i.qty), 0);
  const newCreditDebt = Math.max(0, subTotalAmount - Number(cashDeposit));

  // Eq 2.11: L_u(t-1) + C_invoice(t) <= theta_u
  const projectedBalance = selectedCustomer.currentDebt + newCreditDebt;
  const isCreditLimitExceeded = projectedBalance > selectedCustomer.creditLimit;
  const overLimitAmount = projectedBalance - selectedCustomer.creditLimit;

  const handleStageOrder = () => {
    if (cart.length === 0) return;
    if (isCreditLimitExceeded) {
      triggerToast(`Đã gửi yêu cầu Xin quyền Admin Override vượt hạn mức (+${formatVND(overLimitAmount)}) vào Sổ nháp!`);
    } else if (deliveryMode === 'COUNTER_PICKUP') {
      triggerToast(`Đã lưu bút toán Sổ nháp (DN-0349) trị giá ${formatVND(newCreditDebt)} chờ Admin duyệt Commit!`);
    } else {
      triggerToast(`Đã tạo Đơn hàng cần vận chuyển (ORD-2026-88) và giữ chỗ lô FIFO thành công!`);
    }
  };

  return (
    <div className="space-y-5">
      {toast && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#0B4E3A] text-white px-5 py-3.5 rounded-2xl shadow-xl border border-emerald-400/30 flex items-center gap-3 text-xs font-bold">
          <CheckCircle2 size={18} className="text-emerald-300 shrink-0" />
          <span>{toast}</span>
        </div>
      )}

      {/* Top Banner explaining Dual-Ledger staging workflow (5.4.3) */}
      <div className="bg-[#EEF6F2] border border-[#D9E9DF] rounded-2xl px-4 py-3 flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-3">
          <div className="w-8 h-8 rounded-xl bg-[#0B4E3A] text-white flex items-center justify-center shrink-0">
            <ShoppingBag size={16} />
          </div>
          <p className="text-xs text-gray-700 leading-relaxed">
            <strong className="text-[#0B4E3A]">Luồng Tạo Đơn & Kiểm tra Hạn mức Tín dụng (UC 5.4.3):</strong> Khách nhận tại quầy &rarr; lưu vào <strong className="text-teal-700">Sổ nháp (Nguồn A)</strong> chờ Admin duyệt. Khách giao xe tải &rarr; chuyển sang <strong className="text-emerald-700">Đơn cần vận chuyển (Nguồn B)</strong> để Shipper giao và chụp ảnh PoD.
          </p>
        </div>
        <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-white text-[#0B4E3A] border border-[#D9E9DF]">
          FR-STF-02 · Eq. 2.11
        </span>
      </div>

      {/* Main POS Grid: Left Product Selector & Customer (7 cols) + Right Cart & Credit Ceiling Validator (5 cols) */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        {/* Left Column */}
        <div className="lg:col-span-7 space-y-5">
          {/* Step 1: Select Customer */}
          <div className="bg-white rounded-2xl border border-gray-100 shadow-xs p-5 space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-bold text-gray-900 flex items-center gap-2">
                <UserCheck size={17} className="text-[#0B4E3A]" />
                1. Chọn Khách Hàng Mua Cám
              </h2>
              <span className="text-[11px] font-semibold text-gray-400">Tự động áp dụng chiết khấu hạng khách</span>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
              {posCustomers.map((c) => {
                const isSelected = selectedCustomer.id === c.id;
                const over = c.currentDebt > c.creditLimit;
                return (
                  <div
                    key={c.id}
                    onClick={() => setSelectedCustomer(c)}
                    className={`p-3.5 rounded-2xl border cursor-pointer transition-all ${
                      isSelected
                        ? 'bg-[#EEF6F2] border-[#0B4E3A] shadow-xs'
                        : 'bg-white border-gray-200 hover:border-gray-300'
                    }`}
                  >
                    <div className="flex items-center justify-between">
                      <span className="font-bold text-xs text-gray-900">{c.name}</span>
                      <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                        over ? 'bg-rose-100 text-rose-700' : 'bg-emerald-100 text-[#0B4E3A]'
                      }`}>
                        {c.tier} (-{c.tierDiscount}%)
                      </span>
                    </div>
                    <p className="text-[11px] text-gray-500 mt-0.5">{c.phone} · {c.address}</p>
                    <div className="flex justify-between text-[11px] mt-2 pt-1.5 border-t border-gray-200/60">
                      <span className="text-gray-500">Nợ cũ: <strong className="text-gray-800">{formatVND(c.currentDebt)}</strong></span>
                      <span className="text-gray-500">Trần &theta;: <strong className="text-[#0B4E3A]">{formatVND(c.creditLimit)}</strong></span>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>

          {/* Step 2: Select Feed Products with real-time FIFO Lot tag */}
          <div className="bg-white rounded-2xl border border-gray-100 shadow-xs p-5 space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h2 className="text-sm font-bold text-gray-900">
                2. Chọn Mặt Hàng Cám (Tự động lấy lô FIFO #1)
              </h2>
              <div className="relative w-56">
                <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" />
                <input
                  type="text"
                  placeholder="Tìm mã cám CP, Cargill..."
                  value={searchProd}
                  onChange={(e) => setSearchProd(e.target.value)}
                  className="w-full pl-8 pr-3 py-1.5 rounded-xl border border-gray-200 text-xs focus:outline-none focus:border-[#0B4E3A]"
                />
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              {catalogProducts
                .filter(p => p.name.toLowerCase().includes(searchProd.toLowerCase()) || p.code.toLowerCase().includes(searchProd.toLowerCase()))
                .map((p) => (
                  <div
                    key={p.id}
                    onClick={() => addToCart(p)}
                    className="p-4 rounded-2xl border border-gray-200 hover:border-[#0B4E3A] hover:bg-[#F7FAF8] transition-all cursor-pointer flex flex-col justify-between group"
                  >
                    <div>
                      <div className="flex items-center justify-between">
                        <span className="px-2 py-0.5 rounded-lg bg-[#EEF6F2] text-[#0B4E3A] text-[11px] font-black">
                          {p.code} · {p.weightKg}kg
                        </span>
                        <span className="text-xs font-bold text-emerald-700">Tồn: {p.stock} bao</span>
                      </div>
                      <h3 className="text-xs font-bold text-gray-900 mt-2 group-hover:text-[#0B4E3A]">{p.name}</h3>
                      <p className="text-[10px] text-amber-700 font-semibold mt-1">
                        Xuất từ: {p.fifoLot}
                      </p>
                    </div>
                    <div className="mt-3 pt-2 border-t border-gray-100 flex items-center justify-between">
                      <span className="text-xs font-black text-gray-900">{formatVND(p.basePrice)}/bao</span>
                      <span className="text-[11px] font-bold text-[#0B4E3A] flex items-center gap-1">
                        <Plus size={14} /> Thêm vào đơn
                      </span>
                    </div>
                  </div>
                ))}
            </div>
          </div>
        </div>

        {/* Right Column: Order Staging Cart + Credit Ceiling Check (Eq. 2.11) */}
        <div className="lg:col-span-5 bg-white rounded-2xl border border-gray-100 shadow-xs p-5 space-y-4">
          <div className="flex items-center justify-between pb-3 border-b border-gray-100">
            <div>
              <span className="text-[11px] text-gray-400 font-bold uppercase">Giỏ hàng & Phiếu Ghi Nợ Tạm</span>
              <h2 className="text-base font-black text-gray-900">{selectedCustomer.name}</h2>
            </div>
            <span className="px-3 py-1 rounded-full text-xs font-bold bg-[#EEF6F2] text-[#0B4E3A]">
              {totalBags} bao ({totalWeightKg.toLocaleString('vi-VN')} kg)
            </span>
          </div>

          {/* Delivery Mode Switcher: Nguồn A vs Nguồn B */}
          <div className="grid grid-cols-2 gap-2 bg-[#F7FAF8] p-1.5 rounded-2xl border border-gray-200">
            <button
              type="button"
              onClick={() => setDeliveryMode('COUNTER_PICKUP')}
              className={`py-2 px-3 rounded-xl text-xs font-bold flex items-center justify-center gap-1.5 transition-all cursor-pointer ${
                deliveryMode === 'COUNTER_PICKUP'
                  ? 'bg-[#0B4E3A] text-white shadow-xs'
                  : 'text-gray-600 hover:text-gray-900'
              }`}
            >
              <Store size={15} /> Lấy tại quầy (Nguồn A)
            </button>
            <button
              type="button"
              onClick={() => setDeliveryMode('TRUCK_DELIVERY')}
              className={`py-2 px-3 rounded-xl text-xs font-bold flex items-center justify-center gap-1.5 transition-all cursor-pointer ${
                deliveryMode === 'TRUCK_DELIVERY'
                  ? 'bg-[#0B4E3A] text-white shadow-xs'
                  : 'text-gray-600 hover:text-gray-900'
              }`}
            >
              <Truck size={15} /> Giao xe tải (Nguồn B)
            </button>
          </div>

          {/* Cart Items */}
          <div className="space-y-2.5 max-h-60 overflow-y-auto pr-1">
            {cart.map((item) => {
              const snapPrice = getUnitSnapshotPrice(item, item.qty);
              return (
                <div key={item.id} className="p-3 rounded-xl bg-[#F7FAF8] border border-gray-200/70 flex items-center justify-between text-xs">
                  <div className="min-w-0 pr-2">
                    <p className="font-bold text-gray-900 truncate">{item.name}</p>
                    <p className="text-[11px] text-emerald-700 font-semibold">
                      Giá chụp: {formatVND(snapPrice)}/bao (Gốc {formatVND(item.basePrice)})
                    </p>
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    <button
                      onClick={() => updateQty(item.id, item.qty - 5)}
                      className="w-7 h-7 rounded-lg bg-white border border-gray-200 flex items-center justify-center hover:bg-gray-100 cursor-pointer"
                    >
                      <Minus size={13} />
                    </button>
                    <input
                      type="number"
                      value={item.qty}
                      onChange={(e) => updateQty(item.id, Number(e.target.value))}
                      className="w-14 text-center py-1 rounded-lg border border-gray-200 font-black text-gray-900 bg-white"
                    />
                    <button
                      onClick={() => updateQty(item.id, item.qty + 5)}
                      className="w-7 h-7 rounded-lg bg-white border border-gray-200 flex items-center justify-center hover:bg-gray-100 cursor-pointer"
                    >
                      <Plus size={13} />
                    </button>
                    <button
                      onClick={() => updateQty(item.id, 0)}
                      className="text-gray-400 hover:text-rose-600 ml-1 cursor-pointer"
                    >
                      <Trash2 size={14} />
                    </button>
                  </div>
                </div>
              );
            })}
          </div>

          {/* Cash Deposit Input */}
          <div className="grid grid-cols-2 gap-3 pt-2 border-t border-gray-100 text-xs">
            <div>
              <label className="block font-bold text-gray-700 mb-1">Tiền khách trả trước / Cọc</label>
              <input
                type="number"
                step="500000"
                min="0"
                value={cashDeposit}
                onChange={(e) => setCashDeposit(e.target.value)}
                className="w-full px-3 py-2 rounded-xl border border-gray-200 font-bold text-emerald-700"
              />
            </div>
            <div>
              <label className="block font-bold text-gray-700 mb-1">Ghi chú đơn hàng</label>
              <input
                type="text"
                value={orderNote}
                onChange={(e) => setOrderNote(e.target.value)}
                className="w-full px-3 py-2 rounded-xl border border-gray-200"
              />
            </div>
          </div>

          {/* Credit Limit Check Engine (Eq. 2.11) */}
          <div className={`p-4 rounded-2xl border text-xs space-y-2 ${
            isCreditLimitExceeded
              ? 'bg-rose-50 border-rose-300 text-rose-900'
              : 'bg-[#EEF6F2] border-[#D9E9DF] text-gray-800'
          }`}>
            <div className="flex items-center justify-between font-bold">
              <span className="flex items-center gap-1.5">
                {isCreditLimitExceeded ? <ShieldAlert size={16} className="text-rose-600" /> : <CheckCircle2 size={16} className="text-[#0B4E3A]" />}
                Kiểm tra Hạn mức Tín dụng (Eq. 2.11):
              </span>
              <span className={isCreditLimitExceeded ? 'text-rose-700 font-black' : 'text-[#0B4E3A] font-black'}>
                {isCreditLimitExceeded ? 'VƯỢT TRẦN TÍN DỤNG' : 'ĐỦ ĐIỀU KIỆN GHI NỢ'}
              </span>
            </div>

            <div className="space-y-1 text-[11px] pt-1">
              <div className="flex justify-between">
                <span>Dư nợ lũy kế trước đơn L_u(t-1):</span>
                <span className="font-bold">{formatVND(selectedCustomer.currentDebt)}</span>
              </div>
              <div className="flex justify-between">
                <span>Ghi nợ phát sinh đơn này C_invoice(t):</span>
                <span className="font-bold text-[#0B4E3A]">+{formatVND(newCreditDebt)}</span>
              </div>
              <div className="flex justify-between pt-1 border-t border-gray-300/60 font-bold text-xs">
                <span>Dư nợ dự kiến sau đơn L_u(t):</span>
                <span className={isCreditLimitExceeded ? 'text-rose-600 font-black' : 'text-gray-900 font-black'}>
                  {formatVND(projectedBalance)} / {formatVND(selectedCustomer.creditLimit)}
                </span>
              </div>
            </div>

            {isCreditLimitExceeded && (
              <p className="text-[11px] text-rose-700 font-semibold pt-1">
                ⚠️ Vượt hạn mức &theta;_u một khoản <strong>{formatVND(overLimitAmount)}</strong>. Nhân viên không thể tự chốt đơn — phải gắn cờ trình Admin duyệt Override.
              </p>
            )}
          </div>

          {/* Action Buttons */}
          <div className="pt-2 space-y-2">
            <button
              onClick={handleStageOrder}
              className={`w-full py-3.5 rounded-xl font-bold text-xs text-white shadow-md flex items-center justify-center gap-2 cursor-pointer transition-all ${
                isCreditLimitExceeded
                  ? 'bg-amber-600 hover:bg-amber-700'
                  : 'bg-[#0B4E3A] hover:bg-[#18684F]'
              }`}
            >
              <Send size={15} />
              {isCreditLimitExceeded
                ? 'Gửi Sổ Nháp & Xin Quyền Admin Duyệt Vượt Hạn Mức'
                : deliveryMode === 'COUNTER_PICKUP'
                  ? `Lưu vào Sổ Nháp (${formatVND(newCreditDebt)})`
                  : `Tạo Đơn Cần Vận Chuyển (${totalBags} bao)`}
            </button>

            <button
              onClick={() => triggerToast('Đã mở cửa sổ in Phiếu xuất kho kiêm biên nhận tạm (Khổ K80/A5)')}
              className="w-full py-2.5 rounded-xl border border-gray-200 hover:bg-gray-50 text-gray-700 text-xs font-bold flex items-center justify-center gap-2 cursor-pointer"
            >
              <Printer size={15} /> In Phiếu Tạm Giao Khách
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};

export default PosDraftOrderPage;

