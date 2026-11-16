import React, { useState } from 'react';
import { 
    Warehouse, 
    Plus, 
    Move, 
    Thermometer, 
    Droplets, 
    Wind, 
    AlertTriangle, 
    CheckCircle2, 
    Sparkles, 
    Info, 
    Layers, 
    Trash2, 
    Settings2, 
    X, 
    ChevronRight, 
    Scale, 
    Utensils, 
    Syringe, 
    Save,
    RotateCcw,
    Gauge
} from 'lucide-react';

const initialPens = [
    // Khu A: Heo thịt thương phẩm
    {
        id: 'PEN-A01',
        name: 'Chuồng A-01',
        zone: 'Khu A',
        zoneType: 'fattening',
        breed: 'Duroc × Pietrain',
        count: 28,
        capacity: 30,
        ageDays: 78,
        avgWeight: 72.5,
        feedType: 'CP 551',
        dailyFeedBags: 2.5,
        temp: 26.4,
        humidity: 65,
        fanStatus: 'running',
        healthStatus: 'healthy', // healthy, warning, critical, empty
        healthNote: 'Đàn ăn mạnh, tăng trọng đều',
        entryDate: '18/08/2026',
        targetDate: '15/12/2026'
    },
    {
        id: 'PEN-A02',
        name: 'Chuồng A-02',
        zone: 'Khu A',
        zoneType: 'fattening',
        breed: 'Duroc × Landrace',
        count: 30,
        capacity: 30,
        ageDays: 82,
        avgWeight: 76.0,
        feedType: 'CP 551',
        dailyFeedBags: 2.8,
        temp: 26.8,
        humidity: 67,
        fanStatus: 'running',
        healthStatus: 'healthy',
        healthNote: 'Sức khỏe tốt, chuẩn bị đổi cám vỗ béo',
        entryDate: '14/08/2026',
        targetDate: '10/12/2026'
    },
    {
        id: 'PEN-A03',
        name: 'Chuồng A-03',
        zone: 'Khu A',
        zoneType: 'fattening',
        breed: 'Pietrain thuần',
        count: 27,
        capacity: 30,
        ageDays: 65,
        avgWeight: 58.2,
        feedType: 'Anco 9104',
        dailyFeedBags: 2.1,
        temp: 27.2,
        humidity: 70,
        fanStatus: 'running',
        healthStatus: 'warning',
        healthNote: '2 con có biểu hiện ho nhẹ lúc sáng sớm, đã cho uống kháng sinh thảo dược',
        entryDate: '01/09/2026',
        targetDate: '25/12/2026'
    },
    {
        id: 'PEN-A04',
        name: 'Chuồng A-04',
        zone: 'Khu A',
        zoneType: 'fattening',
        breed: 'Landrace × Yorkshire',
        count: 29,
        capacity: 30,
        ageDays: 90,
        avgWeight: 84.5,
        feedType: 'CP 551',
        dailyFeedBags: 3.0,
        temp: 26.1,
        humidity: 64,
        fanStatus: 'running',
        healthStatus: 'healthy',
        healthNote: 'Đạt cân chuẩn, dự kiến xuất bán sau 15 ngày',
        entryDate: '05/08/2026',
        targetDate: '20/11/2026'
    },

    // Khu B: Heo nái & Cai sữa
    {
        id: 'PEN-B01',
        name: 'Chuồng B-01 (Nái)',
        zone: 'Khu B',
        zoneType: 'breeding',
        breed: 'Landrace Cấp Ông Bà',
        count: 14,
        capacity: 15,
        ageDays: 320,
        avgWeight: 195.0,
        feedType: 'Cargill 566 Nái',
        dailyFeedBags: 1.5,
        temp: 25.8,
        humidity: 62,
        fanStatus: 'running',
        healthStatus: 'healthy',
        healthNote: 'Đang mang thai kỳ 2, kiểm tra siêu âm thai tốt',
        entryDate: '10/01/2026',
        targetDate: 'Sinh dự kiến 02/12'
    },
    {
        id: 'PEN-B02',
        name: 'Chuồng B-02 (Úm con)',
        zone: 'Khu B',
        zoneType: 'breeding',
        breed: 'Heo con theo mẹ',
        count: 42,
        capacity: 45,
        ageDays: 24,
        avgWeight: 7.2,
        feedType: 'Tập ăn Con Cò C25',
        dailyFeedBags: 0.8,
        temp: 29.5,
        humidity: 58,
        fanStatus: 'low',
        healthStatus: 'healthy',
        healthNote: 'Bật đèn sưởi hồng ngoại, tập ăn dặm cám hạt tiêu',
        entryDate: '10/10/2026',
        targetDate: 'Cai sữa 15/11'
    },
    {
        id: 'PEN-B03',
        name: 'Chuồng B-03',
        zone: 'Khu B',
        zoneType: 'breeding',
        breed: 'Heo cai sữa F1',
        count: 35,
        capacity: 35,
        ageDays: 45,
        avgWeight: 18.5,
        feedType: 'CP 551 Tập ăn',
        dailyFeedBags: 1.2,
        temp: 28.0,
        humidity: 60,
        fanStatus: 'running',
        healthStatus: 'healthy',
        healthNote: 'Vừa tiêm vắc xin Mycoplasma mũi 2',
        entryDate: '20/09/2026',
        targetDate: 'Chuyển chuồng thịt 01/12'
    },

    // Khu C: Cách ly & Trống
    {
        id: 'PEN-C01',
        name: 'Chuồng C-01 (Cách ly)',
        zone: 'Khu C',
        zoneType: 'quarantine',
        breed: 'Pietrain F1',
        count: 3,
        capacity: 10,
        ageDays: 68,
        avgWeight: 60.0,
        feedType: 'Anco Trợ lực',
        dailyFeedBags: 0.3,
        temp: 27.0,
        humidity: 66,
        fanStatus: 'running',
        healthStatus: 'critical',
        healthNote: 'Sốt đỏ da, đã tiêm kháng viêm và điện giải, cách ly riêng biệt',
        entryDate: '02/11/2026',
        targetDate: 'Theo dõi thú y'
    },
    {
        id: 'PEN-C02',
        name: 'Chuồng C-02 (Trống)',
        zone: 'Khu C',
        zoneType: 'quarantine',
        breed: 'Đang trống',
        count: 0,
        capacity: 25,
        ageDays: 0,
        avgWeight: 0,
        feedType: 'Chưa sử dụng',
        dailyFeedBags: 0,
        temp: 26.0,
        humidity: 63,
        fanStatus: 'off',
        healthStatus: 'empty',
        healthNote: 'Vừa xuất bán lứa cũ, đã rải vôi bột và phun sát trùng Formol 2%',
        entryDate: '-',
        targetDate: 'Sẵn sàng nhập đàn 10/11'
    }
];

