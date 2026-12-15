import React, { useState, useEffect, useCallback } from 'react';
import { Calculator, CheckCircle2, FileBarChart, Plus, X } from 'lucide-react';
import AnimatedIcon from '../components/common/AnimatedIcon';
import { apiFetch, getCurrentUser } from '../services/api';

const formatVND = (val) => new Intl.NumberFormat('vi-VN').format(Math.round(Number(val) || 0)) + 'đ';

const DebtAndFinancePage = () => {
  const isAdmin = getCurrentUser()?.roleCode === 'ADMIN';
  const [activeTab, setActiveTab] = useState('DEBT');
  const [debts, setDebts] = useState([]);
  const [farmProfit, setFarmProfit] = useState([]);
  const [selectedDebt, setSelectedDebt] = useState(null);
  const [paymentModal, setPaymentModal] = useState(false);
  const [payAmount, setPayAmount] = useState(10000000);
  const [payNote, setPayNote] = useState('Khách trả nợ tiền mặt tại cửa hàng');
  const [toast, setToast] = useState('');

  const triggerToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(''), 3500);
  };

  const loadData = useCallback(async () => {
    try {
      const res = await apiFetch('/debt/summary');
      const list = res.agingDebts || [];
      setDebts(list);
      setFarmProfit(res.farmProfit || []);
      if (list.length) {
        setSelectedDebt((prev) => (prev ? list.find((d) => d.customer_id === prev.customer_id) || list[0] : list[0]));
      }
    } catch (err) {
      triggerToast(err.message);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleRecordSettlement = async (e) => {
    e.preventDefault();
    if (!selectedDebt) return;
    try {
      const res = await apiFetch('/debt/settle', {
        method: 'POST',
        body: JSON.stringify({
          customerId: selectedDebt.customer_id,
          amount: Number(payAmount),
          note: payNote
        })
      });
      const paid = res.amountPaid != null ? formatVND(res.amountPaid) : formatVND(payAmount);
      const remain = res.remainingDebt != null ? formatVND(res.remainingDebt) : null;
      triggerToast(
        res.message ||
          `Đã trả ${paid}` + (remain != null ? ` · Còn nợ ${remain}` : '')
      );
      setPaymentModal(false);
      loadData();
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const sum0_30 = debts.reduce((s, d) => s + Number(d.bucket_0_30 || 0), 0);
  const sum31_60 = debts.reduce((s, d) => s + Number(d.bucket_31_60 || 0), 0);
  const sum61_90 = debts.reduce((s, d) => s + Number(d.bucket_61_90 || 0), 0);
  const sumOver90 = debts.reduce((s, d) => s + Number(d.bucket_over_90 || 0), 0);

  return (
    <div className="space-y-5 animate-pop">
      {toast && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#0B4E3A] text-white px-5 py-3.5 rounded-2xl shadow-xl border border-emerald-400/30 flex items-center gap-3 text-xs font-bold">
          <CheckCircle2 size={18} className="text-emerald-300 shrink-0" />
          <span>{toast}</span>
        </div>
      )}

      <div className="card-friendly p-2 flex flex-wrap items-center gap-1.5">
        <button onClick={() => setActiveTab('DEBT')} className={`px-4 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 cursor-pointer ${activeTab === 'DEBT' ? 'bg-[#0B4E3A] text-white' : 'text-gray-600 hover:bg-[#EEF6F2]'}`}>
          <Calculator size={16} /> Theo dõi Tuổi nợ &amp; Thu tiền
        </button>
        <button onClick={() => setActiveTab('FINANCE')} className={`px-4 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 cursor-pointer ${activeTab === 'FINANCE' ? 'bg-[#0B4E3A] text-white' : 'text-gray-600 hover:bg-[#EEF6F2]'}`}>
          <FileBarChart size={16} /> Báo cáo Lãi lỗ từng chuồng nuôi
        </button>
      </div>

      {activeTab === 'DEBT' && (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="bg-gradient-to-br from-[#0B4E3A] to-[#136B4E] text-white rounded-3xl p-5 shadow-soft flex items-center justify-between">
              <div><p className="text-xs text-emerald-100 font-bold">Nợ mới (0 – 30 ngày)</p><p className="heading-friendly text-2xl font-extrabold mt-1">{formatVND(sum0_30)}</p></div>
              <AnimatedIcon name="check" size={30} />
            </div>
            <div className="card-friendly p-5 flex items-center justify-between">
              <div><p className="text-xs text-gray-500 font-bold">Nợ giữa vụ (31 – 60 ngày)</p><p className="heading-friendly text-2xl font-extrabold text-gray-900 mt-1">{formatVND(sum31_60)}</p></div>
              <AnimatedIcon name="clock" size={30} />
            </div>
            <div className="card-friendly p-5 border-amber-200 flex items-center justify-between">
              <div><p className="text-xs text-amber-700 font-bold">Sắp xuất bán (61 – 90 ngày)</p><p className="heading-friendly text-2xl font-extrabold text-amber-600 mt-1">{formatVND(sum61_90)}</p></div>
              <AnimatedIcon name="bell" size={30} />
            </div>
            <div className="card-friendly p-5 border-rose-200 flex items-center justify-between">
              <div><p className="text-xs text-rose-700 font-bold">Quá hạn trên 90 ngày</p><p className="heading-friendly text-2xl font-extrabold text-rose-600 mt-1">{formatVND(sumOver90)}</p></div>
              <AnimatedIcon name="siren" size={30} />
            </div>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
            <div className="lg:col-span-8 card-friendly p-5 space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <h2 className="heading-friendly text-lg font-extrabold text-gray-900">Bảng tổng hợp công nợ từ Sổ chính</h2>
                {isAdmin && selectedDebt && (
                  <button onClick={() => setPaymentModal(true)} className="btn-duo-leaf px-4 py-2 text-xs">
                    <Plus size={15} /> Ghi nhận khách trả nợ
                  </button>
                )}
              </div>

              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="bg-[#F6FBF8] text-gray-400 font-extrabold uppercase border-y border-gray-100">
                    <tr>
                      <th className="py-3 px-3">Khách hàng</th>
                      <th className="py-3 px-3 text-right">0–30 ngày</th>
                      <th className="py-3 px-3 text-right">31–60 ngày</th>
                      <th className="py-3 px-3 text-right">61–90 ngày</th>
                      <th className="py-3 px-3 text-right text-rose-600">&gt; 90 ngày</th>
                      <th className="py-3 px-3 text-right">Đang nợ thực tế</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {debts.map((d) => (
                      <tr key={d.customer_id} onClick={() => setSelectedDebt(d)} className={`cursor-pointer transition-colors ${selectedDebt?.customer_id === d.customer_id ? 'bg-[#EEF8F2] border-l-4 border-l-[#16A34A]' : 'hover:bg-[#F8FCFA]'}`}>
                        <td className="py-3.5 px-3"><p className="font-bold text-gray-900">{d.full_name}</p><p className="text-[11px] text-gray-400">{d.phone}</p></td>
                        <td className="py-3.5 px-3 text-right font-semibold text-gray-700">{formatVND(d.bucket_0_30)}</td>
                        <td className="py-3.5 px-3 text-right font-semibold text-gray-700">{formatVND(d.bucket_31_60)}</td>
                        <td className="py-3.5 px-3 text-right font-semibold text-amber-700">{formatVND(d.bucket_61_90)}</td>
                        <td className="py-3.5 px-3 text-right font-extrabold text-rose-600">{Number(d.bucket_over_90) > 0 ? formatVND(d.bucket_over_90) : '-'}</td>
                        <td className="py-3.5 px-3 text-right font-extrabold text-sm text-[#0B4E3A]">{formatVND(d.total_debt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>

            <div className="lg:col-span-4 card-friendly p-5 space-y-4">
              {selectedDebt ? (
                <>
                  <div className="pb-3 border-b border-gray-100">
                    <span className="text-[11px] font-bold text-emerald-700">Sổ theo dõi thu nợ</span>
                    <h3 className="heading-friendly text-xl font-extrabold text-gray-900">{selectedDebt.full_name}</h3>
                    <p className="text-xs text-gray-500">{selectedDebt.phone} · {selectedDebt.address_text}</p>
                  </div>
                  <div className="p-4 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4] space-y-2 text-xs">
                    <div className="flex justify-between"><span className="text-gray-500">Tổng nợ hiện tại:</span><span className="font-extrabold text-gray-900 text-sm">{formatVND(selectedDebt.total_debt)}</span></div>
                    <div className="flex justify-between"><span className="text-gray-500">Đã trả tích lũy:</span><span className="font-bold text-[#15803D]">{formatVND(selectedDebt.total_paid)}</span></div>
                  </div>
                  {selectedDebt.note && (
                    <div className="p-3.5 rounded-2xl bg-[#EAF7EF] border border-[#CDE7D7] text-xs">
                      <span className="font-extrabold text-[#0B4E3A] block">Ghi chú:</span>
                      <p className="text-gray-700 mt-0.5">{selectedDebt.note}</p>
                    </div>
                  )}
                  {isAdmin && (
                    <button onClick={() => setPaymentModal(true)} className="btn-duo-leaf w-full py-3 text-xs">
                      + Lập phiếu thu tiền khách trả
                    </button>
                  )}
                </>
              ) : (
                <p className="text-xs text-gray-400 text-center py-8">Chọn khách hàng để xem.</p>
              )}
            </div>
          </div>
        </>
      )}

      {activeTab === 'FINANCE' && (
        <div className="card-friendly p-5 space-y-4">
          <h2 className="heading-friendly text-lg font-extrabold text-gray-900">Hạch toán chi phí &amp; lợi nhuận từng chuồng nuôi</h2>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-[#F6FBF8] text-gray-400 font-extrabold uppercase border-y border-gray-100">
                <tr>
                  <th className="py-3 px-3">Chuồng / Trại</th>
                  <th className="py-3 px-3 text-right">Doanh thu bán heo</th>
                  <th className="py-3 px-3 text-right">Tiền giống</th>
                  <th className="py-3 px-3 text-right">Tiền cám</th>
                  <th className="py-3 px-3 text-right">Thuốc &amp; Nhân công</th>
                  <th className="py-3 px-3 text-right">Lợi nhuận / Vốn đã chi</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {farmProfit.map((r) => {
                  const net = Number(r.revenue) - (Number(r.seed_cost) + Number(r.feed_cost) + Number(r.medicine_cost) + Number(r.labor_cost));
                  return (
                    <tr key={r.allocation_id} className="hover:bg-[#F8FCFA]">
                      <td className="py-3.5 px-3"><p className="font-bold text-gray-900">{r.farm_name} · {r.pen_name}</p><p className="text-[11px] text-gray-400">{r.batch_code} · {r.current_qty}/{r.initial_qty} con</p></td>
                      <td className="py-3.5 px-3 text-right font-bold text-gray-900">{Number(r.revenue) > 0 ? formatVND(r.revenue) : 'Chưa xuất bán'}</td>
                      <td className="py-3.5 px-3 text-right text-gray-600">-{formatVND(r.seed_cost)}</td>
                      <td className="py-3.5 px-3 text-right text-gray-600">-{formatVND(r.feed_cost)}</td>
                      <td className="py-3.5 px-3 text-right text-gray-600">-{formatVND(Number(r.medicine_cost) + Number(r.labor_cost))}</td>
                      <td className="py-3.5 px-3 text-right font-extrabold text-sm">
                        <span className={net >= 0 ? 'text-[#15803D]' : 'text-amber-600'}>
                          {net >= 0 ? `+${formatVND(net)}` : `Đang đầu tư ${formatVND(Math.abs(net))}`}
                        </span>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {paymentModal && selectedDebt && (
        <div className="fixed inset-0 z-50 bg-black/40 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl border-2 border-[#D7EAE0] shadow-2xl max-w-md w-full p-6 space-y-4 animate-pop">
            <div className="flex items-center justify-between pb-3 border-b border-gray-100">
              <h3 className="heading-friendly text-lg font-extrabold text-gray-900">Ghi nhận khách trả nợ</h3>
              <button onClick={() => setPaymentModal(false)} className="text-gray-400 cursor-pointer"><X size={18} /></button>
            </div>
            <form onSubmit={handleRecordSettlement} className="space-y-4 text-xs">
              <div className="p-3.5 rounded-2xl bg-[#EEF8F2] text-[#0B4E3A]">
                Khách hàng: <strong>{selectedDebt.full_name}</strong> · Đang nợ: <strong>{formatVND(selectedDebt.total_debt)}</strong>
              </div>
              <div>
                <label className="block font-bold text-gray-700 mb-1">Số tiền khách thanh toán (VNĐ)</label>
                <input type="number" min="1000" required value={payAmount} onChange={(e) => setPayAmount(e.target.value)} className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 text-sm font-extrabold text-[#15803D]" />
              </div>
              <div>
                <label className="block font-bold text-gray-700 mb-1">Ghi chú phiếu thu</label>
                <input type="text" value={payNote} onChange={(e) => setPayNote(e.target.value)} className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200" />
              </div>
              <div className="flex gap-2 pt-2">
                <button type="button" onClick={() => setPaymentModal(false)} className="flex-1 py-2.5 rounded-xl border border-gray-200 font-bold text-gray-600 cursor-pointer">Hủy</button>
                <button type="submit" className="btn-duo-leaf flex-1 py-2.5 text-xs">Xác nhận thu tiền</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default DebtAndFinancePage;
