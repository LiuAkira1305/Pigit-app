import React, { useState } from 'react';
import {
  FileText,
  CheckCircle2,
  ShieldCheck,
  AlertTriangle,
  Printer,
  Edit3,
  XCircle,
  Lock,
  ArrowRight,
  Search,
  User,
  Clock,
  Check,
  X
} from 'lucide-react';

const initialDrafts = [
  {
    draftId: 'DN-0348',
    customerId: 'KH-0104',
    customerName: 'Nguyễn Thị Hoa',
    phone: '0935 719 404',
    address: 'Thôn Phong Nam, Hòa Châu',
    type: 'DEBT',
    amount: 14400000,
    itemsSummary: '30 bao CP 551 (25kg) · Lô LOT-2609-04',
    createdBy: 'Trần Thị Mai (NV cao cấp)',
    createdAt: '26/09 ÂL · 04/11, 10:15',
    status: 'PENDING',
    exceedsCreditLimit: true,
    overAmount: 18880000,
    note: 'Khách xin lấy cám gấp cho đàn heo sắp xuất chuồng tuần tới'
  },
  {
    draftId: 'DN-0347',
    customerId: 'KH-0101',
    customerName: 'Lê Văn Hùng',
    phone: '0905 214 387',
    address: 'Thôn 3, Hòa Phong',
    type: 'DEBT',
    amount: 9600000,
    itemsSummary: '20 bao CP 551 (25kg) · Lô LOT-2609-04',
    createdBy: 'Trần Thị Mai (NV cao cấp)',
    createdAt: '26/09 ÂL · 04/11, 09:42',
    status: 'PENDING',
    exceedsCreditLimit: false,
    overAmount: 0,
    note: 'Khách tự chở bằng xe ba gác tại cửa hàng'
  },
  {
    draftId: 'DN-0346',
    customerId: 'KH-0103',
    customerName: 'Võ Minh Tuấn',
    phone: '0983 115 602',
    address: 'Xóm Đông, Điện Thọ',
    type: 'PAYMENT',
    amount: 12000000,
    itemsSummary: 'Thu tiền mặt trả nợ cám tại quầy',
    createdBy: 'Trần Thị Mai (NV cao cấp)',
    createdAt: '26/09 ÂL · 04/11, 08:50',
    status: 'PENDING',
    exceedsCreditLimit: false,
    overAmount: 0,
    note: 'Phiếu thu tiền mặt số PT-1104, chờ Admin kiểm tiền và duyệt'
  },
  {
    draftId: 'DN-0345',
    customerId: 'KH-0102',
    customerName: 'Phạm Thị Lan',
    phone: '0914 882 190',
    address: 'Gần cầu Hào Lễ, Điện Thọ',
    type: 'DEBT',
    amount: 20250000,
    itemsSummary: '50 bao Anco 9104 (25kg) · Lô LOT-2610-05',
    createdBy: 'Trần Thị Mai (NV cao cấp)',
    createdAt: '25/09 ÂL · 03/11, 16:30',
    status: 'PENDING',
    exceedsCreditLimit: true,
    overAmount: 17050000,
    note: 'Đại lý VIP nhập sỉ đầu tháng'
  },
  {
    draftId: 'DN-0342',
    customerId: 'KH-0101',
    customerName: 'Lê Văn Hùng',
    phone: '0905 214 387',
    address: 'Thôn 3, Hòa Phong',
    type: 'DEBT',
    amount: 13650000,
    itemsSummary: '20 bao CP 551 · 10 bao Anco 9104',
    createdBy: 'Trần Thị Mai (NV cao cấp)',
    createdAt: '26/09 ÂL · 04/11, 08:12',
    status: 'CONFIRMED',
    processedBy: 'Nguyễn Văn Phúc (Admin)',
    processedAt: '26/09 ÂL · 04/11, 09:40',
    mainLedgerRef: 'SC-1184',
    exceedsCreditLimit: false,
    note: 'Đã khóa và đẩy sang Sổ chính'
  }
];

const formatVND = (val) => new Intl.NumberFormat('vi-VN').format(Math.round(val)) + 'đ';