const FarmPage = () => {
    const [pens, setPens] = useState(initialPens);
    const [isBuilderMode, setIsBuilderMode] = useState(false);
    const [selectedPen, setSelectedPen] = useState(null);
    const [filterZone, setFilterZone] = useState('all'); // all, Khu A, Khu B, Khu C
    const [draggedPenId, setDraggedPenId] = useState(null);
    const [dragOverZone, setDragOverZone] = useState(null);
    const [showSuccessToast, setShowSuccessToast] = useState(false);

    // Filter pens by zone
    const displayedPens = pens.filter(pen => {
        if (filterZone === 'all') return true;
        return pen.zone === filterZone;
    });

    // Stats calculations
    const totalPigs = pens.reduce((sum, p) => sum + p.count, 0);
    const totalCapacity = pens.reduce((sum, p) => sum + p.capacity, 0);
    const occupiedPens = pens.filter(p => p.count > 0).length;
    const warningCount = pens.filter(p => p.healthStatus === 'warning' || p.healthStatus === 'critical').length;

    // Drag and Drop handlers
    const handleDragStart = (e, penId) => {
        setDraggedPenId(penId);
        e.dataTransfer.setData('text/plain', penId);
    };

    const handleDragOver = (e, targetZone) => {
        e.preventDefault();
        setDragOverZone(targetZone);
    };

    const handleDrop = (e, targetZone) => {
        e.preventDefault();
        const penId = e.dataTransfer.getData('text/plain') || draggedPenId;
        if (!penId) return;

        setPens(prev => prev.map(p => {
            if (p.id === penId) {
                return { ...p, zone: targetZone };
            }
            return p;
        }));

        setDraggedPenId(null);
        setDragOverZone(null);
        setShowSuccessToast(true);
        setTimeout(() => setShowSuccessToast(false), 2500);
    };

    // Add new Pen dynamically in builder mode
    const handleAddNewPen = (zone) => {
        const nextId = `PEN-${Date.now().toString().slice(-4)}`;
        const newPen = {
            id: nextId,
            name: `Chuồng mới (${zone})`,
            zone: zone,
            zoneType: zone === 'Khu A' ? 'fattening' : zone === 'Khu B' ? 'breeding' : 'quarantine',
            breed: 'Heo thịt thương phẩm',
            count: 20,
            capacity: 30,
            ageDays: 50,
            avgWeight: 45.0,
            feedType: 'CP 551',
            dailyFeedBags: 1.8,
            temp: 26.5,
            humidity: 65,
            fanStatus: 'running',
            healthStatus: 'healthy',
            healthNote: 'Ô chuồng mới khởi tạo',
            entryDate: 'Hôm nay',
            targetDate: 'Chưa đặt'
        };
        setPens(prev => [newPen, ...prev]);
        setShowSuccessToast(true);
        setTimeout(() => setShowSuccessToast(false), 2500);
    };

    const getHealthBadge = (status) => {
        switch (status) {
            case 'healthy':
                return {
                    label: 'Khỏe mạnh',
                    bg: 'bg-emerald-50 text-emerald-700 border-emerald-200',
                    dot: 'bg-emerald-500',
                    border: 'border-emerald-200 hover:border-emerald-400'
                };
            case 'warning':
                return {
                    label: 'Cần theo dõi',
                    bg: 'bg-amber-50 text-amber-700 border-amber-200',
                    dot: 'bg-amber-500',
                    border: 'border-amber-200 hover:border-amber-400'
                };
            case 'critical':
                return {
                    label: 'Cách ly điều trị',
                    bg: 'bg-rose-50 text-rose-700 border-rose-200',
                    dot: 'bg-rose-500',
                    border: 'border-rose-200 hover:border-rose-400'
                };
            case 'empty':
                return {
                    label: 'Chuồng trống',
                    bg: 'bg-gray-100 text-gray-500 border-gray-200',
                    dot: 'bg-gray-400',
                    border: 'border-gray-200 hover:border-gray-300'
                };
            default:
                return { label: 'Bình thường', bg: 'bg-gray-100', dot: 'bg-gray-400', border: 'border-gray-100' };
        }
    };

    return (
        <div className="flex flex-col gap-6 max-w-[1700px] mx-auto pb-12 animate-in fade-in duration-200">
            {/* 1. TOP HEADER & KPI CARDS */}
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                {/* Total Pigs Card */}
                <div className="bg-[#0B4E3A] text-white p-5 rounded-2xl shadow-xs flex flex-col justify-between">
                    <div className="flex items-center justify-between">
                        <span className="text-xs font-semibold text-emerald-200/90 tracking-wide">
                            Tổng đàn heo hiện tại
                        </span>
                        <div className="w-8 h-8 rounded-xl bg-white/10 flex items-center justify-center text-white">
                            <span className="text-lg">🐷</span>
                        </div>
                    </div>
                    <div className="mt-2">
                        <p className="text-[26px] font-extrabold tracking-tight text-white leading-none">
                            {totalPigs.toLocaleString('vi-VN')} <span className="text-xs font-normal text-emerald-200">con</span>
                        </p>
                        <span className="text-xs text-emerald-300 font-semibold mt-2.5 flex items-center gap-1">
                            Sức chứa: {totalCapacity} con ({Math.round((totalPigs / totalCapacity) * 100)}% lấp đầy)
                        </span>
                    </div>
                </div>

                {/* Occupied Pens */}
                <div className="bg-white p-5 rounded-2xl shadow-xs border border-gray-100 flex flex-col justify-between">
                    <div className="flex items-center justify-between">
                        <span className="text-xs font-semibold text-gray-500 tracking-wide">
                            Quy mô ô chuồng
                        </span>
                        <div className="w-8 h-8 rounded-xl bg-emerald-50 text-emerald-700 flex items-center justify-center">
                            <Warehouse size={18} />
                        </div>
                    </div>
                    <div className="mt-2">
                        <p className="text-[26px] font-extrabold tracking-tight text-gray-900 leading-none">
                            {occupiedPens} / {pens.length} <span className="text-xs font-normal text-gray-400">ô có heo</span>
                        </p>
                        <span className="text-xs text-gray-400 font-medium mt-2.5 block">
                            {pens.filter(p => p.count === 0).length} ô chuồng đang sát trùng vệ sinh
                        </span>
                    </div>
                </div>

                {/* Health & Warnings */}
                <div className="bg-white p-5 rounded-2xl shadow-xs border border-gray-100 flex flex-col justify-between">
                    <div className="flex items-center justify-between">
                        <span className="text-xs font-semibold text-gray-500 tracking-wide">
                            Sức khỏe đàn
                        </span>
                        <div className={`w-8 h-8 rounded-xl flex items-center justify-center ${
                            warningCount > 0 ? 'bg-amber-50 text-amber-600' : 'bg-emerald-50 text-emerald-600'
                        }`}>
                            {warningCount > 0 ? <AlertTriangle size={18} /> : <CheckCircle2 size={18} />}
                        </div>
                    </div>
                    <div className="mt-2">
                        <p className={`text-[26px] font-extrabold tracking-tight leading-none ${
                            warningCount > 0 ? 'text-amber-600' : 'text-[#0B4E3A]'
                        }`}>
                            {warningCount > 0 ? `${warningCount} ô cảnh báo` : 'An toàn 100%'}
                        </p>
                        <span className="text-xs text-gray-400 font-medium mt-2.5 block">
                            Nhiệt độ TB chuồng: 26.5°C · Độ ẩm: 64%
                        </span>
                    </div>
                </div>

                {/* Silo Feed Inventory */}
                <div className="bg-white p-5 rounded-2xl shadow-xs border border-gray-100 flex flex-col justify-between">
                    <div className="flex items-center justify-between">
                        <span className="text-xs font-semibold text-gray-500 tracking-wide">
                            Tồn kho Silo Cám tổng
                        </span>
                        <div className="w-8 h-8 rounded-xl bg-sky-50 text-sky-600 flex items-center justify-center">
                            <Utensils size={18} />
                        </div>
                    </div>
                    <div className="mt-2">
                        <p className="text-[26px] font-extrabold tracking-tight text-gray-900 leading-none">
                            12.4 <span className="text-xs font-normal text-gray-400">tấn</span>
                        </p>
                        <span className="text-xs text-gray-400 font-medium mt-2.5 block">
                            Tiêu thụ ~18.5 bao CP 551 & Anco / ngày
                        </span>
                    </div>
                </div>
            </div>

            {/* 2. TOOLBAR & MODE TOGGLE */}
            <div className="bg-white border border-gray-100 rounded-3xl p-4 sm:p-5 shadow-xs flex flex-col md:flex-row md:items-center justify-between gap-4">
                {/* Left: Zone Filter Tabs */}
                <div className="flex items-center gap-1.5 overflow-x-auto bg-[#F4F7F5] p-1 rounded-full">
                    <button
                        onClick={() => setFilterZone('all')}
                        className={`px-4 py-1.5 rounded-full text-xs font-bold transition-all whitespace-nowrap ${
                            filterZone === 'all'
                                ? 'bg-[#0B4E3A] text-white shadow-xs'
                                : 'text-gray-600 hover:text-gray-900'
                        }`}
                    >
                        Toàn bộ trang trại
                    </button>
                    <button
                        onClick={() => setFilterZone('Khu A')}
                        className={`px-3 py-1.5 rounded-full text-xs font-semibold transition-all whitespace-nowrap ${
                            filterZone === 'Khu A'
                                ? 'bg-[#0B4E3A] text-white shadow-xs'
                                : 'text-gray-600 hover:text-gray-900'
                        }`}
                    >
                        Khu A (Heo thịt)
                    </button>
                    <button
                        onClick={() => setFilterZone('Khu B')}
                        className={`px-3 py-1.5 rounded-full text-xs font-semibold transition-all whitespace-nowrap ${
                            filterZone === 'Khu B'
                                ? 'bg-[#0B4E3A] text-white shadow-xs'
                                : 'text-gray-600 hover:text-gray-900'
                        }`}
                    >
                        Khu B (Nái & Heo con)
                    </button>
                    <button
                        onClick={() => setFilterZone('Khu C')}
                        className={`px-3 py-1.5 rounded-full text-xs font-semibold transition-all whitespace-nowrap ${
                            filterZone === 'Khu C'
                                ? 'bg-[#0B4E3A] text-white shadow-xs'
                                : 'text-gray-600 hover:text-gray-900'
                        }`}
                    >
                        Khu C (Cách ly & Trống)
                    </button>
                </div>

                {/* Right: Builder Mode Toggle Button */}
                <div className="flex items-center gap-3">
                    {showSuccessToast && (
                        <div className="px-3 py-1.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-bold flex items-center gap-1.5 animate-in fade-in">
                            <CheckCircle2 size={14} className="text-emerald-600" />
                            <span>Đã cập nhật vị trí chuồng!</span>
                        </div>
                    )}

                    <button
                        onClick={() => setIsBuilderMode(!isBuilderMode)}
                        className={`px-4 py-2 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all ${
                            isBuilderMode
                                ? 'bg-amber-500 hover:bg-amber-600 text-white shadow-sm ring-2 ring-amber-300'
                                : 'bg-[#EEF7F2] hover:bg-[#D9EFE3] text-[#0B4E3A] border border-[#CDE5D8]'
                        }`}
                    >
                        <Move size={15} />
                        <span>{isBuilderMode ? 'Đang bật Kéo thả (Builder Mode)' : 'Chế độ Kéo thả & Xây dựng'}</span>
                    </button>
                </div>
            </div>

            {/* BUILDER MODE HELPER BANNER */}
            {isBuilderMode && (
                <div className="bg-amber-50 border border-amber-200 rounded-2xl p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3 animate-in fade-in">
                    <div className="flex items-center gap-3">
                        <div className="w-8 h-8 rounded-xl bg-amber-500 text-white flex items-center justify-center shrink-0">
                            <Sparkles size={18} />
                        </div>
                        <div>
                            <h4 className="text-xs font-bold text-amber-900">Chế độ tùy biến sơ đồ trang trại đang bật!</h4>
                            <p className="text-[11px] text-amber-800/80 mt-0.5">
                                Bạn có thể <strong>kéo thả các thẻ chuồng</strong> giữa các khu vực để tái quy hoạch, hoặc bấm nút "+ Thêm chuồng mới" ở từng khu.
                            </p>
                        </div>
                    </div>
                    <button
                        onClick={() => setIsBuilderMode(false)}
                        className="px-4 py-1.5 bg-amber-600 hover:bg-amber-700 text-white rounded-xl text-xs font-bold self-end sm:self-auto shadow-2xs"
                    >
                        Lưu & Thoát chế độ
                    </button>
                </div>
            )}

            {/* 3. INTERACTIVE FARM LAYOUT CANVAS (ZONES & PENS) */}
            <div className="flex flex-col gap-6">
                
                {/* ZONE A: HEO THỊT THƯƠNG PHẨM */}
                {(filterZone === 'all' || filterZone === 'Khu A') && (
                    <div 
                        onDragOver={(e) => handleDragOver(e, 'Khu A')}
                        onDrop={(e) => handleDrop(e, 'Khu A')}
                        className={`bg-white rounded-3xl p-6 border transition-all ${
                            dragOverZone === 'Khu A' 
                                ? 'border-[#0B4E3A] ring-4 ring-emerald-500/10 bg-[#FAFCFB]' 
                                : 'border-gray-100 shadow-xs'
                        }`}
                    >
                        <div className="flex items-center justify-between pb-4 mb-5 border-b border-gray-100">
                            <div className="flex items-center gap-3">
                                <div className="w-10 h-10 rounded-2xl bg-emerald-100/60 text-[#0B4E3A] flex items-center justify-center font-bold text-sm">
                                    A
                                </div>
                                <div>
                                    <h3 className="text-base font-bold text-gray-900 leading-tight">
                                        Khu A: Dãy Nuôi Heo Thịt Thương Phẩm
                                    </h3>
                                    <p className="text-xs text-gray-400 mt-0.5">
                                        Chuồng lạnh công nghệ cao · Hệ thống quạt hút Cooling Pad · Máng ăn tự động
                                    </p>
                                </div>
                            </div>

                            {isBuilderMode && (
                                <button
                                    onClick={() => handleAddNewPen('Khu A')}
                                    className="px-3.5 py-1.5 rounded-xl bg-emerald-50 hover:bg-emerald-100 text-[#0B4E3A] border border-emerald-200 text-xs font-bold flex items-center gap-1.5 transition-all"
                                >
                                    <Plus size={14} />
                                    <span>Thêm ô chuồng A</span>
                                </button>
                            )}
                        </div>

                        {/* Grid of Pens */}
                        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-4 gap-4">
                            {pens.filter(p => p.zone === 'Khu A').map((pen) => {
                                const badge = getHealthBadge(pen.healthStatus);
                                return (
                                    <div
                                        key={pen.id}
                                        draggable={isBuilderMode}
                                        onDragStart={(e) => handleDragStart(e, pen.id)}
                                        onClick={() => setSelectedPen(pen)}
                                        className={`bg-[#FAFCFB] rounded-2xl p-4 border transition-all duration-200 flex flex-col justify-between cursor-pointer group ${badge.border} ${
                                            isBuilderMode ? 'hover:scale-102 cursor-grab active:cursor-grabbing border-dashed border-2' : 'hover:shadow-sm'
                                        }`}
                                    >
                                        <div>
                                            {/* Header */}
                                            <div className="flex items-center justify-between">
                                                <div className="flex items-center gap-2">
                                                    <span className="font-bold text-sm text-gray-900 group-hover:text-[#0B4E3A] transition-colors">
                                                        {pen.name}
                                                    </span>
                                                    {isBuilderMode && <Move size={12} className="text-gray-400" />}
                                                </div>
                                                <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold border flex items-center gap-1 ${badge.bg}`}>
                                                    <span className={`w-1.5 h-1.5 rounded-full ${badge.dot}`}></span>
                                                    {badge.label}
                                                </span>
                                            </div>

                                            {/* Breed */}
                                            <p className="text-[11px] text-gray-400 mt-1">
                                                {pen.breed}
                                            </p>

                                            {/* Progress Bar of Capacity */}
                                            <div className="mt-3">
                                                <div className="flex items-center justify-between text-xs mb-1">
                                                    <span className="text-gray-500 font-medium">Số lượng heo:</span>
                                                    <span className="font-bold text-gray-900">{pen.count} / {pen.capacity} con</span>
                                                </div>
                                                <div className="w-full h-2 bg-gray-200/70 rounded-full overflow-hidden">
                                                    <div 
                                                        className={`h-full rounded-full transition-all ${
                                                            pen.count >= pen.capacity ? 'bg-[#0B4E3A]' : 'bg-emerald-500'
                                                        }`}
                                                        style={{ width: `${Math.min(100, (pen.count / pen.capacity) * 100)}%` }}
                                                    />
                                                </div>
                                            </div>

                                            {/* Key Metrics */}
                                            <div className="grid grid-cols-2 gap-2 mt-3 pt-3 border-t border-gray-100 text-xs">
                                                <div className="bg-white p-2 rounded-xl border border-gray-100">
                                                    <span className="text-[10px] text-gray-400 block">Cân nặng TB</span>
                                                    <span className="font-bold text-gray-800">{pen.avgWeight} kg</span>
                                                </div>
                                                <div className="bg-white p-2 rounded-xl border border-gray-100">
                                                    <span className="text-[10px] text-gray-400 block">Tuổi đàn</span>
                                                    <span className="font-bold text-gray-800">{pen.ageDays} ngày</span>
                                                </div>
                                            </div>
                                        </div>

                                        {/* Bottom Sensor Telemetry */}
                                        <div className="mt-3 pt-3 border-t border-gray-100 flex items-center justify-between text-[11px] text-gray-400">
                                            <div className="flex items-center gap-1 text-gray-600">
                                                <Thermometer size={13} className="text-amber-500" />
                                                <span>{pen.temp}°C</span>
                                            </div>
                                            <div className="flex items-center gap-1 text-gray-600">
                                                <Droplets size={13} className="text-sky-500" />
                                                <span>{pen.humidity}%</span>
                                            </div>
                                            <div className="flex items-center gap-1 text-[#0B4E3A] font-semibold">
                                                <Wind size={13} />
                                                <span>{pen.fanStatus === 'running' ? 'Bật' : 'Tắt'}</span>
                                            </div>
                                        </div>
                                    </div>
                                );
                            })}
                        </div>
                    </div>
                )}

                {/* ZONE B: HEO NÁI & HEO CON */}
                {(filterZone === 'all' || filterZone === 'Khu B') && (
                    <div 
                        onDragOver={(e) => handleDragOver(e, 'Khu B')}
                        onDrop={(e) => handleDrop(e, 'Khu B')}
                        className={`bg-white rounded-3xl p-6 border transition-all ${
                            dragOverZone === 'Khu B' 
                                ? 'border-[#0B4E3A] ring-4 ring-emerald-500/10 bg-[#FAFCFB]' 
                                : 'border-gray-100 shadow-xs'
                        }`}
                    >
                        <div className="flex items-center justify-between pb-4 mb-5 border-b border-gray-100">
                            <div className="flex items-center gap-3">
                                <div className="w-10 h-10 rounded-2xl bg-sky-100/60 text-sky-700 flex items-center justify-center font-bold text-sm">
                                    B
                                </div>
                                <div>
                                    <h3 className="text-base font-bold text-gray-900 leading-tight">
                                        Khu B: Dãy Heo Nái Sinh Sản & Heo Con Cai Sữa
                                    </h3>
                                    <p className="text-xs text-gray-400 mt-0.5">
                                        Đèn sưởi hồng ngoại tự động · Chế độ dinh dưỡng đặc biệt theo chu kỳ nái
                                    </p>
                                </div>
                            </div>

                            {isBuilderMode && (
                                <button
                                    onClick={() => handleAddNewPen('Khu B')}
                                    className="px-3.5 py-1.5 rounded-xl bg-sky-50 hover:bg-sky-100 text-sky-700 border border-sky-200 text-xs font-bold flex items-center gap-1.5 transition-all"
                                >
                                    <Plus size={14} />
                                    <span>Thêm ô chuồng B</span>
                                </button>
                            )}
                        </div>

                        {/* Grid of Pens */}
                        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
                            {pens.filter(p => p.zone === 'Khu B').map((pen) => {
                                const badge = getHealthBadge(pen.healthStatus);
                                return (
                                    <div
                                        key={pen.id}
                                        draggable={isBuilderMode}
                                        onDragStart={(e) => handleDragStart(e, pen.id)}
                                        onClick={() => setSelectedPen(pen)}
                                        className={`bg-[#FAFCFB] rounded-2xl p-4 border transition-all duration-200 flex flex-col justify-between cursor-pointer group ${badge.border} ${
                                            isBuilderMode ? 'hover:scale-102 cursor-grab active:cursor-grabbing border-dashed border-2' : 'hover:shadow-sm'
                                        }`}
                                    >
                                        <div>
                                            <div className="flex items-center justify-between">
                                                <span className="font-bold text-sm text-gray-900 group-hover:text-[#0B4E3A] transition-colors">
                                                    {pen.name}
                                                </span>
                                                <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold border flex items-center gap-1 ${badge.bg}`}>
                                                    <span className={`w-1.5 h-1.5 rounded-full ${badge.dot}`}></span>
                                                    {badge.label}
                                                </span>
                                            </div>

                                            <p className="text-[11px] text-gray-400 mt-1">
                                                {pen.breed}
                                            </p>

                                            <div className="mt-3">
                                                <div className="flex items-center justify-between text-xs mb-1">
                                                    <span className="text-gray-500 font-medium">Số lượng:</span>
                                                    <span className="font-bold text-gray-900">{pen.count} / {pen.capacity} con</span>
                                                </div>
                                                <div className="w-full h-2 bg-gray-200/70 rounded-full overflow-hidden">
                                                    <div 
                                                        className="h-full rounded-full bg-sky-500 transition-all"
                                                        style={{ width: `${Math.min(100, (pen.count / pen.capacity) * 100)}%` }}
                                                    />
                                                </div>
                                            </div>

                                            <div className="grid grid-cols-2 gap-2 mt-3 pt-3 border-t border-gray-100 text-xs">
                                                <div className="bg-white p-2 rounded-xl border border-gray-100">
                                                    <span className="text-[10px] text-gray-400 block">Cân nặng TB</span>
                                                    <span className="font-bold text-gray-800">{pen.avgWeight} kg</span>
                                                </div>
                                                <div className="bg-white p-2 rounded-xl border border-gray-100">
                                                    <span className="text-[10px] text-gray-400 block">Cám sử dụng</span>
                                                    <span className="font-bold text-gray-800 truncate block">{pen.feedType}</span>
                                                </div>
                                            </div>
                                        </div>

                                        <div className="mt-3 pt-3 border-t border-gray-100 flex items-center justify-between text-[11px] text-gray-400">
                                            <div className="flex items-center gap-1 text-gray-600">
                                                <Thermometer size={13} className="text-amber-500" />
                                                <span>{pen.temp}°C</span>
                                            </div>
                                            <span className="text-xs font-semibold text-sky-700">{pen.targetDate}</span>
                                        </div>
                                    </div>
                                );
                            })}
                        </div>
                    </div>
                )}

                {/* ZONE C: CÁCH LY & TRỐNG */}
                {(filterZone === 'all' || filterZone === 'Khu C') && (
                    <div 
                        onDragOver={(e) => handleDragOver(e, 'Khu C')}
                        onDrop={(e) => handleDrop(e, 'Khu C')}
                        className={`bg-white rounded-3xl p-6 border transition-all ${
                            dragOverZone === 'Khu C' 
                                ? 'border-[#0B4E3A] ring-4 ring-emerald-500/10 bg-[#FAFCFB]' 
                                : 'border-gray-100 shadow-xs'
                        }`}
                    >
                        <div className="flex items-center justify-between pb-4 mb-5 border-b border-gray-100">
                            <div className="flex items-center gap-3">
                                <div className="w-10 h-10 rounded-2xl bg-amber-100/60 text-amber-800 flex items-center justify-center font-bold text-sm">
                                    C
                                </div>
                                <div>
                                    <h3 className="text-base font-bold text-gray-900 leading-tight">
                                        Khu C: Khu Cách Ly Điều Trị & Ô Chuồng Trống
                                    </h3>
                                    <p className="text-xs text-gray-400 mt-0.5">
                                        Quy chuẩn an toàn sinh học BIO-SECURITY nghiêm ngặt · Cách ly nguồn lây nhiễm
                                    </p>
                                </div>
                            </div>

                            {isBuilderMode && (
                                <button
                                    onClick={() => handleAddNewPen('Khu C')}
                                    className="px-3.5 py-1.5 rounded-xl bg-amber-50 hover:bg-amber-100 text-amber-800 border border-amber-200 text-xs font-bold flex items-center gap-1.5 transition-all"
                                >
                                    <Plus size={14} />
                                    <span>Thêm ô chuồng C</span>
                                </button>
                            )}
                        </div>

                        {/* Grid of Pens */}
                        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
                            {pens.filter(p => p.zone === 'Khu C').map((pen) => {
                                const badge = getHealthBadge(pen.healthStatus);
                                return (
                                    <div
                                        key={pen.id}
                                        draggable={isBuilderMode}
                                        onDragStart={(e) => handleDragStart(e, pen.id)}
                                        onClick={() => setSelectedPen(pen)}
                                        className={`bg-[#FAFCFB] rounded-2xl p-4 border transition-all duration-200 flex flex-col justify-between cursor-pointer group ${badge.border} ${
                                            isBuilderMode ? 'hover:scale-102 cursor-grab active:cursor-grabbing border-dashed border-2' : 'hover:shadow-sm'
                                        }`}
                                    >
                                        <div>
                                            <div className="flex items-center justify-between">
                                                <span className="font-bold text-sm text-gray-900 group-hover:text-[#0B4E3A] transition-colors">
                                                    {pen.name}
                                                </span>
                                                <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold border flex items-center gap-1 ${badge.bg}`}>
                                                    <span className={`w-1.5 h-1.5 rounded-full ${badge.dot}`}></span>
                                                    {badge.label}
                                                </span>
                                            </div>

                                            <p className="text-[11px] text-gray-400 mt-1">
                                                {pen.breed}
                                            </p>

                                            <div className="mt-3">
                                                <div className="flex items-center justify-between text-xs mb-1">
                                                    <span className="text-gray-500 font-medium">Số lượng:</span>
                                                    <span className="font-bold text-gray-900">{pen.count} / {pen.capacity} con</span>
                                                </div>
                                                <div className="w-full h-2 bg-gray-200/70 rounded-full overflow-hidden">
                                                    <div 
                                                        className={`h-full rounded-full transition-all ${
                                                            pen.healthStatus === 'critical' ? 'bg-rose-500' : 'bg-gray-400'
                                                        }`}
                                                        style={{ width: `${Math.min(100, (pen.count / pen.capacity) * 100)}%` }}
                                                    />
                                                </div>
                                            </div>

                                            <div className="mt-3 pt-3 border-t border-gray-100 text-xs text-gray-600 line-clamp-2">
                                                {pen.healthNote}
                                            </div>
                                        </div>

                                        <div className="mt-3 pt-3 border-t border-gray-100 flex items-center justify-between text-[11px] text-gray-400">
                                            <span>Mã: {pen.id}</span>
                                            <span className="text-xs font-semibold text-amber-700">{pen.targetDate}</span>
                                        </div>
                                    </div>
                                );
                            })}
                        </div>
                    </div>
                )}
            </div>

            {/* 4. MODAL / DRAWER CHI TIẾT Ô CHUỒNG (KHI CLICK VÀO 1 CHUỒNG) */}
            {selectedPen && (
                <div className="fixed inset-0 bg-black/40 backdrop-blur-xs flex items-center justify-center z-50 p-4">
                    <div className="bg-white rounded-3xl max-w-xl w-full p-6 sm:p-7 shadow-2xl animate-in fade-in zoom-in-95">
                        <div className="flex items-center justify-between pb-4 border-b border-gray-100">
                            <div>
                                <div className="flex items-center gap-2">
                                    <h3 className="text-xl font-bold text-gray-900">{selectedPen.name}</h3>
                                    <span className="font-mono text-xs text-gray-400">({selectedPen.id})</span>
                                </div>
                                <p className="text-xs text-gray-400 mt-0.5">Phân khu: {selectedPen.zone} · Giống: {selectedPen.breed}</p>
                            </div>
                            <button 
                                onClick={() => setSelectedPen(null)}
                                className="p-1 rounded-full text-gray-400 hover:text-gray-600 hover:bg-gray-100"
                            >
                                <X size={20} />
                            </button>
                        </div>

                        {/* Pen Detail Attributes */}
                        <div className="grid grid-cols-2 sm:grid-cols-3 gap-3 mt-5 text-xs">
                            <div className="p-3 bg-gray-50 rounded-2xl border border-gray-100">
                                <span className="text-gray-400 block text-[10px]">Số lượng đàn</span>
                                <span className="text-base font-extrabold text-gray-900 mt-0.5 block">{selectedPen.count} / {selectedPen.capacity} con</span>
                            </div>

                            <div className="p-3 bg-gray-50 rounded-2xl border border-gray-100">
                                <span className="text-gray-400 block text-[10px]">Cân nặng TB</span>
                                <span className="text-base font-extrabold text-[#0B4E3A] mt-0.5 block">{selectedPen.avgWeight} kg</span>
                            </div>

                            <div className="p-3 bg-gray-50 rounded-2xl border border-gray-100">
                                <span className="text-gray-400 block text-[10px]">Tuổi heo</span>
                                <span className="text-base font-extrabold text-gray-900 mt-0.5 block">{selectedPen.ageDays} ngày</span>
                            </div>

                            <div className="p-3 bg-gray-50 rounded-2xl border border-gray-100">
                                <span className="text-gray-400 block text-[10px]">Loại cám</span>
                                <span className="font-bold text-gray-800 mt-0.5 block truncate">{selectedPen.feedType}</span>
                            </div>

                            <div className="p-3 bg-gray-50 rounded-2xl border border-gray-100">
                                <span className="text-gray-400 block text-[10px]">Tiêu thụ cám</span>
                                <span className="font-bold text-gray-800 mt-0.5 block">{selectedPen.dailyFeedBags} bao / ngày</span>
                            </div>

                            <div className="p-3 bg-gray-50 rounded-2xl border border-gray-100">
                                <span className="text-gray-400 block text-[10px]">Môi trường</span>
                                <span className="font-bold text-gray-800 mt-0.5 block">{selectedPen.temp}°C · {selectedPen.humidity}%</span>
                            </div>
                        </div>

                        {/* Health Note Box */}
                        <div className="mt-4 p-4 rounded-2xl bg-emerald-50/60 border border-emerald-100 text-xs">
                            <span className="font-bold text-[#0B4E3A] block mb-1">Nhật ký sức khỏe & Ghi chú kỹ thuật:</span>
                            <p className="text-gray-700 leading-relaxed">{selectedPen.healthNote}</p>
                            <span className="text-[10px] text-gray-400 mt-2 block">Ngày vào đàn: {selectedPen.entryDate} · Dự kiến xuất: {selectedPen.targetDate}</span>
                        </div>

                        {/* Action Buttons */}
                        <div className="grid grid-cols-2 gap-3 mt-6 pt-4 border-t border-gray-100">
                            <button 
                                onClick={() => {
                                    alert(`Đã ghi nhận thêm 1 bao cám ${selectedPen.feedType} cho ${selectedPen.name}!`);
                                }}
                                className="py-2.5 px-4 rounded-xl border border-[#0B4E3A] text-[#0B4E3A] hover:bg-emerald-50 text-xs font-bold flex items-center justify-center gap-2 transition-colors"
                            >
                                <Utensils size={15} />
                                <span>Ghi nhận ăn cám</span>
                            </button>

                            <button 
                                onClick={() => {
                                    alert(`Đã lập phiếu điều chuyển đàn cho ${selectedPen.name}!`);
                                }}
                                className="py-2.5 px-4 rounded-xl bg-[#0B4E3A] hover:bg-[#083b2c] text-white text-xs font-bold flex items-center justify-center gap-2 shadow-sm transition-colors"
                            >
                                <Move size={15} />
                                <span>Điều chuyển chuồng</span>
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
};

export default FarmPage;

