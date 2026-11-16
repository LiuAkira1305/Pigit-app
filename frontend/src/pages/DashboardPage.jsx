import React, { useState } from 'react';
import { useOutletContext } from 'react-router-dom';
import { 
    Scale, 
    FileText, 
    CircleDollarSign, 
    RotateCcw, 
    ShieldCheck, 
    Plus, 
    Filter, 
    ChevronDown, 
    Lock, 
    Check, 
    Truck, 
    Calculator, 
    User, 
    ChevronLeft, 
    ChevronRight,
    X,
    Calendar
} from 'lucide-react';

const initialLedgerData = [
    {
        id: 'SC-1184',
        date: '26/09 ÂL · 04/11',
        customer: 'Lê Văn Hùng',
        address: 'Thôn 3, Hòa Phong',
        phone: '0905 214 387',
        avatarBg: 'bg-rose-100',
        avatarColor: 'text-rose-600',
        initials: 'LH',
        content: '20 bao CP 551 · 10 bao Anco 9104',
        source: 'Nguồn A',
        sourceType: 'sourceA',
        type: 'debit',
        debit: 13650000,
        credit: null,
        isLocked: true,
        items: [
            { name: 'CP 551', detail: '20 bao × 480.000', amount: 9600000 },
            { name: 'Anco 9104', detail: '10 bao × 405.000', amount: 4050000 },
        ],
        logs: [
            { title: 'Ghi vào Sổ nháp DN-0342', author: 'Trần Thị Mai (NV cao cấp) · 26/09 ÂL · 04/11, 08:12', state: 'normal' },
            { title: 'Admin xác nhận', author: 'Nguyễn Văn Phúc · 26/09 ÂL · 04/11, 09:40', state: 'active' },
            { title: 'Đưa vào Sổ chính — khóa vĩnh viễn', author: 'Hệ thống · 09:40', state: 'locked' },
        ]
    },
    {
        id: 'SC-1183',
        date: '26/09 ÂL · 04/11',
        customer: 'Phạm Thị Lan',
        address: 'Gần cầu Hảo Lễ',
        phone: '0912 888 999',
        avatarBg: 'bg-emerald-100',
        avatarColor: 'text-emerald-700',
        initials: 'PL',
        content: '40 bao Cargill 566 · Chuyến CH-0912',
        source: 'Nguồn B',
        sourceType: 'sourceB',
        type: 'debit',
        debit: 20800000,
        credit: null,
        isLocked: true,
        items: [
            { name: 'Cargill 566', detail: '40 bao × 520.000', amount: 20800000 }
        ],
        logs: [
            { title: 'Shipper hoàn tất chuyến giao CH-0912', author: 'Nguyễn Văn Minh (Shipper) · 26/09 ÂL · 04/11, 08:00', state: 'normal' },
            { title: 'Khách hàng ký nhận đủ 40 bao', author: 'Phạm Thị Lan · 08:10', state: 'active' },
            { title: 'Đưa vào Sổ chính — khóa vĩnh viễn', author: 'Hệ thống · 08:15', state: 'locked' },
        ]
    },
    {
        id: 'SC-1182',
        date: '25/09 ÂL · 03/11',
        customer: 'Võ Minh Tuấn',
        address: 'Xóm Đồng, Điện Thọ',
        phone: '0905 123 456',
        avatarBg: 'bg-sky-100',
        avatarColor: 'text-sky-700',
        initials: 'VT',
        content: 'Trả nợ tiền mặt',
        source: 'Tính sổ',
        sourceType: 'calc',
        type: 'payment',
        debit: null,
        credit: -15000000,
        isLocked: true,
        items: [
            { name: 'Thanh toán nợ tiền mặt trực tiếp', detail: 'Phiếu thu PT-0089', amount: 15000000 }
        ],
        logs: [
            { title: 'Kế toán lập phiếu thu PT-0089', author: 'Lê Thu Thảo · 25/09 ÂL · 03/11, 14:00', state: 'normal' },
            { title: 'Xác nhận nộp tiền mặt vào quỹ', author: 'Nguyễn Văn Phúc (Admin) · 14:30', state: 'active' },
            { title: 'Đưa vào Sổ chính — khóa vĩnh viễn', author: 'Hệ thống · 14:35', state: 'locked' },
        ]
    },
    {
        id: 'SC-1181',
        date: '25/09 ÂL · 03/11',
        customer: 'Nguyễn Thị Hoa',
        address: 'Thôn Bích Bắc',
        phone: '0935 777 888',
        avatarBg: 'bg-amber-100',
        avatarColor: 'text-amber-700',
        initials: 'NH',
        content: '28/30 bao Con Cò C25 (giao lệch)',
        source: 'Admin · Lệch SL',
        sourceType: 'admin',
        type: 'debit',
        debit: 11480000,
        credit: null,
        isLocked: true,
        items: [
            { name: 'Con Cò C25 (Thực giao 28 bao / Đặt 30)', detail: '28 bao × 410.000', amount: 11480000 }
        ],
        logs: [
            { title: 'Tài xế báo giao thiếu 2 bao do rách bao', author: 'Lê Văn Khoa · 25/09 ÂL · 03/11, 10:00', state: 'normal' },
            { title: 'Admin chấp thuận chốt nợ theo 28 bao', author: 'Nguyễn Văn Phúc · 10:45', state: 'active' },
            { title: 'Đưa vào Sổ chính — khóa vĩnh viễn', author: 'Hệ thống · 10:50', state: 'locked' },
        ]
    },
    {
        id: 'SC-1180',
        date: '24/09 ÂL · 02/11',
        customer: 'Trần Văn Bảy',
        address: 'Đội 5, An Lưu',
        phone: '0988 222 333',
        avatarBg: 'bg-purple-100',
        avatarColor: 'text-purple-700',
        initials: 'TB',
        content: 'Điều chỉnh ↺ SC-1172 (sai đơn giá)',
        source: 'Điều chỉnh',
        sourceType: 'adjust',
        type: 'adjust',
        debit: null,
        credit: -600000,
        isLocked: true,
        items: [
            { name: 'Giảm trừ sai lệch đơn giá Anco ở bút toán SC-1172', detail: '30 bao × (-20.000đ/bao)', amount: -600000 }
        ],
        logs: [
            { title: 'Phát hiện sai đơn giá bút toán gốc SC-1172', author: 'Kế toán đối soát · 24/09 ÂL · 02/11, 16:00', state: 'normal' },
            { title: 'Admin phê duyệt lập bút toán điều chỉnh riêng', author: 'Nguyễn Văn Phúc · 16:30', state: 'active' },
            { title: 'Đưa vào Sổ chính — khóa vĩnh viễn', author: 'Hệ thống · 16:35', state: 'locked' },
        ]
    },
    {
        id: 'SC-1179',
        date: '24/09 ÂL · 02/11',
        customer: 'Đặng Quốc Khánh',
        address: 'Chợ Vĩnh Điện',
        phone: '0977 123 999',
        avatarBg: 'bg-teal-100',
        avatarColor: 'text-teal-700',
        initials: 'ĐK',
        content: '50 bao Anco 9104 · Chuyến CH-0910',
        source: 'Nguồn B',
        sourceType: 'sourceB',
        type: 'debit',
        debit: 22750000,
        credit: null,
        isLocked: true,
        items: [
            { name: 'Anco 9104', detail: '50 bao × 455.000', amount: 22750000 }
        ],
        logs: [
            { title: 'Xuất kho và vận chuyển CH-0910', author: 'Kho tổng Pigit · 24/09 ÂL · 02/11, 11:00', state: 'normal' },
            { title: 'Shipper hoàn tất giao 50 bao đủ', author: 'Trần Văn Long · 12:15', state: 'active' },
            { title: 'Đưa vào Sổ chính — khóa vĩnh viễn', author: 'Hệ thống · 12:20', state: 'locked' },
        ]
    },
    {
        id: 'SC-1178',
        date: '23/09 ÂL · 01/11',
        customer: 'Huỳnh Thị Thu',
        address: 'Cạnh trường Tiểu học',
        phone: '0913 999 111',
        avatarBg: 'bg-orange-100',
        avatarColor: 'text-orange-700',
        initials: 'HT',
        content: '15 bao CP 551',
        source: 'Nguồn A',
        sourceType: 'sourceA',
        type: 'debit',
        debit: 7200000,
        credit: null,
        isLocked: true,
        items: [
            { name: 'CP 551', detail: '15 bao × 480.000', amount: 7200000 }
        ],
        logs: [
            { title: 'Ghi vào Sổ nháp DN-0331', author: 'Trần Thị Mai · 23/09 ÂL · 01/11, 09:00', state: 'normal' },
            { title: 'Admin xác nhận giao hàng tại quầy', author: 'Nguyễn Văn Phúc · 09:20', state: 'active' },
            { title: 'Đưa vào Sổ chính — khóa vĩnh viễn', author: 'Hệ thống · 09:25', state: 'locked' },
        ]
    }
];

