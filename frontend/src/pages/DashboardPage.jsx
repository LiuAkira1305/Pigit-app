import React, { useState, useEffect, useCallback } from 'react';
import { useOutletContext } from 'react-router-dom';
import {
    RotateCcw,
    Plus,
    Filter,
    ChevronDown,
    Lock,
    Truck,
    Calculator,
    User,
    BookOpen,
    X,
    CheckCircle2,
    RefreshCw
} from 'lucide-react';
import AnimatedIcon from '../components/common/AnimatedIcon';
import { apiFetch, getCurrentUser } from '../services/api';

const SOURCE_LABELS = {
    all: 'Tất cả nguồn',
    DRAFT_APPROVED: 'Tại quầy',
    DELIVERY_SUCCESS: 'Xe giao',
    DELIVERY_MISMATCH_MANUAL: 'Chốt lệch giao',
    ADMIN_DIRECT: 'Ghi trực tiếp',
    ADMIN_ADJUSTMENT: 'Điều chỉnh'
};

const formatCurrency = (amount) => {
    if (amount === null || amount === undefined) return '-';
    return Math.abs(Number(amount)).toLocaleString('vi-VN');
};

const DashboardPage = () => {
    const { searchQuery } = useOutletContext() || {};
    const currentUser = getCurrentUser();
    const isAdmin = currentUser?.roleCode === 'ADMIN';

    const [entries, setEntries] = useState([]);
    const [summary, setSummary] = useState({ totalDebt: 0, totalDebit: 0, totalPaid: 0, adjustCount: 0, customerCount: 0 });
    const [customers, setCustomers] = useState([]);
    const [auditLogs, setAuditLogs] = useState([]);
    const [loading, setLoading] = useState(true);
    const [selectedTab, setSelectedTab] = useState('all');
    const [selectedSource, setSelectedSource] = useState('all');
    const [showSourceDropdown, setShowSourceDropdown] = useState(false);
    const [selectedItem, setSelectedItem] = useState(null);
    const [toast, setToast] = useState('');

    const [showNewDebitModal, setShowNewDebitModal] = useState(false);
    const [showAdjustModal, setShowAdjustModal] = useState(false);
    const [showLogModal, setShowLogModal] = useState(false);

    const [newCustomerId, setNewCustomerId] = useState('');
    const [newAmount, setNewAmount] = useState(4800000);
    const [newNote, setNewNote] = useState('10 bao CP 551 lấy tại quầy');

    const [adjustAmount, setAdjustAmount] = useState(-500000);
    const [adjustReason, setAdjustReason] = useState('Điều chỉnh lại đơn giá bán');
    const [adjustNote, setAdjustNote] = useState('');

    const triggerToast = (msg) => {
        setToast(msg);
        setTimeout(() => setToast(''), 3500);
    };

    const loadData = useCallback(async () => {
        setLoading(true);
        try {
            const [ledgerRes, custRes] = await Promise.all([
                apiFetch('/ledgers'),
                apiFetch('/customers')
            ]);
            setEntries(ledgerRes.entries || []);
            setSummary(ledgerRes.summary || {});
            setCustomers(custRes || []);
            if (custRes?.length && !newCustomerId) {
                setNewCustomerId(String(custRes[0].customer_id));
            }
            if (ledgerRes.entries?.length) {
                setSelectedItem((prev) =>
                    prev ? ledgerRes.entries.find((e) => e.ledger_id === prev.ledger_id) || ledgerRes.entries[0] : ledgerRes.entries[0]
                );
            }
        } catch (err) {
            triggerToast(err.message);
        } finally {
            setLoading(false);
        }
    }, [newCustomerId]);

    useEffect(() => {
        loadData();
    }, [loadData]);

    const openAuditLogs = async () => {
        setShowLogModal(true);
        try {
            const logs = await apiFetch('/ledgers/audit-logs');
            setAuditLogs(logs || []);
        } catch (err) {
            triggerToast(err.message);
        }
    };

    const handleCreateDraft = async (e) => {
        e.preventDefault();
        try {
            const res = await apiFetch('/drafts', {
                method: 'POST',
                body: JSON.stringify({
                    customerId: Number(newCustomerId),
                    transactionType: 'DEBT',
                    amount: Number(newAmount),
                    note: newNote
                })
            });
            triggerToast(res.message);
            setShowNewDebitModal(false);
        } catch (err) {
            triggerToast(err.message);
        }
    };

    const handleAdjustSubmit = async (e) => {
        e.preventDefault();
        if (!selectedItem) return;
        try {
            const res = await apiFetch('/ledgers/adjust', {
                method: 'POST',
                body: JSON.stringify({
                    ledgerId: selectedItem.ledger_id,
                    amount: Number(adjustAmount),
                    note: `${adjustReason}${adjustNote ? ' · ' + adjustNote : ''}`
                })
            });
            triggerToast(res.message);
            setShowAdjustModal(false);
            setAdjustNote('');
            loadData();
        } catch (err) {
            triggerToast(err.message);
        }
    };

    const filteredData = entries.filter((item) => {
        if (selectedTab === 'debit' && item.transaction_type !== 'DEBT') return false;
        if (selectedTab === 'payment' && (item.transaction_type !== 'PAYMENT' || item.source_type === 'ADMIN_ADJUSTMENT')) return false;
        if (selectedTab === 'adjust' && item.source_type !== 'ADMIN_ADJUSTMENT') return false;
        if (selectedSource !== 'all' && item.source_type !== selectedSource) return false;

        if (searchQuery && searchQuery.trim() !== '') {
            const q = searchQuery.toLowerCase();
            const code = `sc-${item.ledger_id}`;
            if (
                !code.includes(q) &&
                !(item.customer_name || '').toLowerCase().includes(q) &&
                !(item.note || '').toLowerCase().includes(q)
            ) {
                return false;
            }
        }
        return true;
    });

    const renderSourceBadge = (sourceType) => {
        switch (sourceType) {
            case 'DRAFT_APPROVED':
                return <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-xl text-[11px] font-bold bg-[#EAF5EF] text-[#0B4E3A] border border-[#CDE5D8]"><BookOpen size={12} /> Tại quầy</span>;
            case 'DELIVERY_SUCCESS':
                return <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-xl text-[11px] font-bold bg-[#E6F4EA] text-[#15803D] border border-[#C2E4CD]"><Truck size={12} /> Xe giao</span>;
            case 'DELIVERY_MISMATCH_MANUAL':
                return <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-xl text-[11px] font-bold bg-[#FEF3C7] text-[#B45309] border border-[#FDE68A]"><User size={12} /> Chốt lệch giao</span>;
            case 'ADMIN_ADJUSTMENT':
                return <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-xl text-[11px] font-bold bg-[#FEE2E2] text-[#DC2626] border border-[#FECACA]"><RotateCcw size={12} /> Điều chỉnh</span>;
            default:
                return <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-xl text-[11px] font-bold bg-[#EBF7FD] text-[#0284C7] border border-[#BAE6FD]"><Calculator size={12} /> Trực tiếp</span>;
        }
    };

    return (
        <div className="flex flex-col gap-5 max-w-[1700px] mx-auto pb-10 animate-pop">
            {toast && (
                <div className="fixed bottom-6 right-6 z-50 bg-[#0B4E3A] text-white px-5 py-3.5 rounded-2xl shadow-xl border border-emerald-400/30 flex items-center gap-3 text-xs font-bold">
                    <CheckCircle2 size={18} className="text-emerald-300 shrink-0" />
                    <span>{toast}</span>
                </div>
            )}

            {/* 1. TOP 4 KPI CARDS (LIVE FROM MYSQL) */}
            <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
                <div className="bg-gradient-to-br from-[#0B4E3A] to-[#136B4E] text-white p-5 rounded-3xl shadow-soft flex flex-col justify-between border-2 border-[#147455]">
                    <div className="flex items-center justify-between">
                        <span className="text-xs font-bold text-emerald-100">Tổng công nợ hiện tại</span>
                        <div className="w-11 h-11 rounded-2xl bg-white/15 flex items-center justify-center"><AnimatedIcon name="money" size={28} /></div>
                    </div>
                    <div className="mt-2">
                        <p className="heading-friendly text-[28px] font-extrabold tracking-tight text-white leading-none">
                            {formatCurrency(summary.totalDebt)}đ
                        </p>
                        <span className="text-xs text-emerald-200 font-semibold mt-2 block">
                            {summary.customerCount || 0} khách hàng đang hoạt động
                        </span>
                    </div>
                </div>

                <div className="card-friendly p-5 flex flex-col justify-between">
                    <div className="flex items-center justify-between">
                        <span className="text-xs font-bold text-gray-500">Tổng phát sinh ghi nợ</span>
                        <div className="w-11 h-11 rounded-2xl bg-[#EEF8F2] flex items-center justify-center"><AnimatedIcon name="ledger" size={26} /></div>
                    </div>
                    <div className="mt-2">
                        <p className="heading-friendly text-[28px] font-extrabold tracking-tight text-gray-900 leading-none">
                            {formatCurrency(summary.totalDebit)}đ
                        </p>
                        <span className="text-xs text-emerald-700 font-semibold mt-2 block">
                            {entries.length} dòng ghi nhận trên Sổ chính
                        </span>
                    </div>
                </div>

                <div className="card-friendly p-5 flex flex-col justify-between">
                    <div className="flex items-center justify-between">
                        <span className="text-xs font-bold text-gray-500">Tổng tiền khách đã trả</span>
                        <div className="w-11 h-11 rounded-2xl bg-amber-50 flex items-center justify-center"><AnimatedIcon name="coin" size={26} /></div>
                    </div>
                    <div className="mt-2">
                        <p className="heading-friendly text-[28px] font-extrabold tracking-tight text-[#15803D] leading-none">
                            {formatCurrency(summary.totalPaid)}đ
                        </p>
                        <span className="text-xs text-gray-500 font-medium mt-2 block">
                            Tính theo tiền thực thu (không tính bù trừ)
                        </span>
                    </div>
                </div>

                <div className="card-friendly p-5 flex flex-col justify-between">
                    <div className="flex items-center justify-between">
                        <span className="text-xs font-bold text-gray-500">Phiếu bù trừ / Điều chỉnh</span>
                        <div className="w-11 h-11 rounded-2xl bg-rose-50 flex items-center justify-center"><AnimatedIcon name="shield" size={26} /></div>
                    </div>
                    <div className="mt-2">
                        <p className="heading-friendly text-[28px] font-extrabold tracking-tight text-gray-900 leading-none">
                            {summary.adjustCount || 0} phiếu
                        </p>
                        <span className="text-xs text-gray-500 font-medium mt-2 block">
                            Khóa vĩnh viễn dưới tầng CSDL MySQL
                        </span>
                    </div>
                </div>
            </div>

            {/* 2. BANNER */}
            <div className="bg-[#EAF7EF] border-2 border-[#CDE7D7] rounded-3xl px-5 py-3.5 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div className="flex items-start sm:items-center gap-3">
                    <AnimatedIcon name="shield" size={26} />
                    <p className="text-xs text-gray-700 leading-relaxed">
                        <strong className="text-[#0B4E3A] font-extrabold">Sổ chính bảo vệ hai lớp:</strong> Dữ liệu đang kết nối trực tiếp MySQL và được khóa chống sửa xóa. Mọi thay đổi đều lưu dấu vết người duyệt rõ ràng.
                    </p>
                </div>
                <div className="flex items-center gap-3 self-end sm:self-auto">
                    <button onClick={loadData} className="text-xs font-bold text-emerald-700 hover:underline flex items-center gap-1 cursor-pointer">
                        <RefreshCw size={13} /> Làm mới
                    </button>
                    {(isAdmin || currentUser?.roleCode === 'SENIOR_STAFF') && (
                        <button onClick={openAuditLogs} className="text-xs font-extrabold text-[#0B4E3A] hover:underline whitespace-nowrap cursor-pointer">
                            Xem lịch sử duyệt
                        </button>
                    )}
                </div>
            </div>

            {/* 3. TABLE & DETAIL */}
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
                <div className="lg:col-span-8 card-friendly p-5 flex flex-col">
                    <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-4 border-b border-gray-100">
                        <div className="flex flex-wrap items-center gap-1.5 bg-[#F2F8F4] p-1 rounded-2xl border border-[#DFEDE4]">
                            {[
                                { id: 'all', label: 'Tất cả' },
                                { id: 'debit', label: 'Ghi nợ' },
                                { id: 'payment', label: 'Khách trả tiền' },
                                { id: 'adjust', label: 'Điều chỉnh' }
                            ].map((tab) => (
                                <button
                                    key={tab.id}
                                    onClick={() => setSelectedTab(tab.id)}
                                    className={`px-3.5 py-1.5 rounded-xl text-xs font-bold transition-all cursor-pointer ${
                                        selectedTab === tab.id ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:text-gray-900'
                                    }`}
                                >
                                    {tab.label}
                                </button>
                            ))}
                        </div>

                        <div className="flex flex-wrap items-center gap-2 relative">
                            <div className="relative">
                                <button
                                    onClick={() => setShowSourceDropdown(!showSourceDropdown)}
                                    className="px-3.5 py-2 bg-white border-2 border-[#DFEDE4] hover:border-[#22C55E] rounded-2xl text-xs font-bold text-gray-700 flex items-center gap-1.5 cursor-pointer"
                                >
                                    <Filter size={13} className="text-emerald-700" />
                                    <span>{SOURCE_LABELS[selectedSource] || 'Nguồn'}</span>
                                    <ChevronDown size={13} className="text-gray-400" />
                                </button>

                                {showSourceDropdown && (
                                    <div className="absolute right-0 mt-1.5 w-48 bg-white border-2 border-[#DFEDE4] rounded-2xl shadow-xl z-30 py-1.5 text-xs">
                                        {Object.entries(SOURCE_LABELS).map(([k, label]) => (
                                            <button
                                                key={k}
                                                onClick={() => { setSelectedSource(k); setShowSourceDropdown(false); }}
                                                className="w-full text-left px-3.5 py-2 hover:bg-[#F4FAF6] font-semibold text-gray-700 cursor-pointer"
                                            >
                                                {label}
                                            </button>
                                        ))}
                                    </div>
                                )}
                            </div>

                            <button onClick={() => setShowNewDebitModal(true)} className="btn-duo-leaf px-4 py-2 text-xs">
                                <Plus size={15} strokeWidth={2.6} />
                                <span>Ghi nợ nhanh</span>
                            </button>
                        </div>
                    </div>

                    <div className="overflow-x-auto mt-2">
                        <table className="w-full text-left border-collapse">
                            <thead>
                                <tr className="border-b border-gray-100 text-[11px] font-extrabold text-gray-400 tracking-wider uppercase">
                                    <th className="py-3 px-2.5">Mã / Ngày</th>
                                    <th className="py-3 px-2.5">Khách hàng</th>
                                    <th className="py-3 px-2.5">Nội dung giao dịch</th>
                                    <th className="py-3 px-2.5">Hình thức</th>
                                    <th className="py-3 px-2.5 text-right">Ghi nợ</th>
                                    <th className="py-3 px-2.5 text-right">Đã thu / Bù trừ</th>
                                </tr>
                            </thead>
                            <tbody className="divide-y divide-gray-100 text-xs">
                                {loading ? (
                                    <tr><td colSpan={6} className="text-center py-10 text-gray-400">Đang tải dữ liệu từ MySQL...</td></tr>
                                ) : filteredData.length === 0 ? (
                                    <tr><td colSpan={6} className="text-center py-10 text-gray-400">Không có giao dịch nào phù hợp.</td></tr>
                                ) : (
                                    filteredData.map((item) => {
                                        const isSelected = selectedItem?.ledger_id === item.ledger_id;
                                        return (
                                            <tr
                                                key={item.ledger_id}
                                                onClick={() => setSelectedItem(item)}
                                                className={`cursor-pointer transition-colors ${
                                                    isSelected ? 'bg-[#EEF8F2] border-l-4 border-l-[#16A34A]' : 'hover:bg-[#F8FCFA]'
                                                }`}
                                            >
                                                <td className="py-3.5 px-2.5 whitespace-nowrap">
                                                    <div className="font-extrabold text-[#0B4E3A]">SC-{item.ledger_id}</div>
                                                    <div className="text-[11px] text-gray-400 mt-0.5">{item.transaction_date}</div>
                                                </td>
                                                <td className="py-3.5 px-2.5 whitespace-nowrap">
                                                    <div className="font-bold text-gray-900">{item.customer_name}</div>
                                                    <div className="text-[11px] text-gray-500 mt-0.5">{item.customer_address}</div>
                                                </td>
                                                <td className="py-3.5 px-2.5 text-gray-700 max-w-xs font-medium">{item.note || '-'}</td>
                                                <td className="py-3.5 px-2.5 whitespace-nowrap">{renderSourceBadge(item.source_type)}</td>
                                                <td className="py-3.5 px-2.5 text-right font-extrabold text-gray-900 whitespace-nowrap">
                                                    {item.transaction_type === 'DEBT' ? `${formatCurrency(item.amount)}đ` : '-'}
                                                </td>
                                                <td className="py-3.5 px-2.5 text-right whitespace-nowrap">
                                                    {item.transaction_type === 'PAYMENT' ? (
                                                        <span className={`font-extrabold ${item.source_type === 'ADMIN_ADJUSTMENT' ? 'text-rose-500' : 'text-[#16A34A]'}`}>
                                                            -{formatCurrency(item.amount)}đ
                                                        </span>
                                                    ) : (
                                                        <span className="text-gray-300">-</span>
                                                    )}
                                                </td>
                                            </tr>
                                        );
                                    })
                                )}
                            </tbody>
                        </table>
                    </div>
                </div>

                {/* RIGHT DETAIL PANEL */}
                <div className="lg:col-span-4 card-friendly p-5 flex flex-col justify-between min-h-[460px]">
                    {selectedItem ? (
                        <>
                            <div className="flex flex-col gap-4">
                                <div className="flex items-start justify-between">
                                    <div>
                                        <span className="text-[11px] font-bold text-emerald-700 block">Chi tiết giao dịch</span>
                                        <h3 className="heading-friendly text-2xl font-extrabold text-[#0B4E3A] leading-tight">
                                            SC-{selectedItem.ledger_id}
                                        </h3>
                                    </div>
                                    <span className="px-3 py-1 rounded-full bg-[#0B4E3A] text-white text-[11px] font-bold flex items-center gap-1.5">
                                        <Lock size={12} /> Đã khóa sổ
                                    </span>
                                </div>

                                <div className="bg-[#F5FAF7] border-2 border-[#DFEDE4] rounded-2xl p-3.5 flex items-center gap-3">
                                    <div className="w-11 h-11 rounded-2xl bg-emerald-100 text-[#0B4E3A] flex items-center justify-center font-extrabold text-sm shrink-0">
                                        {(selectedItem.customer_name || 'K').charAt(0)}
                                    </div>
                                    <div className="min-w-0">
                                        <h4 className="font-extrabold text-gray-900 text-sm truncate">{selectedItem.customer_name}</h4>
                                        <p className="text-[11px] text-gray-500 truncate mt-0.5">
                                            {selectedItem.customer_phone} · {selectedItem.customer_address}
                                        </p>
                                    </div>
                                </div>

                                <div className="p-4 rounded-2xl bg-[#FAFCFB] border border-gray-100 space-y-2.5 text-xs">
                                    <div className="flex justify-between">
                                        <span className="text-gray-500">Ngày ghi sổ:</span>
                                        <span className="font-bold text-gray-900">{selectedItem.transaction_date}</span>
                                    </div>
                                    <div className="flex justify-between">
                                        <span className="text-gray-500">Hình thức:</span>
                                        <span className="font-bold text-[#0B4E3A]">{SOURCE_LABELS[selectedItem.source_type] || selectedItem.source_type}</span>
                                    </div>
                                    <div className="flex justify-between">
                                        <span className="text-gray-500">Người xác nhận:</span>
                                        <span className="font-bold text-gray-800">{selectedItem.creator_name || 'Hệ thống giao vận tự động'}</span>
                                    </div>
                                    <div className="pt-2 border-t border-gray-100">
                                        <span className="text-gray-500 block mb-1">Nội dung:</span>
                                        <p className="font-semibold text-gray-800">{selectedItem.note || 'Không có ghi chú'}</p>
                                    </div>
                                    <div className="pt-2 border-t border-gray-100 flex items-center justify-between">
                                        <span className="font-bold text-gray-700">
                                            {selectedItem.transaction_type === 'PAYMENT' ? 'Số tiền giảm trừ' : 'Số tiền ghi nợ'}
                                        </span>
                                        <span className="heading-friendly text-xl font-extrabold text-[#0B4E3A]">
                                            {formatCurrency(selectedItem.amount)}đ
                                        </span>
                                    </div>
                                </div>
                            </div>

                            <div className="pt-5 border-t border-gray-100 mt-4">
                                {isAdmin ? (
                                    <button onClick={() => setShowAdjustModal(true)} className="btn-duo-soft w-full py-2.5 px-4 text-xs">
                                        <RotateCcw size={14} strokeWidth={2.5} />
                                        <span>Lập phiếu bù trừ / điều chỉnh</span>
                                    </button>
                                ) : (
                                    <p className="text-[11px] text-gray-400 text-center font-medium">
                                        Chỉ Chủ đại lý mới được lập phiếu điều chỉnh Sổ chính
                                    </p>
                                )}
                            </div>
                        </>
                    ) : (
                        <p className="text-xs text-gray-400 text-center my-auto">Chọn một giao dịch để xem chi tiết.</p>
                    )}
                </div>
            </div>

            {/* MODAL 1: GHI NỢ NHANH -> SỔ NHÁP */}
            {showNewDebitModal && (
                <div className="fixed inset-0 bg-black/40 backdrop-blur-sm flex items-center justify-center z-50 p-4">
                    <div className="bg-white rounded-3xl max-w-lg w-full p-6 shadow-2xl border-2 border-[#D7EAE0] animate-pop">
                        <div className="flex items-center justify-between pb-4 border-b border-gray-100">
                            <h3 className="heading-friendly text-xl font-extrabold text-[#0B4E3A]">Tạo phiếu ghi nợ mới</h3>
                            <button onClick={() => setShowNewDebitModal(false)} className="p-1.5 rounded-full text-gray-400 hover:bg-gray-100 cursor-pointer"><X size={20} /></button>
                        </div>
                        <form onSubmit={handleCreateDraft} className="flex flex-col gap-4 mt-4 text-xs">
                            <div>
                                <label className="font-bold text-gray-700 block mb-1">Khách hàng</label>
                                <select value={newCustomerId} onChange={(e) => setNewCustomerId(e.target.value)} className="w-full border-2 border-gray-200 rounded-xl px-3 py-2.5 font-bold bg-white">
                                    {customers.map((c) => (
                                        <option key={c.customer_id} value={c.customer_id}>{c.full_name} · {c.phone}</option>
                                    ))}
                                </select>
                            </div>
                            <div>
                                <label className="font-bold text-gray-700 block mb-1">Số tiền ghi nợ (VNĐ)</label>
                                <input type="number" min="1000" required value={newAmount} onChange={(e) => setNewAmount(e.target.value)} className="w-full border-2 border-gray-200 rounded-xl px-3.5 py-2.5 font-extrabold text-[#0B4E3A]" />
                            </div>
                            <div>
                                <label className="font-bold text-gray-700 block mb-1">Nội dung đơn hàng</label>
                                <input type="text" required value={newNote} onChange={(e) => setNewNote(e.target.value)} className="w-full border-2 border-gray-200 rounded-xl px-3.5 py-2.5" />
                            </div>
                            <div className="flex justify-end gap-2 pt-3 border-t border-gray-100">
                                <button type="button" onClick={() => setShowNewDebitModal(false)} className="px-4 py-2.5 rounded-xl text-gray-600 font-bold cursor-pointer">Hủy</button>
                                <button type="submit" className="btn-duo-leaf px-5 py-2.5 text-xs">Lưu vào Sổ nháp</button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* MODAL 2: LẬP PHIẾU ĐIỀU CHỈNH */}
            {showAdjustModal && selectedItem && (
                <div className="fixed inset-0 bg-black/40 backdrop-blur-sm flex items-center justify-center z-50 p-4">
                    <div className="bg-white rounded-3xl max-w-lg w-full p-6 shadow-2xl border-2 border-[#D7EAE0] animate-pop">
                        <div className="flex items-center justify-between pb-4 border-b border-gray-100">
                            <h3 className="heading-friendly text-xl font-extrabold text-[#0B4E3A]">Lập phiếu bù trừ cho SC-{selectedItem.ledger_id}</h3>
                            <button onClick={() => setShowAdjustModal(false)} className="p-1.5 rounded-full text-gray-400 hover:bg-gray-100 cursor-pointer"><X size={20} /></button>
                        </div>
                        <form onSubmit={handleAdjustSubmit} className="flex flex-col gap-4 mt-4 text-xs">
                            <div className="bg-amber-50 border border-amber-200 rounded-2xl p-3.5 text-amber-900">
                                Nhập số âm (ví dụ <strong>-500000</strong>) để giảm nợ hoặc số dương để tăng nợ bù cho giao dịch gốc SC-{selectedItem.ledger_id}.
                            </div>
                            <div>
                                <label className="font-bold text-gray-700 block mb-1">Lý do</label>
                                <select value={adjustReason} onChange={(e) => setAdjustReason(e.target.value)} className="w-full border-2 border-gray-200 rounded-xl px-3 py-2.5 bg-white font-semibold">
                                    <option>Điều chỉnh lại đơn giá bán</option>
                                    <option>Chênh lệch số bao thực nhận</option>
                                    <option>Bổ sung chiết khấu tháng</option>
                                </select>
                            </div>
                            <div>
                                <label className="font-bold text-gray-700 block mb-1">Số tiền bù trừ (+/- VNĐ)</label>
                                <input type="number" required value={adjustAmount} onChange={(e) => setAdjustAmount(e.target.value)} className="w-full border-2 border-gray-200 rounded-xl px-3.5 py-2.5 font-bold" />
                            </div>
                            <div>
                                <label className="font-bold text-gray-700 block mb-1">Ghi chú thêm</label>
                                <textarea rows={2} value={adjustNote} onChange={(e) => setAdjustNote(e.target.value)} className="w-full border-2 border-gray-200 rounded-xl px-3.5 py-2" />
                            </div>
                            <div className="flex justify-end gap-2 pt-3 border-t border-gray-100">
                                <button type="button" onClick={() => setShowAdjustModal(false)} className="px-4 py-2.5 rounded-xl text-gray-600 font-bold cursor-pointer">Hủy</button>
                                <button type="submit" className="px-5 py-2.5 rounded-2xl bg-rose-600 text-white font-bold cursor-pointer">Xác nhận lập phiếu</button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* MODAL 3: AUDIT LOGS */}
            {showLogModal && (
                <div className="fixed inset-0 bg-black/40 backdrop-blur-sm flex items-center justify-center z-50 p-4">
                    <div className="bg-white rounded-3xl max-w-xl w-full p-6 shadow-2xl border-2 border-[#D7EAE0] animate-pop">
                        <div className="flex items-center justify-between pb-4 border-b border-gray-100">
                            <h3 className="heading-friendly text-xl font-extrabold text-[#0B4E3A]">Lịch sử chốt Sổ chính</h3>
                            <button onClick={() => setShowLogModal(false)} className="p-1.5 rounded-full text-gray-400 hover:bg-gray-100 cursor-pointer"><X size={20} /></button>
                        </div>
                        <div className="flex flex-col gap-2.5 mt-4 max-h-96 overflow-y-auto text-xs">
                            {auditLogs.map((l) => (
                                <div key={l.log_id} className="p-3.5 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4] flex items-start justify-between gap-2">
                                    <div>
                                        <span className="font-extrabold text-[#0B4E3A]">{l.ledger_id ? `SC-${l.ledger_id}` : `DN-${l.draft_id}`}</span> · {l.note || l.action}
                                        <p className="text-[11px] text-gray-500 mt-0.5">Người thực hiện: {l.admin_name}</p>
                                    </div>
                                    <span className="text-[11px] font-bold text-gray-700 shrink-0">{l.new_amount != null ? `${formatCurrency(l.new_amount)}đ` : ''}</span>
                                </div>
                            ))}
                        </div>
                        <div className="flex justify-end mt-4 pt-3 border-t border-gray-100">
                            <button onClick={() => setShowLogModal(false)} className="btn-duo bg-[#0B4E3A] text-white px-5 py-2 text-xs">Đóng lại</button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
};

export default DashboardPage;
