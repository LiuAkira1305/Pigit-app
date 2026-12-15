import React, { useState, useEffect, useCallback } from 'react';
import { CheckCircle2, Edit3, XCircle, Lock, Clock, Check, X } from 'lucide-react';
import AnimatedIcon from '../components/common/AnimatedIcon';
import { apiFetch, getCurrentUser } from '../services/api';

const statusLabelMap = {
  PENDING: 'Chờ duyệt',
  CONFIRMED: 'Đã vào Sổ chính',
  ADJUSTED: 'Đã chỉnh & chốt sổ',
  CANCELLED: 'Đã hủy phiếu'
};

const formatVND = (val) => new Intl.NumberFormat('vi-VN').format(Math.round(Number(val) || 0)) + 'đ';

const DraftLedgerPage = () => {
  const user = getCurrentUser();
  const isAdmin = user?.roleCode === 'ADMIN';

  const [drafts, setDrafts] = useState([]);
  const [selectedDraft, setSelectedDraft] = useState(null);
  const [statusFilter, setStatusFilter] = useState('PENDING');
  const [adjustModal, setAdjustModal] = useState(false);
  const [adjustedAmount, setAdjustedAmount] = useState(0);
  const [adjustNote, setAdjustNote] = useState('Điều chỉnh lại chiết khấu theo số bao thực lấy');
  const [toast, setToast] = useState('');

  const triggerToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(''), 3500);
  };

  const loadDrafts = useCallback(async () => {
    try {
      const rows = await apiFetch('/drafts');
      setDrafts(rows || []);
      if (rows?.length) {
        setSelectedDraft((prev) => {
          const found = prev ? rows.find((r) => r.draft_id === prev.draft_id) : null;
          const pick = found || rows[0];
          setAdjustedAmount(pick.amount);
          return pick;
        });
      }
    } catch (err) {
      triggerToast(err.message);
    }
  }, []);

  useEffect(() => {
    loadDrafts();
  }, [loadDrafts]);

  const pendingDrafts = drafts.filter((d) => d.status === 'PENDING');
  const confirmedCount = drafts.filter((d) => d.status === 'CONFIRMED').length;
  const adjustedCount = drafts.filter((d) => d.status === 'ADJUSTED').length;

  const filteredDrafts = drafts.filter((d) => statusFilter === 'ALL' || d.status === statusFilter);

  const isCounterSaleDraft = (draft) =>
    draft?.is_counter_sale === true || draft?.draft_kind === 'COUNTER_SALE';

  const handleConfirmCommit = async (draft) => {
    try {
      const path = isCounterSaleDraft(draft)
        ? `/orders/counter-sale-drafts/${draft.draft_id}/confirm`
        : `/drafts/${draft.draft_id}/confirm`;
      const res = await apiFetch(path, { method: 'POST' });
      triggerToast(res.message);
      loadDrafts();
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const handleAdjustAndCommit = async (e) => {
    e.preventDefault();
    try {
      const res = await apiFetch(`/drafts/${selectedDraft.draft_id}/adjust`, {
        method: 'POST',
        body: JSON.stringify({ newAmount: Number(adjustedAmount), note: adjustNote })
      });
      triggerToast(res.message);
      setAdjustModal(false);
      loadDrafts();
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const handleCancelDraft = async (draft) => {
    try {
      const res = await apiFetch(`/drafts/${draft.draft_id}/cancel`, {
        method: 'POST',
        body: JSON.stringify({ reason: 'Chủ đại lý hủy phiếu nháp' })
      });
      triggerToast(res.message);
      loadDrafts();
    } catch (err) {
      triggerToast(err.message);
    }
  };

  return (
    <div className="space-y-5 animate-pop">
      {toast && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#0B4E3A] text-white px-5 py-3.5 rounded-2xl shadow-xl border border-emerald-400/30 flex items-center gap-3 text-xs font-bold">
          <CheckCircle2 size={18} className="text-emerald-300 shrink-0" />
          <span>{toast}</span>
        </div>
      )}

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-gradient-to-br from-[#0B4E3A] to-[#136B4E] text-white rounded-3xl p-5 shadow-soft flex items-center justify-between">
          <div>
            <p className="text-xs text-emerald-100 font-bold">Phiếu nháp chờ duyệt</p>
            <p className="heading-friendly text-[28px] font-extrabold mt-1">{pendingDrafts.length} phiếu</p>
            <span className="text-[11px] text-emerald-200 block mt-1">
              Tổng: {formatVND(pendingDrafts.reduce((s, d) => s + Number(d.amount), 0))}
            </span>
          </div>
          <div className="w-12 h-12 rounded-2xl bg-white/15 flex items-center justify-center"><AnimatedIcon name="ledger" size={28} /></div>
        </div>

        <div className="card-friendly p-5 border-amber-200 flex items-center justify-between">
          <div>
            <p className="text-xs text-amber-700 font-bold">Công nợ trong phiếu chờ</p>
            <p className="heading-friendly text-[22px] font-extrabold text-amber-600 mt-1">{formatVND(pendingDrafts.filter((d) => d.transaction_type === 'DEBT').reduce((s, d) => s + Number(d.amount), 0))}</p>
            <span className="text-[11px] text-amber-700 font-semibold block mt-1">Chờ chủ đại lý đồng ý</span>
          </div>
          <div className="w-12 h-12 rounded-2xl bg-amber-50 flex items-center justify-center"><AnimatedIcon name="warning" size={28} /></div>
        </div>

        <div className="card-friendly p-5 flex items-center justify-between">
          <div>
            <p className="text-xs text-gray-500 font-bold">Đã chuyển vào Sổ chính</p>
            <p className="heading-friendly text-[28px] font-extrabold text-[#15803D] mt-1">{confirmedCount} phiếu</p>
            <span className="text-[11px] text-gray-500 block mt-1">Đã khóa vĩnh viễn</span>
          </div>
          <div className="w-12 h-12 rounded-2xl bg-emerald-50 flex items-center justify-center"><AnimatedIcon name="check" size={28} /></div>
        </div>

        <div className="card-friendly p-5 flex items-center justify-between">
          <div>
            <p className="text-xs text-gray-500 font-bold">Phiếu có chỉnh lại tiền</p>
            <p className="heading-friendly text-[28px] font-extrabold text-gray-900 mt-1">{adjustedCount} phiếu</p>
            <span className="text-[11px] text-gray-500 block mt-1">Lưu rõ lịch sử sửa</span>
          </div>
          <div className="w-12 h-12 rounded-2xl bg-sky-50 flex items-center justify-center"><AnimatedIcon name="sparkles" size={28} /></div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        <div className="lg:col-span-7 card-friendly p-5">
          <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
            <div className="flex items-center gap-1.5 bg-[#F4FAF6] p-1 rounded-2xl border border-[#DFEDE4]">
              {[
                { id: 'PENDING', label: `Chờ duyệt (${pendingDrafts.length})` },
                { id: 'CONFIRMED', label: 'Đã chốt sổ' },
                { id: 'ALL', label: 'Tất cả' }
              ].map((t) => (
                <button
                  key={t.id}
                  onClick={() => setStatusFilter(t.id)}
                  className={`px-3.5 py-1.5 rounded-xl text-xs font-bold transition-all cursor-pointer ${
                    statusFilter === t.id ? 'bg-[#0B4E3A] text-white' : 'text-gray-600'
                  }`}
                >
                  {t.label}
                </button>
              ))}
            </div>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-[#F6FBF8] text-gray-400 font-extrabold uppercase border-y border-gray-100">
                <tr>
                  <th className="py-3 px-3">Mã phiếu / Ngày</th>
                  <th className="py-3 px-3">Khách hàng &amp; Nội dung</th>
                  <th className="py-3 px-3">Tình trạng</th>
                  <th className="py-3 px-3 text-right">Số tiền</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {filteredDrafts.map((d) => (
                    <tr
                      key={d.draft_id}
                      onClick={() => { setSelectedDraft(d); setAdjustedAmount(d.amount); }}
                      className={`cursor-pointer transition-colors ${
                        selectedDraft?.draft_id === d.draft_id ? 'bg-[#EEF8F2] border-l-4 border-l-[#16A34A]' : 'hover:bg-[#F8FCFA]'
                      }`}
                    >
                      <td className="py-3.5 px-3">
                        <p className="font-extrabold text-[#0B4E3A]">DN-{d.draft_id}</p>
                        <p className="text-[11px] text-gray-400">{d.transaction_date}</p>
                      </td>
                      <td className="py-3.5 px-3">
                        <p className="font-bold text-gray-900">{d.customer_name}</p>
                        <p className="text-[11px] text-gray-500">{d.note}</p>
                      </td>
                      <td className="py-3.5 px-3">
                        {d.status !== 'PENDING' ? (
                          <span className="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-emerald-100 text-[#0B4E3A]">
                            {d.main_ledger_id ? `SC-${d.main_ledger_id}` : statusLabelMap[d.status]}
                          </span>
                        ) : (
                          <span className="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-teal-50 text-teal-700 border border-teal-200">
                            Chờ duyệt
                          </span>
                        )}
                      </td>
                      <td className="py-3.5 px-3 text-right">
                        <p className={`font-extrabold text-sm ${d.transaction_type === 'PAYMENT' ? 'text-[#16A34A]' : 'text-gray-900'}`}>
                          {d.transaction_type === 'PAYMENT' ? `-${formatVND(d.amount)}` : formatVND(d.amount)}
                        </p>
                      </td>
                    </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        {/* Right Review */}
        <div className="lg:col-span-5 card-friendly p-5 space-y-4">
          {selectedDraft ? (
            <>
              <div className="flex items-center justify-between pb-3 border-b border-gray-100">
                <div>
                  <span className="text-[11px] text-emerald-700 font-bold block">Kiểm tra phiếu nháp</span>
                  <h2 className="heading-friendly text-2xl font-extrabold text-gray-900">DN-{selectedDraft.draft_id}</h2>
                </div>
                <span className={`px-3 py-1 rounded-full text-xs font-bold flex items-center gap-1.5 ${
                  selectedDraft.status === 'PENDING' ? 'bg-amber-100 text-amber-800' : 'bg-[#0B4E3A] text-white'
                }`}>
                  {selectedDraft.status === 'PENDING' ? <Clock size={13} /> : <Lock size={13} />}
                  {statusLabelMap[selectedDraft.status]}
                </span>
              </div>

              <div className="p-4 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4] space-y-2.5 text-xs">
                <div className="flex justify-between"><span className="text-gray-500">Khách hàng:</span><span className="font-bold text-gray-900">{selectedDraft.customer_name} ({selectedDraft.customer_phone})</span></div>
                <div className="flex justify-between"><span className="text-gray-500">Người lập phiếu:</span><span className="font-semibold text-[#0B4E3A]">{selectedDraft.created_by_name}</span></div>
                <div className="flex justify-between"><span className="text-gray-500">Loại phiếu:</span>
                  <span className="font-bold text-gray-800">
                    {isCounterSaleDraft(selectedDraft) ? 'Bán tại quầy (chờ trừ kho)' : 'Nháp sổ thường'}
                  </span>
                </div>
                {isCounterSaleDraft(selectedDraft) && (
                  <div className="flex justify-between"><span className="text-gray-500">Tiền mặt kèm theo:</span><span className="font-bold text-emerald-700">{formatVND(selectedDraft.cash_amount || 0)}</span></div>
                )}
                <div className="flex justify-between"><span className="text-gray-500">Nội dung:</span><span className="font-bold text-gray-800 text-right max-w-[220px]">{selectedDraft.note}</span></div>
                <div className="flex justify-between pt-2 border-t border-gray-200/70 items-baseline">
                  <span className="font-bold text-gray-700">Số tiền trên phiếu:</span>
                  <span className="heading-friendly text-xl font-extrabold text-[#0B4E3A]">{formatVND(selectedDraft.amount)}</span>
                </div>
              </div>

              {selectedDraft.status === 'PENDING' ? (
                isAdmin ? (
                  <div className="space-y-2.5 pt-1">
                    <button onClick={() => handleConfirmCommit(selectedDraft)} className="btn-duo-leaf w-full py-3 text-xs">
                      <Check size={16} strokeWidth={2.5} />
                      {isCounterSaleDraft(selectedDraft)
                        ? 'Duyệt bán tại quầy (trừ kho + DEBT/PAYMENT)'
                        : 'Duyệt & Ghi vào Sổ chính'}
                    </button>
                    <div className="grid grid-cols-2 gap-2">
                      {!isCounterSaleDraft(selectedDraft) && (
                        <button onClick={() => setAdjustModal(true)} className="py-2.5 rounded-2xl bg-amber-50 hover:bg-amber-100 text-amber-800 border-2 border-amber-200 text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer">
                          <Edit3 size={14} /> Chỉnh tiền &amp; Duyệt
                        </button>
                      )}
                      <button onClick={() => handleCancelDraft(selectedDraft)} className={`py-2.5 rounded-2xl bg-rose-50 hover:bg-rose-100 text-rose-700 border-2 border-rose-200 text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer ${isCounterSaleDraft(selectedDraft) ? 'col-span-2' : ''}`}>
                        <XCircle size={14} /> Hủy phiếu này
                      </button>
                    </div>
                  </div>
                ) : (
                  <div className="p-3.5 rounded-2xl bg-amber-50 border border-amber-200 text-xs text-amber-800 font-semibold">
                    Phiếu đang chờ Chủ đại lý xác nhận để đưa vào Sổ chính (nhân viên không được tự duyệt phiếu).
                  </div>
                )
              ) : (
                <div className="p-3.5 rounded-2xl bg-emerald-50 border border-emerald-200 text-xs text-emerald-800 flex items-center gap-2">
                  <AnimatedIcon name="check" size={20} />
                  <span>Đã được xử lý bởi <strong>{selectedDraft.processed_by_name}</strong> và khóa vĩnh viễn.</span>
                </div>
              )}
            </>
          ) : (
            <p className="text-xs text-gray-400 text-center py-8">Chọn phiếu nháp để xem chi tiết.</p>
          )}
        </div>
      </div>

      {adjustModal && selectedDraft && (
        <div className="fixed inset-0 z-50 bg-black/40 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl border-2 border-[#D7EAE0] shadow-2xl max-w-md w-full p-6 space-y-4 animate-pop">
            <div className="flex items-center justify-between pb-3 border-b border-gray-100">
              <h3 className="heading-friendly text-lg font-extrabold text-gray-900">Chỉnh lại số tiền DN-{selectedDraft.draft_id}</h3>
              <button onClick={() => setAdjustModal(false)} className="text-gray-400 cursor-pointer"><X size={18} /></button>
            </div>
            <form onSubmit={handleAdjustAndCommit} className="space-y-4 text-xs">
              <div className="p-3.5 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4]">
                Số tiền ban đầu: <strong>{formatVND(selectedDraft.amount)}</strong>
              </div>
              <div>
                <label className="block font-bold text-gray-700 mb-1">Số tiền chốt vào Sổ chính (VNĐ)</label>
                <input type="number" required value={adjustedAmount} onChange={(e) => setAdjustedAmount(e.target.value)} className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 text-sm font-extrabold text-[#0B4E3A]" />
              </div>
              <div>
                <label className="block font-bold text-gray-700 mb-1">Lý do chỉnh lại</label>
                <input type="text" required value={adjustNote} onChange={(e) => setAdjustNote(e.target.value)} className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200" />
              </div>
              <div className="flex gap-2 pt-2">
                <button type="button" onClick={() => setAdjustModal(false)} className="flex-1 py-2.5 rounded-xl border border-gray-200 font-bold text-gray-600 cursor-pointer">Hủy</button>
                <button type="submit" className="btn-duo-leaf flex-1 py-2.5 text-xs">Lưu &amp; Chốt Sổ Chính</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default DraftLedgerPage;