const formatCurrency = (amount) => {
    if (amount === null || amount === undefined) return '-';
    const formatted = Math.abs(amount).toLocaleString('vi-VN');
    if (amount < 0) {
        return `-${formatted}`;
    }
    return formatted;
};

const DashboardPage = () => {
    const { searchQuery } = useOutletContext() || {};
    const [selectedTab, setSelectedTab] = useState('all'); // all, debit, payment, adjust
    const [selectedSource, setSelectedSource] = useState('all');
    const [showSourceDropdown, setShowSourceDropdown] = useState(false);
    const [showMonthDropdown, setShowMonthDropdown] = useState(false);
    const [selectedMonth, setSelectedMonth] = useState('Tháng 9 ÂL');
    const [selectedItem, setSelectedItem] = useState(initialLedgerData[0]);

    // Modals
    const [showNewDebitModal, setShowNewDebitModal] = useState(false);
    const [showAdjustModal, setShowAdjustModal] = useState(false);
    const [showLogModal, setShowLogModal] = useState(false);

    // Form states for new entry
    const [newCustomer, setNewCustomer] = useState('');
    const [newAddress, setNewAddress] = useState('');
    const [newProduct, setNewProduct] = useState('CP 551');
    const [newBags, setNewBags] = useState(10);
    const [newPrice, setNewPrice] = useState(480000);

    // Filter logic
    const filteredData = initialLedgerData.filter(item => {
        // Tab filter
        if (selectedTab === 'debit' && item.type !== 'debit') return false;
        if (selectedTab === 'payment' && item.type !== 'payment') return false;
        if (selectedTab === 'adjust' && item.type !== 'adjust') return false;

        // Source dropdown filter
        if (selectedSource !== 'all' && item.sourceType !== selectedSource) return false;

        // Global search query
        if (searchQuery && searchQuery.trim() !== '') {
            const q = searchQuery.toLowerCase();
            const matchId = item.id.toLowerCase().includes(q);
            const matchCustomer = item.customer.toLowerCase().includes(q);
            const matchContent = item.content.toLowerCase().includes(q);
            if (!matchId && !matchCustomer && !matchContent) return false;
        }

        return true;
    });

    const renderSourceBadge = (item) => {
        switch (item.sourceType) {
            case 'sourceA':
                return (
                    <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md text-[11px] font-semibold bg-[#EAF5EF] text-[#0B4E3A] border border-[#CDE5D8]">
                        <span className="w-2 h-2 rounded-xs bg-[#0B4E3A] inline-block"></span>
                        Nguồn A
                    </span>
                );
            case 'sourceB':
                return (
                    <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md text-[11px] font-semibold bg-[#E6F4EA] text-[#1E7E34] border border-[#C2E4CD]">
                        <Truck size={12} className="text-[#1E7E34]" />
                        Nguồn B
                    </span>
                );
            case 'calc':
                return (
                    <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md text-[11px] font-semibold bg-[#EBF7FD] text-[#0284C7] border border-[#BAE6FD]">
                        <Calculator size={12} className="text-[#0284C7]" />
                        Tính sổ
                    </span>
                );
            case 'admin':
                return (
                    <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md text-[11px] font-semibold bg-[#FEF3C7] text-[#D97706] border border-[#FDE68A]">
                        <User size={12} className="text-[#D97706]" />
                        Admin · Lệch SL
                    </span>
                );
            case 'adjust':
                return (
                    <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md text-[11px] font-semibold bg-[#FEE2E2] text-[#DC2626] border border-[#FECACA]">
                        <RotateCcw size={12} className="text-[#DC2626]" />
                        Điều chỉnh
                    </span>
                );
            default:
                return <span>{item.source}</span>;
        }
    };

    return (
        <div className="flex flex-col gap-5 max-w-[1700px] mx-auto pb-10">
            {/* 1. TOP 4 KPI CARDS */}
            <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
                {/* Hero Card 1: Tổng nợ hiện tại */}
                <div className="bg-[#0B4E3A] text-white p-5 rounded-2xl shadow-sm flex flex-col justify-between">
                    <div className="flex items-center justify-between">
                        <span className="text-xs font-semibold text-emerald-200/90 tracking-wide">
                            Tổng nợ hiện tại
                        </span>
                        <div className="w-8 h-8 rounded-xl bg-white/10 flex items-center justify-center text-white">
                            <Scale size={18} />
                        </div>
                    </div>
                    <div className="mt-2">
                        <p className="text-[26px] font-extrabold tracking-tight text-white leading-none">
                            1.284.500.000đ
                        </p>
                        <span className="text-xs text-emerald-300 font-semibold mt-2.5 flex items-center gap-1">
                            ↗ +5,2% so với tháng 8 ÂL
                        </span>
                    </div>
                </div>

                {/* Card 2: Ghi nợ tháng này */}
                <div className="bg-white p-5 rounded-2xl shadow-xs border border-gray-100 flex flex-col justify-between">
                    <div className="flex items-center justify-between">
                        <span className="text-xs font-semibold text-gray-500 tracking-wide">
                            Ghi nợ tháng này
                        </span>
                        <div className="w-8 h-8 rounded-xl bg-emerald-50 text-emerald-700 flex items-center justify-center">
                            <FileText size={18} />
                        </div>
                    </div>
                    <div className="mt-2">
                        <p className="text-[26px] font-extrabold tracking-tight text-gray-900 leading-none">
                            312.400.000đ
                        </p>
                        <span className="text-xs text-gray-400 font-medium mt-2.5 block">
                            186 bút toán · 742 bao
                        </span>
                    </div>
                </div>

                {/* Card 3: Đã thu tháng này */}
                <div className="bg-white p-5 rounded-2xl shadow-xs border border-gray-100 flex flex-col justify-between">
                    <div className="flex items-center justify-between">
                        <span className="text-xs font-semibold text-gray-500 tracking-wide">
                            Đã thu tháng này
                        </span>
                        <div className="w-8 h-8 rounded-xl bg-emerald-50 text-emerald-700 flex items-center justify-center">
                            <CircleDollarSign size={18} />
                        </div>
                    </div>
                    <div className="mt-2">
                        <p className="text-[26px] font-extrabold tracking-tight text-gray-900 leading-none">
                            241.000.000đ
                        </p>
                        <span className="text-xs text-gray-400 font-medium mt-2.5 block">
                            58 lượt trả nợ
                        </span>
                    </div>
                </div>

                {/* Card 4: Bút toán điều chỉnh */}
                <div className="bg-white p-5 rounded-2xl shadow-xs border border-gray-100 flex flex-col justify-between">
                    <div className="flex items-center justify-between">
                        <span className="text-xs font-semibold text-gray-500 tracking-wide">
                            Bút toán điều chỉnh
                        </span>
                        <div className="w-8 h-8 rounded-xl bg-rose-50 text-rose-500 flex items-center justify-center">
                            <RotateCcw size={18} />
                        </div>
                    </div>
                    <div className="mt-2">
                        <p className="text-[26px] font-extrabold tracking-tight text-gray-900 leading-none">
                            4
                        </p>
                        <span className="text-xs text-gray-400 font-medium mt-2.5 block">
                            Đều có log tham chiếu
                        </span>
                    </div>
                </div>
            </div>

            {/* 2. RULE NOTICE BANNER */}
            <div className="bg-[#EEF7F2] border border-[#CEEAD6] rounded-2xl p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3 shadow-xs">
                <div className="flex items-start sm:items-center gap-3">
                    <div className="w-8 h-8 rounded-xl bg-[#0B4E3A] text-white flex items-center justify-center shrink-0 mt-0.5 sm:mt-0">
                        <ShieldCheck size={18} />
                    </div>
                    <p className="text-xs text-gray-700 leading-relaxed">
                        <strong className="text-gray-900 font-bold">Sổ chính bất biến.</strong> Chỉ nhận dữ liệu từ{' '}
                        <strong className="text-[#0B4E3A] font-semibold">Nguồn A</strong> (Sổ nháp đã duyệt) và{' '}
                        <strong className="text-[#0B4E3A] font-semibold">Nguồn B</strong> (Shipper giao đủ số lượng). Mọi thay đổi phải qua bút toán điều chỉnh riêng có log.
                    </p>
                </div>
                <button 
                    onClick={() => setShowLogModal(true)}
                    className="text-xs font-bold text-[#0B4E3A] hover:underline whitespace-nowrap self-end sm:self-auto px-1 py-0.5 cursor-pointer"
                >
                    Xem nhật ký
                </button>
            </div>

            {/* 3. SPLIT MAIN CONTENT: TABLE & DETAIL PANEL */}
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
                
                {/* LEFT: TABLE CARD (Col 8 / 12) */}
                <div className="lg:col-span-8 bg-white rounded-2xl shadow-xs border border-gray-100 p-5 flex flex-col">
                    
                    {/* Toolbar Row */}
                    <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-4 border-b border-gray-100">
                        {/* Filter Tabs */}
                        <div className="flex items-center gap-1.5 bg-[#F4F7F5] p-1 rounded-full">
                            <button
                                onClick={() => setSelectedTab('all')}
                                className={`px-4 py-1.5 rounded-full text-xs font-bold transition-all ${
                                    selectedTab === 'all'
                                        ? 'bg-[#0B4E3A] text-white shadow-xs'
                                        : 'text-gray-600 hover:text-gray-900'
                                }`}
                            >
                                Tất cả
                            </button>
                            <button
                                onClick={() => setSelectedTab('debit')}
                                className={`px-3 py-1.5 rounded-full text-xs font-semibold transition-all ${
                                    selectedTab === 'debit'
                                        ? 'bg-[#0B4E3A] text-white shadow-xs'
                                        : 'text-gray-600 hover:text-gray-900'
                                }`}
                            >
                                Ghi nợ
                            </button>
                            <button
                                onClick={() => setSelectedTab('payment')}
                                className={`px-3 py-1.5 rounded-full text-xs font-semibold transition-all ${
                                    selectedTab === 'payment'
                                        ? 'bg-[#0B4E3A] text-white shadow-xs'
                                        : 'text-gray-600 hover:text-gray-900'
                                }`}
                            >
                                Thanh toán
                            </button>
                            <button
                                onClick={() => setSelectedTab('adjust')}
                                className={`px-3 py-1.5 rounded-full text-xs font-semibold transition-all ${
                                    selectedTab === 'adjust'
                                        ? 'bg-[#0B4E3A] text-white shadow-xs'
                                        : 'text-gray-600 hover:text-gray-900'
                                }`}
                            >
                                Điều chỉnh
                            </button>
                        </div>

                        {/* Action Buttons Right */}
                        <div className="flex items-center gap-2 relative">
                            {/* Source Filter Dropdown */}
                            <div className="relative">
                                <button
                                    onClick={() => setShowSourceDropdown(!showSourceDropdown)}
                                    className="px-3.5 py-1.5 bg-white border border-gray-200 hover:border-gray-300 rounded-xl text-xs font-semibold text-gray-700 flex items-center gap-1.5 shadow-2xs"
                                >
                                    <Filter size={13} className="text-gray-500" />
                                    <span>
                                        {selectedSource === 'all' ? 'Nguồn' : selectedSource}
                                    </span>
                                    <ChevronDown size={13} className="text-gray-400" />
                                </button>

                                {showSourceDropdown && (
                                    <div className="absolute right-0 mt-1.5 w-44 bg-white border border-gray-100 rounded-xl shadow-lg z-30 py-1 text-xs">
                                        <button 
                                            onClick={() => { setSelectedSource('all'); setShowSourceDropdown(false); }}
                                            className="w-full text-left px-3 py-1.5 hover:bg-gray-50 font-medium"
                                        >
                                            Tất cả nguồn
                                        </button>
                                        <button 
                                            onClick={() => { setSelectedSource('sourceA'); setShowSourceDropdown(false); }}
                                            className="w-full text-left px-3 py-1.5 hover:bg-gray-50 text-[#0B4E3A]"
                                        >
                                            📗 Nguồn A (Sổ nháp)
                                        </button>
                                        <button 
                                            onClick={() => { setSelectedSource('sourceB'); setShowSourceDropdown(false); }}
                                            className="w-full text-left px-3 py-1.5 hover:bg-gray-50 text-emerald-700"
                                        >
                                            🚚 Nguồn B (Shipper)
                                        </button>
                                        <button 
                                            onClick={() => { setSelectedSource('calc'); setShowSourceDropdown(false); }}
                                            className="w-full text-left px-3 py-1.5 hover:bg-gray-50 text-sky-700"
                                        >
                                            ⚖️ Tính sổ
                                        </button>
                                        <button 
                                            onClick={() => { setSelectedSource('adjust'); setShowSourceDropdown(false); }}
                                            className="w-full text-left px-3 py-1.5 hover:bg-gray-50 text-rose-600"
                                        >
                                            ↺ Điều chỉnh
                                        </button>
                                    </div>
                                )}
                            </div>

                            {/* Month Filter Dropdown */}
                            <div className="relative">
                                <button
                                    onClick={() => setShowMonthDropdown(!showMonthDropdown)}
                                    className="px-3.5 py-1.5 bg-white border border-gray-200 hover:border-gray-300 rounded-xl text-xs font-semibold text-gray-700 flex items-center gap-1.5 shadow-2xs"
                                >
                                    <Calendar size={13} className="text-gray-500" />
                                    <span>{selectedMonth}</span>
                                    <ChevronDown size={13} className="text-gray-400" />
                                </button>
                                {showMonthDropdown && (
                                    <div className="absolute right-0 mt-1.5 w-36 bg-white border border-gray-100 rounded-xl shadow-lg z-30 py-1 text-xs">
                                        {['Tháng 9 ÂL', 'Tháng 8 ÂL', 'Tháng 7 ÂL'].map((m) => (
                                            <button 
                                                key={m}
                                                onClick={() => { setSelectedMonth(m); setShowMonthDropdown(false); }}
                                                className="w-full text-left px-3 py-1.5 hover:bg-gray-50 font-medium"
                                            >
                                                {m}
                                            </button>
                                        ))}
                                    </div>
                                )}
                            </div>

                            {/* + Ghi nợ Button */}
                            <button
                                onClick={() => setShowNewDebitModal(true)}
                                className="px-4 py-1.5 bg-[#16A34A] hover:bg-[#15803D] text-white rounded-xl text-xs font-bold flex items-center gap-1 shadow-sm transition-all"
                            >
                                <Plus size={15} strokeWidth={2.5} />
                                <span>Ghi nợ</span>
                            </button>
                        </div>
                    </div>

                    {/* Table View */}
                    <div className="overflow-x-auto mt-2">
                        <table className="w-full text-left border-collapse">
                            <thead>
                                <tr className="border-b border-gray-100 text-[11px] font-bold text-gray-400 tracking-wider">
                                    <th className="py-3 px-2">MÃ / NGÀY</th>
                                    <th className="py-3 px-2">KHÁCH HÀNG</th>
                                    <th className="py-3 px-2">NỘI DUNG</th>
                                    <th className="py-3 px-2">NGUỒN</th>
                                    <th className="py-3 px-2 text-right">GHI NỢ</th>
                                    <th className="py-3 px-2 text-right">ĐÃ THU / ĐIỀU CHỈNH</th>
                                </tr>
                            </thead>
                            <tbody className="divide-y divide-gray-50 text-xs">
                                {filteredData.length === 0 ? (
                                    <tr>
                                        <td colSpan={6} className="text-center py-10 text-gray-400">
                                            Không có bút toán nào phù hợp với bộ lọc.
                                        </td>
                                    </tr>
                                ) : (
                                    filteredData.map((item) => {
                                        const isSelected = selectedItem?.id === item.id;
                                        return (
                                            <tr
                                                key={item.id}
                                                onClick={() => setSelectedItem(item)}
                                                className={`cursor-pointer transition-colors ${
                                                    isSelected
                                                        ? 'bg-[#F2F8F5] border-l-4 border-l-[#0B4E3A]'
                                                        : 'hover:bg-gray-50/80'
                                                }`}
                                            >
                                                {/* Mã / Ngày */}
                                                <td className="py-3.5 px-2 align-top whitespace-nowrap">
                                                    <div className="font-bold text-[#0B4E3A]">{item.id}</div>
                                                    <div className="text-[11px] text-gray-400 mt-0.5">{item.date}</div>
                                                </td>

                                                {/* Khách hàng */}
                                                <td className="py-3.5 px-2 align-top whitespace-nowrap">
                                                    <div className="font-bold text-gray-900">{item.customer}</div>
                                                    <div className="text-[11px] text-gray-400 mt-0.5">{item.address}</div>
                                                </td>

                                                {/* Nội dung */}
                                                <td className="py-3.5 px-2 align-top text-gray-700 max-w-xs">
                                                    <div>{item.content}</div>
                                                </td>

                                                {/* Nguồn */}
                                                <td className="py-3.5 px-2 align-top whitespace-nowrap">
                                                    {renderSourceBadge(item)}
                                                </td>

                                                {/* Ghi nợ */}
                                                <td className="py-3.5 px-2 align-top text-right font-bold text-gray-900 whitespace-nowrap">
                                                    {formatCurrency(item.debit)}
                                                </td>

                                                {/* Đã thu / Điều chỉnh */}
                                                <td className="py-3.5 px-2 align-top text-right whitespace-nowrap">
                                                    {item.credit ? (
                                                        <span className={`font-bold ${
                                                            item.credit < 0 && item.type === 'payment'
                                                                ? 'text-[#16A34A]'
                                                                : 'text-rose-500'
                                                        }`}>
                                                            {formatCurrency(item.credit)}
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

                    {/* Pagination Bar */}
                    <div className="flex items-center justify-between pt-5 mt-auto border-t border-gray-100 text-xs text-gray-400">
                        <span>Hiển thị {filteredData.length} / 1.184 bút toán</span>
                        <div className="flex items-center gap-1">
                            <button className="p-1 rounded-lg hover:bg-gray-100 text-gray-400 hover:text-gray-700">
                                <ChevronLeft size={16} />
                            </button>
                            <button className="w-6 h-6 rounded-full bg-[#0B4E3A] text-white font-bold flex items-center justify-center text-xs">
                                1
                            </button>
                            <button className="w-6 h-6 rounded-full hover:bg-gray-100 text-gray-600 font-semibold flex items-center justify-center text-xs">
                                2
                            </button>
                            <button className="w-6 h-6 rounded-full hover:bg-gray-100 text-gray-600 font-semibold flex items-center justify-center text-xs">
                                3
                            </button>
                            <button className="p-1 rounded-lg hover:bg-gray-100 text-gray-400 hover:text-gray-700">
                                <ChevronRight size={16} />
                            </button>
                        </div>
                    </div>
                </div>

                {/* RIGHT: TRANSACTION DETAIL PANEL (Col 4 / 12) */}
                <div className="lg:col-span-4 bg-white rounded-2xl shadow-xs border border-gray-100 p-5 flex flex-col justify-between min-h-[580px]">
                    <div className="flex flex-col gap-4">
                        {/* Header */}
                        <div className="flex items-start justify-between">
                            <div>
                                <span className="text-[11px] font-semibold text-gray-400 block">
                                    Chi tiết bút toán
                                </span>
                                <h3 className="text-2xl font-bold text-[#0B4E3A] leading-tight">
                                    {selectedItem?.id || 'SC-1184'}
                                </h3>
                            </div>
                            <span className="px-3 py-1 rounded-full bg-[#0B4E3A] text-white text-[11px] font-bold flex items-center gap-1.5 shadow-2xs">
                                <Lock size={12} />
                                Đã khóa
                            </span>
                        </div>

                        {/* Customer Card */}
                        <div className="bg-[#F8FAF9] border border-gray-100 rounded-xl p-3 flex items-center gap-3">
                            <div className={`w-10 h-10 rounded-full flex items-center justify-center font-bold text-xs shrink-0 ${selectedItem?.avatarBg || 'bg-rose-100'} ${selectedItem?.avatarColor || 'text-rose-600'}`}>
                                {selectedItem?.initials || 'LH'}
                            </div>
                            <div className="min-w-0">
                                <h4 className="font-bold text-gray-900 text-sm leading-snug truncate">
                                    {selectedItem?.customer || 'Lê Văn Hùng'}
                                </h4>
                                <p className="text-[11px] text-gray-400 truncate mt-0.5">
                                    {selectedItem?.phone || '0905 214 387'} · {selectedItem?.address || 'Thôn 3'}
                                </p>
                            </div>
                        </div>

                        {/* Line Items Breakdown */}
                        <div className="flex flex-col gap-2 pt-2">
                            {selectedItem?.items && selectedItem.items.length > 0 ? (
                                selectedItem.items.map((it, idx) => (
                                    <div key={idx} className="flex items-center justify-between text-xs text-gray-700">
                                        <div className="text-gray-600">
                                            {it.name} · <span className="text-gray-400">{it.detail}</span>
                                        </div>
                                        <div className="font-bold text-gray-900">
                                            {formatCurrency(it.amount)}
                                        </div>
                                    </div>
                                ))
                            ) : (
                                <div className="text-xs text-gray-500">{selectedItem?.content}</div>
                            )}

                            {/* Total Line */}
                            <div className="border-t border-gray-100 pt-3 mt-1 flex items-center justify-between">
                                <span className="text-xs font-bold text-gray-700">
                                    {selectedItem?.type === 'payment' ? 'Tổng đã thu' : 'Tổng ghi nợ'}
                                </span>
                                <span className="text-base font-extrabold text-gray-900">
                                    {selectedItem?.debit 
                                        ? `${formatCurrency(selectedItem.debit)}đ`
                                        : `${formatCurrency(Math.abs(selectedItem?.credit || 0))}đ`}
                                </span>
                            </div>
                        </div>

                        {/* NHẬT KÝ (Activity / Audit Trail) */}
                        <div className="mt-3">
                            <span className="text-[11px] font-bold text-gray-400 tracking-wider uppercase block mb-3">
                                NHẬT KÝ
                            </span>

                            <div className="relative pl-5 flex flex-col gap-4 border-l border-emerald-100 ml-1">
                                {selectedItem?.logs?.map((log, idx) => {
                                    const isLocked = log.state === 'locked';
                                    const isActive = log.state === 'active';
                                    return (
                                        <div key={idx} className="relative">
                                            {/* Dot on line */}
                                            <div className={`absolute -left-[25px] top-1 w-2.5 h-2.5 rounded-full ring-4 ring-white ${
                                                isLocked 
                                                    ? 'bg-[#0B4E3A]' 
                                                    : isActive 
                                                        ? 'bg-emerald-500' 
                                                        : 'bg-gray-300'
                                            }`} />
                                            <h5 className="text-xs font-bold text-gray-800 leading-tight">
                                                {log.title}
                                            </h5>
                                            <p className="text-[10px] text-gray-400 mt-0.5">
                                                {log.author}
                                            </p>
                                        </div>
                                    );
                                })}
                            </div>
                        </div>
                    </div>

                    {/* Action Button: Tạo bút toán điều chỉnh */}
                    <div className="pt-6 border-t border-gray-100 mt-4">
                        <button
                            onClick={() => setShowAdjustModal(true)}
                            className="w-full py-2.5 px-4 rounded-full border-2 border-[#0B4E3A] text-[#0B4E3A] hover:bg-[#0B4E3A] hover:text-white transition-all text-xs font-bold flex items-center justify-center gap-2 shadow-2xs"
                        >
                            <RotateCcw size={14} strokeWidth={2.5} />
                            <span>Tạo bút toán điều chỉnh</span>
                        </button>
                        <p className="text-[11px] text-gray-400 text-center mt-2 font-medium">
                            Bút toán gốc không thể sửa hoặc xóa
                        </p>
                    </div>
                </div>
            </div>

            {/* MODAL 1: GHI NỢ MỚI */}
            {showNewDebitModal && (
                <div className="fixed inset-0 bg-black/40 backdrop-blur-xs flex items-center justify-center z-50 p-4">
                    <div className="bg-white rounded-3xl max-w-lg w-full p-6 shadow-2xl animate-in fade-in zoom-in-95">
                        <div className="flex items-center justify-between pb-4 border-b border-gray-100">
                            <div>
                                <h3 className="text-lg font-bold text-[#0B4E3A]">Tạo bút toán Ghi nợ mới</h3>
                                <p className="text-xs text-gray-400 mt-0.5">Dữ liệu sẽ chuyển sang Sổ nháp chờ xác nhận trước khi vào Sổ chính</p>
                            </div>
                            <button 
                                onClick={() => setShowNewDebitModal(false)}
                                className="p-1 rounded-full text-gray-400 hover:text-gray-600 hover:bg-gray-100"
                            >
                                <X size={20} />
                            </button>
                        </div>

                        <form onSubmit={(e) => {
                            e.preventDefault();
                            alert(`Đã ghi nhận đơn nợ mới cho ${newCustomer || 'Lê Văn Hùng'} và chuyển vào Sổ nháp!`);
                            setShowNewDebitModal(false);
                        }} className="flex flex-col gap-4 mt-4 text-xs">
                            <div>
                                <label className="font-bold text-gray-700 block mb-1">Khách hàng</label>
                                <input
                                    type="text"
                                    required
                                    placeholder="Ví dụ: Lê Văn Hùng"
                                    value={newCustomer}
                                    onChange={(e) => setNewCustomer(e.target.value)}
                                    className="w-full border border-gray-200 rounded-xl px-3 py-2 text-xs outline-none focus:border-[#0B4E3A]"
                                />
                            </div>

                            <div>
                                <label className="font-bold text-gray-700 block mb-1">Địa chỉ / Ghi chú giao</label>
                                <input
                                    type="text"
                                    placeholder="Ví dụ: Thôn 3, Hòa Phong"
                                    value={newAddress}
                                    onChange={(e) => setNewAddress(e.target.value)}
                                    className="w-full border border-gray-200 rounded-xl px-3 py-2 text-xs outline-none focus:border-[#0B4E3A]"
                                />
                            </div>

                            <div className="grid grid-cols-3 gap-3">
                                <div>
                                    <label className="font-bold text-gray-700 block mb-1">Loại cám</label>
                                    <select 
                                        value={newProduct}
                                        onChange={(e) => setNewProduct(e.target.value)}
                                        className="w-full border border-gray-200 rounded-xl px-2.5 py-2 text-xs outline-none focus:border-[#0B4E3A]"
                                    >
                                        <option value="CP 551">CP 551</option>
                                        <option value="Anco 9104">Anco 9104</option>
                                        <option value="Cargill 566">Cargill 566</option>
                                        <option value="Con Cò C25">Con Cò C25</option>
                                    </select>
                                </div>
                                <div>
                                    <label className="font-bold text-gray-700 block mb-1">Số bao</label>
                                    <input
                                        type="number"
                                        min="1"
                                        value={newBags}
                                        onChange={(e) => setNewBags(Number(e.target.value))}
                                        className="w-full border border-gray-200 rounded-xl px-3 py-2 text-xs outline-none focus:border-[#0B4E3A]"
                                    />
                                </div>
                                <div>
                                    <label className="font-bold text-gray-700 block mb-1">Đơn giá (VNĐ)</label>
                                    <input
                                        type="number"
                                        value={newPrice}
                                        onChange={(e) => setNewPrice(Number(e.target.value))}
                                        className="w-full border border-gray-200 rounded-xl px-3 py-2 text-xs outline-none focus:border-[#0B4E3A]"
                                    />
                                </div>
                            </div>

                            {/* Summary */}
                            <div className="bg-[#EEF7F2] p-3 rounded-xl flex items-center justify-between text-xs mt-2">
                                <span className="font-semibold text-gray-700">Tổng tiền nợ dự kiến:</span>
                                <span className="font-extrabold text-[#0B4E3A] text-sm">
                                    {((newBags || 0) * (newPrice || 0)).toLocaleString('vi-VN')}đ
                                </span>
                            </div>

                            <div className="flex items-center justify-end gap-2 mt-4 pt-3 border-t border-gray-100">
                                <button
                                    type="button"
                                    onClick={() => setShowNewDebitModal(false)}
                                    className="px-4 py-2 rounded-xl text-gray-600 hover:bg-gray-100 font-semibold"
                                >
                                    Hủy
                                </button>
                                <button
                                    type="submit"
                                    className="px-5 py-2 rounded-xl bg-[#0B4E3A] text-white hover:bg-[#083b2c] font-bold shadow-sm"
                                >
                                    Gửi vào Sổ nháp
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* MODAL 2: TẠO BÚT TOÁN ĐIỀU CHỈNH */}
            {showAdjustModal && (
                <div className="fixed inset-0 bg-black/40 backdrop-blur-xs flex items-center justify-center z-50 p-4">
                    <div className="bg-white rounded-3xl max-w-lg w-full p-6 shadow-2xl animate-in fade-in zoom-in-95">
                        <div className="flex items-center justify-between pb-4 border-b border-gray-100">
                            <div>
                                <h3 className="text-lg font-bold text-[#0B4E3A]">Bút toán điều chỉnh cho {selectedItem?.id}</h3>
                                <p className="text-xs text-gray-400 mt-0.5">Nguyên tắc kế toán bất biến: Tạo bút toán đối ứng có log tham chiếu</p>
                            </div>
                            <button 
                                onClick={() => setShowAdjustModal(false)}
                                className="p-1 rounded-full text-gray-400 hover:text-gray-600 hover:bg-gray-100"
                            >
                                <X size={20} />
                            </button>
                        </div>

                        <div className="flex flex-col gap-4 mt-4 text-xs">
                            <div className="bg-amber-50 border border-amber-200 rounded-xl p-3 text-amber-800 leading-relaxed">
                                <strong>Lưu ý quan trọng:</strong> Bút toán <strong>{selectedItem?.id}</strong> đã khóa vĩnh viễn và không thể chỉnh sửa trực tiếp. Bút toán điều chỉnh mới sẽ bù trừ phần sai lệch và liên kết tham chiếu tới {selectedItem?.id}.
                            </div>

                            <div>
                                <label className="font-bold text-gray-700 block mb-1">Lý do điều chỉnh</label>
                                <select className="w-full border border-gray-200 rounded-xl px-3 py-2 text-xs outline-none focus:border-[#0B4E3A]">
                                    <option>Sai đơn giá bán</option>
                                    <option>Lệch số lượng thực nhận khi giao</option>
                                    <option>Bù trừ chiết khấu thương mại</option>
                                    <option>Khác...</option>
                                </select>
                            </div>

                            <div>
                                <label className="font-bold text-gray-700 block mb-1">Số tiền điều chỉnh bù trừ (+/- VNĐ)</label>
                                <input
                                    type="number"
                                    placeholder="Ví dụ: -600000"
                                    defaultValue={-600000}
                                    className="w-full border border-gray-200 rounded-xl px-3 py-2 text-xs outline-none focus:border-[#0B4E3A]"
                                />
                            </div>

                            <div>
                                <label className="font-bold text-gray-700 block mb-1">Ghi chú chi tiết</label>
                                <textarea
                                    rows={3}
                                    placeholder="Mô tả nguyên nhân sai lệch và căn cứ phê duyệt..."
                                    className="w-full border border-gray-200 rounded-xl px-3 py-2 text-xs outline-none focus:border-[#0B4E3A]"
                                />
                            </div>

                            <div className="flex items-center justify-end gap-2 mt-3 pt-3 border-t border-gray-100">
                                <button
                                    onClick={() => setShowAdjustModal(false)}
                                    className="px-4 py-2 rounded-xl text-gray-600 hover:bg-gray-100 font-semibold"
                                >
                                    Đóng
                                </button>
                                <button
                                    onClick={() => {
                                        alert(`Đã tạo bút toán điều chỉnh tham chiếu đến ${selectedItem?.id}!`);
                                        setShowAdjustModal(false);
                                    }}
                                    className="px-5 py-2 rounded-xl bg-rose-600 text-white hover:bg-rose-700 font-bold shadow-sm"
                                >
                                    Lập bút toán điều chỉnh
                                </button>
                            </div>
                        </div>
                    </div>
                </div>
            )}

            {/* MODAL 3: XEM NHẬT KÝ HỆ THỐNG */}
            {showLogModal && (
                <div className="fixed inset-0 bg-black/40 backdrop-blur-xs flex items-center justify-center z-50 p-4">
                    <div className="bg-white rounded-3xl max-w-xl w-full p-6 shadow-2xl animate-in fade-in zoom-in-95">
                        <div className="flex items-center justify-between pb-4 border-b border-gray-100">
                            <div>
                                <h3 className="text-lg font-bold text-[#0B4E3A]">Nhật ký hệ thống Sổ chính</h3>
                                <p className="text-xs text-gray-400 mt-0.5">Audit log lưu trữ toàn bộ thao tác phê duyệt, giao nhận và điều chỉnh</p>
                            </div>
                            <button 
                                onClick={() => setShowLogModal(false)}
                                className="p-1 rounded-full text-gray-400 hover:text-gray-600 hover:bg-gray-100"
                            >
                                <X size={20} />
                            </button>
                        </div>

                        <div className="flex flex-col gap-3 mt-4 max-h-96 overflow-y-auto pr-1 text-xs">
                            <div className="p-3 rounded-xl bg-gray-50 border border-gray-100 flex items-start justify-between">
                                <div>
                                    <span className="font-bold text-[#0B4E3A]">SC-1184</span> · Khóa vĩnh viễn bút toán Lê Văn Hùng
                                    <p className="text-[11px] text-gray-400 mt-0.5">Bởi: Hệ thống tự động · Mã phiên: #SYS-8819</p>
                                </div>
                                <span className="text-[11px] text-gray-400">09:40, Hôm nay</span>
                            </div>

                            <div className="p-3 rounded-xl bg-gray-50 border border-gray-100 flex items-start justify-between">
                                <div>
                                    <span className="font-bold text-[#0B4E3A]">SC-1183</span> · Shipper xác nhận giao đủ 40 bao Cargill
                                    <p className="text-[11px] text-gray-400 mt-0.5">Bởi: Shipper Nguyễn Văn Minh · Mã xe: 43C-1982</p>
                                </div>
                                <span className="text-[11px] text-gray-400">08:15, Hôm nay</span>
                            </div>

                            <div className="p-3 rounded-xl bg-gray-50 border border-gray-100 flex items-start justify-between">
                                <div>
                                    <span className="font-bold text-[#0B4E3A]">SC-1180</span> · Lập bút toán điều chỉnh SC-1172 sai đơn giá
                                    <p className="text-[11px] text-gray-400 mt-0.5">Bởi: Admin Nguyễn Văn Phúc · Phê duyệt thủ công</p>
                                </div>
                                <span className="text-[11px] text-gray-400">16:35, 24/09 ÂL</span>
                            </div>
                        </div>

                        <div className="flex justify-end mt-4 pt-3 border-t border-gray-100">
                            <button
                                onClick={() => setShowLogModal(false)}
                                className="px-5 py-2 rounded-xl bg-[#0B4E3A] text-white font-bold"
                            >
                                Đóng
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
};

export default DashboardPage;