const DraftLedgerPage = () => {
  const [drafts, setDrafts] = useState(initialDrafts);
  const [selectedDraft, setSelectedDraft] = useState(initialDrafts[0]);
  const [statusFilter, setStatusFilter] = useState('PENDING');
  const [adjustModal, setAdjustModal] = useState(false);
  const [adjustedAmount, setAdjustedAmount] = useState(selectedDraft.amount);
  const [adjustNote, setAdjustNote] = useState('Điều chỉnh lại chiết khấu bao cho khách');
  const [toast, setToast] = useState('');

  const triggerToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(''), 3500);
  };

  const pendingCount = drafts.filter(d => d.status === 'PENDING').length;
  const overLimitCount = drafts.filter(d => d.status === 'PENDING' && d.exceedsCreditLimit).length;

  const filteredDrafts = drafts.filter(d => statusFilter === 'ALL' || d.status === statusFilter);

  // Admin Action: CONFIRM -> Commit to Main Ledger
  const handleConfirmCommit = (draft) => {
    const newLedgerCode = `SC-118${drafts.length + 1}`;
    const updated = drafts.map(d =>
      d.draftId === draft.draftId
        ? {
            ...d,
            status: 'CONFIRMED',
            processedBy: 'Nguyễn Văn Phúc (Admin)',
            processedAt: 'Vừa xong',
            mainLedgerRef: newLedgerCode
          }
        : d
    );
    setDrafts(updated);
    const nextSelected = updated.find(d => d.draftId === draft.draftId);
    setSelectedDraft(nextSelected);
    triggerToast(`Đã duyệt Commit bút toán ${draft.draftId} -> Sinh mã Sổ chính ${newLedgerCode} ( Nguồn A - Đã khóa )!`);
  };

  // Admin Action: ADJUST & COMMIT
  const handleAdjustAndCommit = (e) => {
    e.preventDefault();
    const newLedgerCode = `SC-118${drafts.length + 2}`;
    const updated = drafts.map(d =>
      d.draftId === selectedDraft.draftId
        ? {
            ...d,
            status: 'ADJUSTED',
            oldAmount: d.amount,
            amount: Number(adjustedAmount),
            processedBy: 'Nguyễn Văn Phúc (Admin)',
            processedAt: 'Vừa xong',
            mainLedgerRef: newLedgerCode,
            note: `${d.note} | Admin sửa: ${adjustNote}`
          }
        : d
    );
    setDrafts(updated);
    setSelectedDraft(updated.find(d => d.draftId === selectedDraft.draftId));
    setAdjustModal(false);
    triggerToast(`Đã sửa số tiền (${formatVND(selectedDraft.amount)} -> ${formatVND(adjustedAmount)}) và Commit vào Sổ chính ${newLedgerCode}!`);
  };

  // Admin Action: CANCEL draft
  const handleCancelDraft = (draft) => {
    const updated = drafts.map(d =>
      d.draftId === draft.draftId
        ? { ...d, status: 'CANCELLED', processedBy: 'Nguyễn Văn Phúc (Admin)', processedAt: 'Vừa xong' }
        : d
    );
    setDrafts(updated);
    setSelectedDraft(updated.find(d => d.draftId === draft.draftId));
    triggerToast(`Đã hủy bút toán nháp ${draft.draftId} và ghi nhận vào ledger_audit_logs!`);
  };

  return (
    <div className="space-y-5">
      {toast && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#0B4E3A] text-white px-5 py-3.5 rounded-2xl shadow-xl border border-emerald-400/30 flex items-center gap-3 text-xs font-bold">
          <CheckCircle2 size={18} className="text-emerald-300 shrink-0" />
          <span>{toast}</span>
        </div>
      )}

      {/* 4 KPI Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-[#0B4E3A] text-white rounded-2xl p-5 shadow-xs flex items-center justify-between">
          <div>
            <p className="text-xs text-emerald-200/90 font-semibold">Đơn nháp chờ Admin duyệt</p>
            <p className="text-[28px] font-black tracking-tight mt-1">{pendingCount} bút toán</p>
            <span className="text-[11px] text-emerald-300 block mt-1">
              Tổng giá trị: 56.250.000đ
            </span>
          </div>
          <div className="w-11 h-11 rounded-xl bg-white/10 flex items-center justify-center">
            <FileText size={22} />
          </div>
        </div>

        <div className="bg-white rounded-2xl p-5 border border-amber-200/80 shadow-xs flex items-center justify-between">
          <div>
            <p className="text-xs text-amber-700 font-bold">Cần duyệt Vượt hạn mức &theta;_u</p>
            <p className="text-[28px] font-black text-amber-600 tracking-tight mt-1">{overLimitCount} đơn</p>
            <span className="text-[11px] text-amber-700 font-semibold block mt-1">
              Yêu cầu quyền Admin Override
            </span>
          </div>
          <div className="w-11 h-11 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center">
            <AlertTriangle size={22} />
          </div>
        </div>

        <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-xs flex items-center justify-between">
          <div>
            <p className="text-xs text-gray-400 font-semibold">Đã Commit sang Sổ chính hôm nay</p>
            <p className="text-[28px] font-black text-emerald-700 tracking-tight mt-1">14 đơn</p>
            <span className="text-[11px] text-gray-500 block mt-1">
              Tự động khóa trigger `trg_draft_bu`
            </span>
          </div>
          <div className="w-11 h-11 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center">
            <ShieldCheck size={22} />
          </div>
        </div>

        <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-xs flex items-center justify-between">
          <div>
            <p className="text-xs text-gray-400 font-semibold">Đơn nháp sửa số tiền (`ADJUSTED`)</p>
            <p className="text-[28px] font-black text-gray-900 tracking-tight mt-1">2 đơn</p>
            <span className="text-[11px] text-gray-500 block mt-1">
              Giữ nguyên gốc ở `draft_ledgers`
            </span>
          </div>
          <div className="w-11 h-11 rounded-xl bg-gray-100 text-gray-700 flex items-center justify-center">
            <Edit3 size={22} />
          </div>
        </div>
      </div>

      {/* Immutability Rule Banner */}
      <div className="bg-[#EEF6F2] border border-[#D9E9DF] rounded-2xl px-4 py-3 flex flex-wrap items-center justify-between gap-2 text-xs text-gray-700">
        <div className="flex items-center gap-2.5">
          <Lock size={16} className="text-[#0B4E3A] shrink-0" />
          <span>
            <strong className="text-[#0B4E3A]">Quy tắc Sổ nháp &rarr; Sổ chính (`draft_ledgers` &rarr; `main_ledgers`):</strong> Nhân viên chỉ được sửa/in phiếu khi trạng thái là <code className="bg-white px-1.5 py-0.5 rounded font-bold">PENDING</code>. Ngay khi Admin bấm <strong>Duyệt & Commit</strong>, bút toán nháp bị khóa vĩnh viễn và sinh dòng bất biến bên Sổ chính.
          </span>
        </div>
        <span className="font-bold text-[#0B4E3A]">STT 13 & STT 14 · FR-ADM-02</span>
      </div>

      {/* Main Split Grid: Draft List (7 cols) + Admin Review & Commit Panel (5 cols) */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        {/* Left: Draft List */}
        <div className="lg:col-span-7 bg-white rounded-2xl border border-gray-100 shadow-xs p-5">
          <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
            <div className="flex items-center gap-1.5 bg-[#F7FAF8] p-1 rounded-xl border border-gray-200">
              {[
                { id: 'PENDING', label: `Chờ duyệt (${pendingCount})` },
                { id: 'CONFIRMED', label: 'Đã Commit' },
                { id: 'ALL', label: 'Tất cả' }
              ].map((t) => (
                <button
                  key={t.id}
                  onClick={() => setStatusFilter(t.id)}
                  className={`px-3 py-1.5 rounded-lg text-xs font-bold transition-all cursor-pointer ${
                    statusFilter === t.id ? 'bg-[#0B4E3A] text-white' : 'text-gray-600 hover:text-gray-900'
                  }`}
                >
                  {t.label}
                </button>
              ))}
            </div>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-[#F7FAF8] text-gray-400 font-bold uppercase border-y border-gray-100">
                <tr>
                  <th className="py-3 px-3">Mã Nháp / Giờ tạo</th>
                  <th className="py-3 px-3">Khách hàng & Nội dung</th>
                  <th className="py-3 px-3">Cờ Tín dụng</th>
                  <th className="py-3 px-3 text-right">Số tiền NV nhập</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {filteredDrafts.map((d) => (
                  <tr
                    key={d.draftId}
                    onClick={() => {
                      setSelectedDraft(d);
                      setAdjustedAmount(d.amount);
                    }}
                    className={`cursor-pointer transition-colors ${
                      selectedDraft.draftId === d.draftId
                        ? 'bg-[#EEF6F2]/80 border-l-4 border-l-[#0B4E3A]'
                        : 'hover:bg-gray-50'
                    }`}
                  >
                    <td className="py-3.5 px-3">
                      <p className="font-bold text-[#0B4E3A]">{d.draftId}</p>
                      <p className="text-[10px] text-gray-400">{d.createdAt}</p>
                    </td>
                    <td className="py-3.5 px-3">
                      <p className="font-bold text-gray-900">{d.customerName}</p>
                      <p className="text-[11px] text-gray-500">{d.itemsSummary}</p>
                    </td>
                    <td className="py-3.5 px-3">
                      {d.status !== 'PENDING' ? (
                        <span className="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-emerald-100 text-[#0B4E3A]">
                          Đã khóa ({d.mainLedgerRef || d.status})
                        </span>
                      ) : d.exceedsCreditLimit ? (
                        <span className="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-rose-100 text-rose-700 border border-rose-200">
                          Vượt θ (+{formatVND(d.overAmount)})
                        </span>
                      ) : (
                        <span className="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-teal-50 text-teal-700 border border-teal-200">
                          Trong hạn mức θ
                        </span>
                      )}
                    </td>
                    <td className="py-3.5 px-3 text-right">
                      <p className={`font-black text-sm ${d.type === 'PAYMENT' ? 'text-emerald-600' : 'text-gray-900'}`}>
                        {d.type === 'PAYMENT' ? `-${formatVND(d.amount)}` : formatVND(d.amount)}
                      </p>
                      <span className="text-[10px] text-gray-400">{d.type === 'PAYMENT' ? 'Thu nợ' : 'Ghi nợ'}</span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        {/* Right: Draft Inspector & Admin Commit Panel (STT 14) */}
        <div className="lg:col-span-5 bg-white rounded-2xl border border-gray-100 shadow-xs p-5 space-y-4">
          <div className="flex items-center justify-between pb-3 border-b border-gray-100">
            <div>
              <span className="text-[11px] text-gray-400 font-semibold block">Thẩm định Bút toán Nháp</span>
              <h2 className="text-xl font-black text-gray-900">{selectedDraft.draftId}</h2>
            </div>
            <span className={`px-3 py-1 rounded-full text-xs font-bold flex items-center gap-1 ${
              selectedDraft.status === 'PENDING'
                ? 'bg-amber-100 text-amber-800'
                : 'bg-[#0B4E3A] text-white'
            }`}>
              {selectedDraft.status === 'PENDING' ? <Clock size={13} /> : <Lock size={13} />}
              {selectedDraft.status === 'PENDING' ? 'Chờ Admin Duyệt' : `Đã khóa · ${selectedDraft.status}`}
            </span>
          </div>

          <div className="p-4 rounded-2xl bg-[#F7FAF8] border border-gray-100 space-y-2.5 text-xs">
            <div className="flex justify-between">
              <span className="text-gray-400">Khách hàng:</span>
              <span className="font-bold text-gray-900">{selectedDraft.customerName} ({selectedDraft.phone})</span>
            </div>
            <div className="flex justify-between">
              <span className="text-gray-400">Địa chỉ:</span>
              <span className="font-semibold text-gray-700">{selectedDraft.address}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-gray-400">Người lập phiếu:</span>
              <span className="font-semibold text-[#0B4E3A]">{selectedDraft.createdBy}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-gray-400">Chi tiết hàng hóa:</span>
              <span className="font-bold text-gray-800">{selectedDraft.itemsSummary}</span>
            </div>
            <div className="flex justify-between pt-2 border-t border-gray-200/70">
              <span className="font-bold text-gray-700">Số tiền phát sinh:</span>
              <span className="text-base font-black text-[#0B4E3A]">{formatVND(selectedDraft.amount)}</span>
            </div>
          </div>

          {selectedDraft.exceedsCreditLimit && selectedDraft.status === 'PENDING' && (
            <div className="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-xs text-rose-800 space-y-1">
              <div className="font-bold flex items-center gap-1.5 text-rose-700">
                <AlertTriangle size={15} /> Cảnh báo Vượt Trần Tín Dụng (&theta;_u):
              </div>
              <p>
                Đơn nháp này làm dư nợ của khách vượt hạn mức cho phép <strong>+{formatVND(selectedDraft.overAmount)}</strong>. Chỉ <strong>Admin</strong> mới có quyền phê duyệt đặc cách (Credit Override) để ghi vào Sổ chính.
              </p>
            </div>
          )}

          {selectedDraft.status === 'PENDING' ? (
            <div className="space-y-2.5 pt-2">
              <button
                onClick={() => handleConfirmCommit(selectedDraft)}
                className="w-full py-3 rounded-xl bg-[#0B4E3A] hover:bg-[#18684F] text-white text-xs font-bold shadow-md flex items-center justify-center gap-2 cursor-pointer transition-all"
              >
                <Check size={16} />
                {selectedDraft.exceedsCreditLimit
                  ? 'Duyệt Vượt Hạn Mức & Commit vào Sổ Chính'
                  : 'Duyệt & Commit vào Sổ Chính (Nguồn A)'}
              </button>

              <div className="grid grid-cols-2 gap-2">
                <button
                  onClick={() => setAdjustModal(true)}
                  className="py-2.5 rounded-xl bg-amber-50 hover:bg-amber-100 text-amber-800 border border-amber-200 text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer"
                >
                  <Edit3 size={14} /> Sửa số tiền & Duyệt
                </button>
                <button
                  onClick={() => handleCancelDraft(selectedDraft)}
                  className="py-2.5 rounded-xl bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200 text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer"
                >
                  <XCircle size={14} /> Hủy bỏ đơn nháp
                </button>
              </div>
            </div>
          ) : (
            <div className="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-xs text-emerald-800">
              ✓ Bút toán này đã được xử lý bởi <strong>{selectedDraft.processedBy}</strong> và khóa vĩnh viễn theo trigger <code>trg_draft_bu</code>.
            </div>
          )}

          <button
            onClick={() => triggerToast(`Đã xuất bản in Phiếu Tạm ${selectedDraft.draftId} cho khách ký nhận!`)}
            className="w-full py-2.5 rounded-xl border border-gray-200 hover:bg-gray-50 text-gray-700 text-xs font-bold flex items-center justify-center gap-2 cursor-pointer"
          >
            <Printer size={15} /> In Phiếu Xuất Tạm (`Draft Slip`)
          </button>
        </div>
      </div>

      {/* Modal Admin Sửa Số Tiền Trước Khi Commit */}
      {adjustModal && (
        <div className="fixed inset-0 z-50 bg-black/40 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl border border-gray-100 shadow-2xl max-w-md w-full p-6 space-y-4">
            <div className="flex items-center justify-between pb-3 border-b border-gray-100">
              <h3 className="text-base font-bold text-gray-900">Admin Sửa Số Tiền & Commit ({selectedDraft.draftId})</h3>
              <button onClick={() => setAdjustModal(false)} className="text-gray-400 hover:text-gray-600">
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleAdjustAndCommit} className="space-y-4 text-xs">
              <div className="p-3 rounded-xl bg-[#F7FAF8] border border-gray-200">
                Số tiền gốc nhân viên nhập (`old_amount`): <strong>{formatVND(selectedDraft.amount)}</strong> (Giữ nguyên trong `draft_ledgers` để đối chiếu)
              </div>
              <div>
                <label className="block font-bold text-gray-700 mb-1">Số tiền thực tế đưa vào Sổ chính (`new_amount`)</label>
                <input
                  type="number"
                  required
                  value={adjustedAmount}
                  onChange={(e) => setAdjustedAmount(e.target.value)}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-gray-200 text-sm font-black text-[#0B4E3A]"
                />
              </div>
              <div>
                <label className="block font-bold text-gray-700 mb-1">Lý do điều chỉnh (Lưu vào `ledger_audit_logs`)</label>
                <input
                  type="text"
                  required
                  value={adjustNote}
                  onChange={(e) => setAdjustNote(e.target.value)}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-gray-200"
                />
              </div>
              <div className="flex gap-2 pt-2">
                <button type="button" onClick={() => setAdjustModal(false)} className="flex-1 py-2.5 rounded-xl border border-gray-200 font-bold text-gray-600">
                  Hủy
                </button>
                <button type="submit" className="flex-1 py-2.5 rounded-xl bg-[#0B4E3A] text-white font-bold">
                  Lưu & Commit Sổ Chính
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default DraftLedgerPage;

