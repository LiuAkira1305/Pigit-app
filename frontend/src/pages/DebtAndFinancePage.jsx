import React, { useState } from 'react';
import {
  Calculator,
  TrendingUp,
  AlertTriangle,
  CheckCircle2,
  DollarSign,
  Calendar,
  PieChart,
  FileBarChart,
  ArrowUpRight,
  ArrowDownRight,
  Phone,
  Plus,
  X
} from 'lucide-react';

const initialAgingDebts = [
  {
    customerId: 'KH-0102',
    name: 'Phạm Thị Lan',
    phone: '0914 882 190',
    address: 'Gần cầu Hào Lễ, Điện Thọ',
    creditLimit: 150000000,
    totalDebt: 146800000,
    bucket0_30: 68800000,
    bucket31_60: 48000000,
    bucket61_90: 30000000,
    bucketOver90: 0,
    recoveryPlan: 'Thu 50.000.000đ vào mùng 5 ÂL khi đại lý quyết toán tháng',
    status: 'NORMAL'
  },
  {
    customerId: 'KH-0104',
    name: 'Nguyễn Thị Hoa',
    phone: '0935 719 404',
    address: 'Thôn Phong Nam, Hòa Châu',
    creditLimit: 60000000,
    totalDebt: 64480000,
    bucket0_30: 11480000,
    bucket31_60: 21000000,
    bucket61_90: 18000000,
    bucketOver90: 14000000,
    recoveryPlan: 'Đã quá hạn 95 ngày (14tr) — Đợi xuất lứa heo Khu B ngày 18/11 thu hồi dứt điểm',
    status: 'OVERDUE_90'
  },
  {
    customerId: 'KH-0101',
    name: 'Lê Văn Hùng',
    phone: '0905 214 387',
    address: 'Thôn 3, Hòa Phong',
    creditLimit: 80000000,
    totalDebt: 54650000,
    bucket0_30: 34650000,
    bucket31_60: 20000000,
    bucket61_90: 0,
    bucketOver90: 0,
    recoveryPlan: 'Khách trả đều mỗi tháng 20tr tiền mặt',
    status: 'NORMAL'
  },
  {
    customerId: 'KH-0103',
    name: 'Võ Minh Tuấn',
    phone: '0983 115 602',
    address: 'Xóm Đông, Điện Thọ',
    creditLimit: 40000000,
    totalDebt: 18500000,
    bucket0_30: 18500000,
    bucket31_60: 0,
    bucket61_90: 0,
    bucketOver90: 0,
    recoveryPlan: 'Nợ ngắn hạn trong tháng, thanh toán tốt',
    status: 'NORMAL'
  }
];

const farmProfitRows = [
  {
    allocationCode: 'PBA-2026-A1',
    penName: 'Khu A - Chuồng A1 (50 con)',
    batchCode: 'LOH-20260710-A',
    revenue: 345000000,
    seedCost: 82500000,
    feedCost: 168400000,
    medicineCost: 6200000,
    laborCost: 12000000,
    status: 'Đã xuất bán'
  },
  {
    allocationCode: 'PBA-2026-A2',
    penName: 'Khu A - Chuồng A2 (48 con)',
    batchCode: 'LOH-20260710-A',
    revenue: 331200000,
    seedCost: 79200000,
    feedCost: 161000000,
    medicineCost: 4800000,
    laborCost: 12000000,
    status: 'Đã xuất bán'
  },
  {
    allocationCode: 'PBA-2026-B1',
    penName: 'Khu B - Chuồng B1 (60 con)',
    batchCode: 'LOH-20260915-B',
    revenue: 0,
    seedCost: 96000000,
    feedCost: 84500000,
    medicineCost: 3100000,
    laborCost: 8500000,
    status: 'Đang nuôi (Ngày 52/120)'
  }
];

const formatVND = (val) => new Intl.NumberFormat('vi-VN').format(Math.round(val)) + 'đ';

const DebtAndFinancePage = () => {
  // 'DEBT' (STT 16) | 'FINANCE' (STT 17)
  const [activeTab, setActiveTab] = useState('DEBT');
  const [debts, setDebts] = useState(initialAgingDebts);
  const [selectedDebt, setSelectedDebt] = useState(initialAgingDebts[1]);
  const [paymentModal, setPaymentModal] = useState(false);
  const [payAmount, setPayAmount] = useState(15000000);
  const [payNote, setPayNote] = useState('Khách trả nợ tiền mặt tại cửa hàng');
  const [toast, setToast] = useState('');

  const triggerToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(''), 3500);
  };

  const handleRecordSettlement = (e) => {
    e.preventDefault();
    const amt = Number(payAmount);
    const updated = debts.map(d => {
      if (d.customerId === selectedDebt.customerId) {
        const nextTotal = Math.max(0, d.totalDebt - amt);
        const nextOver90 = Math.max(0, d.bucketOver90 - amt);
        return { ...d, totalDebt: nextTotal, bucketOver90: nextOver90 };
      }
      return d;
    });
    setDebts(updated);
    setSelectedDebt(updated.find(d => d.customerId === selectedDebt.customerId));
    setPaymentModal(false);
    triggerToast(`Đã ghi nhận bút toán Tính sổ S_settlement(t) = -${formatVND(amt)} cho khách ${selectedDebt.name} (Eq. 2.10)!`);
  };

  return (
    <div className="space-y-5">
      {toast && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#0B4E3A] text-white px-5 py-3.5 rounded-2xl shadow-xl border border-emerald-400/30 flex items-center gap-3 text-xs font-bold">
          <CheckCircle2 size={18} className="text-emerald-300 shrink-0" />
          <span>{toast}</span>
        </div>
      )}

      {/* Sub-navigation between STT 16 (DebtManagementPage) and STT 17 (FinancialReportsPage) */}
      <div className="bg-white rounded-2xl p-2 border border-gray-100 shadow-2xs flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-1.5">
          <button
            onClick={() => setActiveTab('DEBT')}
            className={`px-4 py-2.5 rounded-xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
              activeTab === 'DEBT'
                ? 'bg-[#0B4E3A] text-white shadow-xs'
                : 'text-gray-600 hover:bg-[#EEF6F2] hover:text-[#0B4E3A]'
            }`}
          >
            <Calculator size={16} />
            <span>Quản lý Công nợ, Tuổi nợ & Thu hồi (STT 16)</span>
          </button>

          <button
            onClick={() => setActiveTab('FINANCE')}
            className={`px-4 py-2.5 rounded-xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
              activeTab === 'FINANCE'
                ? 'bg-[#0B4E3A] text-white shadow-xs'
                : 'text-gray-600 hover:bg-[#EEF6F2] hover:text-[#0B4E3A]'
            }`}
          >
            <FileBarChart size={16} />
            <span>Báo cáo Tài chính, Dòng tiền & P&amp;L Trang trại (STT 17)</span>
          </button>
        </div>

        <span className="text-[11px] font-bold text-[#0B4E3A] pr-3">
          FR-ADM-03 · FR-ADM-09 · Eq. 2.10
        </span>
      </div>

      {/* =====================================================================
          TAB 1: DEBT MANAGEMENT & AGING SCHEDULE (STT 16)
         ===================================================================== */}
      {activeTab === 'DEBT' && (
        <>
          {/* 4 Aging Bucket KPI Cards */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="bg-[#0B4E3A] text-white rounded-2xl p-5 shadow-xs">
              <p className="text-xs text-emerald-200/90 font-semibold">Nợ trong hạn (0 &ndash; 30 ngày)</p>
              <p className="text-2xl font-black mt-1">712.400.000đ</p>
              <span className="text-[11px] text-emerald-300 mt-1 block">55.4% tổng dư nợ · Luân chuyển tốt</span>
            </div>

            <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-xs">
              <p className="text-xs text-gray-400 font-semibold">Nợ 31 &ndash; 60 ngày (Giữa vụ nuôi)</p>
              <p className="text-2xl font-black text-gray-900 mt-1">348.100.000đ</p>
              <span className="text-[11px] text-emerald-700 font-semibold mt-1 block">27.1% tổng dư nợ · Chu kỳ heo thịt</span>
            </div>

            <div className="bg-white rounded-2xl p-5 border border-amber-200 shadow-xs">
              <p className="text-xs text-amber-700 font-bold">Nợ 61 &ndash; 90 ngày (Sắp xuất chuồng)</p>
              <p className="text-2xl font-black text-amber-600 mt-1">162.000.000đ</p>
              <span className="text-[11px] text-amber-700 font-semibold mt-1 block">12.6% · Cần nhắc lịch cân heo</span>
            </div>

            <div className="bg-white rounded-2xl p-5 border border-rose-200 shadow-xs">
              <p className="text-xs text-rose-700 font-bold">Nợ quá hạn (&gt; 90 ngày)</p>
              <p className="text-2xl font-black text-rose-600 mt-1">62.000.000đ</p>
              <span className="text-[11px] text-rose-600 font-semibold mt-1 block">4.9% · Khoanh nợ & ưu tiên thu hồi</span>
            </div>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
            {/* Debt Aging Table */}
            <div className="lg:col-span-8 bg-white rounded-2xl border border-gray-100 shadow-xs p-5 space-y-4">
              <div className="flex items-center justify-between">
                <div>
                  <h2 className="text-base font-bold text-gray-900">Bảng Phân Tích Tuổi Nợ Khách Hàng (Debt Aging Matrix)</h2>
                  <p className="text-xs text-gray-500">Công thức tính dư nợ liên tục: L_u(t) = L_u(t-1) + C_invoice(t) - S_settlement(t) (Eq. 2.10)</p>
                </div>
                <button
                  onClick={() => setPaymentModal(true)}
                  className="px-4 py-2 rounded-xl bg-[#0B4E3A] hover:bg-[#18684F] text-white text-xs font-bold flex items-center gap-1.5 cursor-pointer"
                >
                  <Plus size={15} /> Ghi nhận thu nợ (Tính sổ)
                </button>
              </div>

              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="bg-[#F7FAF8] text-gray-400 font-bold uppercase border-y border-gray-100">
                    <tr>
                      <th className="py-3 px-3">Khách hàng</th>
                      <th className="py-3 px-3 text-right">0-30 ngày</th>
                      <th className="py-3 px-3 text-right">31-60 ngày</th>
                      <th className="py-3 px-3 text-right">61-90 ngày</th>
                      <th className="py-3 px-3 text-right text-rose-600">&gt; 90 ngày</th>
                      <th className="py-3 px-3 text-right">Tổng nợ L_u(t)</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {debts.map((d) => (
                      <tr
                        key={d.customerId}
                        onClick={() => setSelectedDebt(d)}
                        className={`cursor-pointer transition-colors ${
                          selectedDebt.customerId === d.customerId
                            ? 'bg-[#EEF6F2]/80 border-l-4 border-l-[#0B4E3A]'
                            : 'hover:bg-gray-50'
                        }`}
                      >
                        <td className="py-3.5 px-3">
                          <p className="font-bold text-gray-900">{d.name}</p>
                          <p className="text-[10px] text-gray-400">{d.phone}</p>
                        </td>
                        <td className="py-3.5 px-3 text-right font-semibold text-gray-700">{formatVND(d.bucket0_30)}</td>
                        <td className="py-3.5 px-3 text-right font-semibold text-gray-700">{formatVND(d.bucket31_60)}</td>
                        <td className="py-3.5 px-3 text-right font-semibold text-amber-700">{formatVND(d.bucket61_90)}</td>
                        <td className="py-3.5 px-3 text-right font-black text-rose-600">
                          {d.bucketOver90 > 0 ? formatVND(d.bucketOver90) : '-'}
                        </td>
                        <td className="py-3.5 px-3 text-right font-black text-sm text-[#0B4E3A]">
                          {formatVND(d.totalDebt)}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>

            {/* Right: Debt Recovery Plan & Settlement Action */}
            <div className="lg:col-span-4 bg-white rounded-2xl border border-gray-100 shadow-xs p-5 space-y-4">
              <div className="pb-3 border-b border-gray-100">
                <span className="text-[11px] font-bold text-gray-400 uppercase">Hồ sơ thu hồi công nợ</span>
                <h3 className="text-lg font-black text-gray-900">{selectedDebt.name}</h3>
                <p className="text-xs text-gray-500">{selectedDebt.phone} · {selectedDebt.address}</p>
              </div>

              <div className="p-4 rounded-2xl bg-[#F7FAF8] border border-gray-100 space-y-2 text-xs">
                <div className="flex justify-between">
                  <span className="text-gray-500">Tổng dư nợ hiện tại:</span>
                  <span className="font-black text-gray-900 text-sm">{formatVND(selectedDebt.totalDebt)}</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-gray-500">Hạn mức tín dụng &theta;_u:</span>
                  <span className="font-bold text-[#0B4E3A]">{formatVND(selectedDebt.creditLimit)}</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-gray-500">Khoản quá hạn &gt; 90 ngày:</span>
                  <span className="font-black text-rose-600">{formatVND(selectedDebt.bucketOver90)}</span>
                </div>
              </div>

              <div className="p-3.5 rounded-xl bg-[#EEF6F2] border border-[#D9E9DF] text-xs space-y-1">
                <span className="font-bold text-[#0B4E3A] block">Kế hoạch thu hồi nợ (Recovery Plan):</span>
                <p className="text-gray-700 leading-relaxed">{selectedDebt.recoveryPlan}</p>
              </div>

              <button
                onClick={() => setPaymentModal(true)}
                className="w-full py-3 rounded-xl bg-[#0B4E3A] hover:bg-[#18684F] text-white text-xs font-bold shadow-md cursor-pointer"
              >
                + Ghi nhận Khách Trả Nợ (`PAYMENT`)
              </button>
            </div>
          </div>
        </>
      )}

      {/* =====================================================================
          TAB 2: FINANCIAL REPORTS & FARM P&L PAGE (STT 17)
         ===================================================================== */}
      {activeTab === 'FINANCE' && (
        <div className="space-y-5">
          {/* 4 Financial KPIs */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="bg-[#0B4E3A] text-white rounded-2xl p-5 shadow-xs">
              <p className="text-xs text-emerald-200 font-semibold">Tổng Doanh Thu (Cám + Xuất Heo)</p>
              <p className="text-2xl font-black mt-1">1.988.600.000đ</p>
              <span className="text-[11px] text-emerald-300 flex items-center gap-1 mt-1">
                <ArrowUpRight size={13} /> +14.2% so với quý trước
              </span>
            </div>

            <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-xs">
              <p className="text-xs text-gray-400 font-semibold">Giá vốn Nhập Cám & Giống Heo</p>
              <p className="text-2xl font-black text-gray-900 mt-1">1.342.100.000đ</p>
              <span className="text-[11px] text-gray-500 mt-1 block">Bao gồm thuốc thú y & nhân công</span>
            </div>

            <div className="bg-white rounded-2xl p-5 border border-emerald-200 shadow-xs">
              <p className="text-xs text-emerald-700 font-bold">Lợi Nhuận Ròng Toàn Hệ Thống</p>
              <p className="text-2xl font-black text-emerald-700 mt-1">+646.500.000đ</p>
              <span className="text-[11px] text-emerald-600 font-semibold mt-1 block">Biên lợi nhuận ròng: 32.5%</span>
            </div>

            <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-xs">
              <p className="text-xs text-gray-400 font-semibold">Dòng tiền mặt thực thu trong kỳ</p>
              <p className="text-2xl font-black text-sky-700 mt-1">917.200.000đ</p>
              <span className="text-[11px] text-gray-500 mt-1 block">Từ bán lẻ + thu nợ + xuất heo</span>
            </div>
          </div>

          {/* Farm Batch P&L Breakdown (`v_allocation_costs` + `v_farm_labor_cost`) */}
          <div className="bg-white rounded-2xl border border-gray-100 shadow-xs p-5 space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <h2 className="text-base font-bold text-gray-900">
                  Báo Cáo Lợi Nhuận Trực Tiếp Từng Đàn Heo (`v_allocation_costs` &amp; `v_farm_labor_cost`)
                </h2>
                <p className="text-xs text-gray-500">
                  Lợi nhuận ròng = Doanh thu bán heo (`pig_sales`) - Chi phí giống phân bổ (`seed_cost`) - Chi phí cám (`feed_cost`) - Chi phí thuốc (`medicine_cost`) - Lương nhân công trại (`labor_cost`).
                </p>
              </div>
              <span className="px-3 py-1 rounded-full text-xs font-bold bg-[#EEF6F2] text-[#0B4E3A]">
                FR-ADM-09
              </span>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="bg-[#F7FAF8] text-gray-400 font-bold uppercase border-y border-gray-100">
                  <tr>
                    <th className="py-3 px-3">Mã Đàn / Chuồng nuôi</th>
                    <th className="py-3 px-3 text-right">Doanh thu bán heo</th>
                    <th className="py-3 px-3 text-right">Chi phí giống</th>
                    <th className="py-3 px-3 text-right">Chi phí cám ăn</th>
                    <th className="py-3 px-3 text-right">Thuốc &amp; Nhân công</th>
                    <th className="py-3 px-3 text-right">Lợi nhuận ròng</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {farmProfitRows.map((r) => {
                    const netProfit = r.revenue - (r.seedCost + r.feedCost + r.medicineCost + r.laborCost);
                    return (
                      <tr key={r.allocationCode} className="hover:bg-gray-50">
                        <td className="py-3.5 px-3">
                          <p className="font-bold text-gray-900">{r.penName}</p>
                          <p className="text-[10px] text-gray-400">{r.allocationCode} · {r.batchCode} ({r.status})</p>
                        </td>
                        <td className="py-3.5 px-3 text-right font-bold text-gray-900">
                          {r.revenue > 0 ? formatVND(r.revenue) : 'Chưa xuất chuồng'}
                        </td>
                        <td className="py-3.5 px-3 text-right text-gray-600">-{formatVND(r.seedCost)}</td>
                        <td className="py-3.5 px-3 text-right text-gray-600">-{formatVND(r.feedCost)}</td>
                        <td className="py-3.5 px-3 text-right text-gray-600">-{formatVND(r.medicineCost + r.laborCost)}</td>
                        <td className="py-3.5 px-3 text-right">
                          <span className={`font-black text-sm ${netProfit >= 0 ? 'text-emerald-700' : 'text-amber-600'}`}>
                            {netProfit >= 0 ? `+${formatVND(netProfit)}` : `Đang đầu tư (${formatVND(netProfit)})`}
                          </span>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {/* Modal Ghi Nhận Thanh Toán Nợ (Tính sổ) */}
      {paymentModal && (
        <div className="fixed inset-0 z-50 bg-black/40 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl border border-gray-100 shadow-2xl max-w-md w-full p-6 space-y-4">
            <div className="flex items-center justify-between pb-3 border-b border-gray-100">
              <h3 className="text-base font-bold text-gray-900">Ghi Nhận Khách Trả Nợ (Tính sổ)</h3>
              <button onClick={() => setPaymentModal(false)} className="text-gray-400 hover:text-gray-600">
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleRecordSettlement} className="space-y-4 text-xs">
              <div className="p-3.5 rounded-xl bg-[#EEF6F2] text-[#0B4E3A]">
                Khách hàng: <strong>{selectedDebt.name}</strong> · Dư nợ hiện tại: <strong>{formatVND(selectedDebt.totalDebt)}</strong>
              </div>
              <div>
                <label className="block font-bold text-gray-700 mb-1">Số tiền khách thanh toán S_settlement(t)</label>
                <input
                  type="number"
                  required
                  value={payAmount}
                  onChange={(e) => setPayAmount(e.target.value)}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-gray-200 text-sm font-black text-emerald-700"
                />
              </div>
              <div>
                <label className="block font-bold text-gray-700 mb-1">Ghi chú bút toán</label>
                <input
                  type="text"
                  value={payNote}
                  onChange={(e) => setPayNote(e.target.value)}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-gray-200"
                />
              </div>
              <div className="flex gap-2 pt-2">
                <button type="button" onClick={() => setPaymentModal(false)} className="flex-1 py-2.5 rounded-xl border border-gray-200 font-bold text-gray-600">
                  Hủy
                </button>
                <button type="submit" className="flex-1 py-2.5 rounded-xl bg-[#0B4E3A] text-white font-bold">
                  Xác nhận Giảm Trừ Nợ
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default DebtAndFinancePage;

