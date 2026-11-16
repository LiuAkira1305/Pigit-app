import React, { useState } from 'react';
import {
  Boxes,
  PackagePlus,
  AlertTriangle,
  Clock,
  Tag,
  Calculator,
  Search,
  Filter,
  Plus,
  ArrowUpRight,
  CheckCircle2,
  Warehouse,
  Layers,
  Calendar,
  Truck,
  Edit3,
  Eye,
  X,
  FileSpreadsheet,
  Sparkles,
  ShieldAlert
} from 'lucide-react';

// Mock Products matching DB schema `products`
const initialProducts = [
  {
    id: 1,
    code: 'CP-551',
    name: 'Cám hỗn hợp Heo Tập Ăn CP 551',
    category: 'Cám Heo Con',
    supplier: 'C.P. Việt Nam',
    unit: 'bao',
    weightKg: 25,
    importPrice: 410000,
    salePrice: 480000,
    minStockAlert: 100,
    homeStock: 340,
    farmAStock: 85,
    farmBStock: 40,
    isActive: true
  },
  {
    id: 2,
    code: 'CG-566',
    name: 'Cám Heo Thịt Siêu Nạc Cargill 566',
    category: 'Cám Heo Thịt',
    supplier: 'Cargill',
    unit: 'bao',
    weightKg: 40,
    importPrice: 455000,
    salePrice: 520000,
    minStockAlert: 150,
    homeStock: 120, // Below minStockAlert (150) -> Low stock warning!
    farmAStock: 110,
    farmBStock: 60,
    isActive: true
  },
  {
    id: 3,
    code: 'AC-9104',
    name: 'Cám Heo Vỗ Béo Xuất Chuồng Anco 9104',
    category: 'Cám Heo Thịt',
    supplier: 'Anco (Masan)',
    unit: 'bao',
    weightKg: 25,
    importPrice: 345000,
    salePrice: 405000,
    minStockAlert: 100,
    homeStock: 450,
    farmAStock: 95,
    farmBStock: 30,
    isActive: true
  },
  {
    id: 4,
    code: 'DH-7602',
    name: 'Cám Heo Nái Nuôi Con De Heus 7602',
    category: 'Cám Heo Nái',
    supplier: 'De Heus',
    unit: 'bao',
    weightKg: 25,
    importPrice: 390000,
    salePrice: 450000,
    minStockAlert: 80,
    homeStock: 65, // Below minStockAlert (80) -> Low stock warning!
    farmAStock: 20,
    farmBStock: 75,
    isActive: true
  },
  {
    id: 5,
    code: 'JF-102',
    name: 'Đậm Đặc Heo Thịt Japfa Comfeed 102',
    category: 'Cám Đậm Đặc',
    supplier: 'Japfa',
    unit: 'bao',
    weightKg: 25,
    importPrice: 510000,
    salePrice: 590000,
    minStockAlert: 60,
    homeStock: 145,
    farmAStock: 40,
    farmBStock: 25,
    isActive: true
  }
];

// Mock Lot Balances matching DB `v_lot_balances` & `import_details` (expiry_date = manufacture_date + 2 months)
const initialLots = [
  {
    detailId: 'LOT-2609-01',
    batchCode: 'NK-2026-089',
    productCode: 'CG-566',
    productName: 'Cargill 566 (40kg)',
    supplier: 'Cargill',
    location: 'Kho Nhà (Cửa hàng)',
    mfgDate: '2026-09-12',
    expDate: '2026-11-12',
    daysLeft: 8,
    initialQty: 150,
    remainingQty: 45,
    unitCost: 450000,
    fifoRank: 1,
    status: 'EXPIRING_SOON'
  },
  {
    detailId: 'LOT-2609-04',
    batchCode: 'NK-2026-092',
    productCode: 'CP-551',
    productName: 'CP 551 (25kg)',
    supplier: 'C.P. Việt Nam',
    location: 'Kho Nhà (Cửa hàng)',
    mfgDate: '2026-09-18',
    expDate: '2026-11-18',
    daysLeft: 14,
    initialQty: 200,
    remainingQty: 90,
    unitCost: 410000,
    fifoRank: 1,
    status: 'EXPIRING_SOON'
  },
  {
    detailId: 'LOT-2610-02',
    batchCode: 'NK-2026-104',
    productCode: 'CP-551',
    productName: 'CP 551 (25kg)',
    supplier: 'C.P. Việt Nam',
    location: 'Kho Nhà (Cửa hàng)',
    mfgDate: '2026-10-15',
    expDate: '2026-12-15',
    daysLeft: 41,
    initialQty: 250,
    remainingQty: 250,
    unitCost: 410000,
    fifoRank: 2,
    status: 'GOOD'
  },
  {
    detailId: 'LOT-2610-05',
    batchCode: 'NK-2026-108',
    productCode: 'AC-9104',
    productName: 'Anco 9104 (25kg)',
    supplier: 'Anco (Masan)',
    location: 'Trại Khu A (Heo Thịt)',
    mfgDate: '2026-10-20',
    expDate: '2026-12-20',
    daysLeft: 46,
    initialQty: 120,
    remainingQty: 95,
    unitCost: 345000,
    fifoRank: 1,
    status: 'GOOD'
  },
  {
    detailId: 'LOT-2608-19',
    batchCode: 'NK-2026-071',
    productCode: 'DH-7602',
    productName: 'De Heus 7602 (25kg)',
    supplier: 'De Heus',
    location: 'Kho Nhà (Cửa hàng)',
    mfgDate: '2026-09-01',
    expDate: '2026-11-01',
    daysLeft: -3,
    initialQty: 80,
    remainingQty: 12,
    unitCost: 388000,
    fifoRank: 1,
    status: 'EXPIRED'
  }
];

const customerTiers = [
  { id: 'RETAIL', name: 'Hộ chăn nuôi lẻ', discountPercent: 0, badge: 'Giá niêm yết', desc: 'Mua lẻ từng đợt, thanh toán tiền mặt hoặc ghi nợ ngắn hạn' },
  { id: 'FARM_PARTNER', name: 'Trại vệ tinh / Gia công', discountPercent: 3.5, badge: 'Chiết khấu 3.5%', desc: 'Hợp đồng bao tiêu lứa heo 120 ngày, đối trừ khi xuất chuồng' },
  { id: 'WHOLESALE_VIP', name: 'Đại lý cấp 1 (VIP)', discountPercent: 6.0, badge: 'Chiết khấu 6.0%', desc: 'Đại lý phân phối sản lượng > 300 bao/tháng' },
];

const volumeTiers = [
  { minBags: 1, maxBags: 19, deltaPerBag: 0, note: 'Đơn giá chuẩn theo hạng khách' },
  { minBags: 20, maxBags: 49, deltaPerBag: 10000, note: 'Giảm trực tiếp 10.000đ/bao' },
  { minBags: 50, maxBags: 99, deltaPerBag: 18000, note: 'Giảm 18.000đ/bao + Hỗ trợ bốc xếp' },
  { minBags: 100, maxBags: 9999, deltaPerBag: 25000, note: 'Giảm 25.000đ/bao + Miễn phí xe tải giao tận trại' },
];

const formatVND = (val) => new Intl.NumberFormat('vi-VN').format(Math.round(val)) + 'đ';

const InventoryAndProductPage = () => {
  // Active sub-tab: 'INVENTORY' (STT 9) | 'INTAKE' (STT 10) | 'PRODUCTS' (STT 7) | 'PRICING' (STT 8)
  const [activeTab, setActiveTab] = useState('INVENTORY');
  const [products, setProducts] = useState(initialProducts);
  const [lots, setLots] = useState(initialLots);
  const [selectedLot, setSelectedLot] = useState(initialLots[0]);
  const [locationFilter, setLocationFilter] = useState('ALL');
  const [lotStatusFilter, setLotStatusFilter] = useState('ALL');
  const [searchQuery, setSearchQuery] = useState('');
  const [showProductModal, setShowProductModal] = useState(false);
  const [toast, setToast] = useState('');

  // Pricing simulator state (STT 8 - Eq. 2.9)
  const [simProduct, setSimProduct] = useState(initialProducts[0]);
  const [simTier, setSimTier] = useState(customerTiers[1]);
  const [simQty, setSimQty] = useState(35);

  // Warehouse Intake Form State (STT 10)
  const [intakeForm, setIntakeForm] = useState({
    supplier: 'C.P. Việt Nam',
    importDate: '2026-11-04',
    note: 'Nhập bổ sung cám vụ Đông Xuân',
    lines: [
      { productId: 1, productCode: 'CP-551', qty: 100, unitCost: 410000, destination: 'HOME', mfgDate: '2026-10-28' },
      { productId: 1, productCode: 'CP-551', qty: 50, unitCost: 410000, destination: 'FARM_A', mfgDate: '2026-10-28' }
    ]
  });

  // Product Form Modal State (STT 7)
  const [newProd, setNewProd] = useState({
    code: '',
    name: '',
    category: 'Cám Heo Thịt',
    supplier: 'C.P. Việt Nam',
    weightKg: 25,
    importPrice: 400000,
    salePrice: 465000,
    minStockAlert: 100
  });

  const triggerToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(''), 3200);
  };

  // Filtered lots for STT 9
  const filteredLots = lots.filter((l) => {
    const matchLoc = locationFilter === 'ALL' ||
      (locationFilter === 'HOME' && l.location.includes('Kho Nhà')) ||
      (locationFilter === 'FARM' && l.location.includes('Trại'));
    const matchStatus = lotStatusFilter === 'ALL' || l.status === lotStatusFilter;
    const matchSearch = l.productName.toLowerCase().includes(searchQuery.toLowerCase()) ||
      l.detailId.toLowerCase().includes(searchQuery.toLowerCase()) ||
      l.batchCode.toLowerCase().includes(searchQuery.toLowerCase());
    return matchLoc && matchStatus && matchSearch;
  });

  // Eq 2.9 Pricing Calculation
  const activeVolRule = volumeTiers.find(v => simQty >= v.minBags && simQty <= v.maxBags) || volumeTiers[0];
  const discountedBase = simProduct.salePrice * (1 - simTier.discountPercent / 100);
  const finalUnitPrice = Math.max(simProduct.importPrice, discountedBase - activeVolRule.deltaPerBag);
  const totalNetPrice = simQty * finalUnitPrice;

  // Handle adding intake line (STT 10)
  const addIntakeLine = () => {
    setIntakeForm({
      ...intakeForm,
      lines: [
        ...intakeForm.lines,
        { productId: 2, productCode: 'CG-566', qty: 50, unitCost: 455000, destination: 'HOME', mfgDate: '2026-11-01' }
      ]
    });
  };

  const handleCommitIntake = (e) => {
    e.preventDefault();
    const totalBags = intakeForm.lines.reduce((acc, item) => acc + Number(item.qty), 0);
    const createdLot = {
      detailId: `LOT-2611-0${lots.length + 1}`,
      batchCode: `NK-2026-11${lots.length + 1}`,
      productCode: intakeForm.lines[0].productCode,
      productName: `${intakeForm.lines[0].productCode} (Lô mới)`,
      supplier: intakeForm.supplier,
      location: intakeForm.lines[0].destination === 'HOME' ? 'Kho Nhà (Cửa hàng)' : 'Trại Khu A (Heo Thịt)',
      mfgDate: intakeForm.lines[0].mfgDate,
      expDate: '2026-12-28',
      daysLeft: 54,
      initialQty: totalBags,
      remainingQty: totalBags,
      unitCost: intakeForm.lines[0].unitCost,
      fifoRank: 3,
      status: 'GOOD'
    };
    setLots([createdLot, ...lots]);
    setSelectedLot(createdLot);
    triggerToast(`Đã ghi sổ cái kho (stock_movements): Nhập +${totalBags} bao vào hệ thống!`);
    setActiveTab('INVENTORY');
  };

  const handleCreateProduct = (e) => {
    e.preventDefault();
    if (!newProd.code || !newProd.name) return;
    const item = {
      id: products.length + 1,
      ...newProd,
      unit: 'bao',
      homeStock: 0,
      farmAStock: 0,
      farmBStock: 0,
      isActive: true
    };
    setProducts([item, ...products]);
    setShowProductModal(false);
    triggerToast(`Đã thêm mã cám ${item.code} vào Danh mục sản phẩm!`);
  };

  return (
    <div className="space-y-5">
      {/* Toast Notification */}
      {toast && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#0B4E3A] text-white px-5 py-3.5 rounded-2xl shadow-xl border border-emerald-400/30 flex items-center gap-3 text-xs font-bold">
          <CheckCircle2 size={18} className="text-emerald-300 shrink-0" />
          <span>{toast}</span>
        </div>
      )}

      {/* Top Navigation Pill Bar for STT 7, 8, 9, 10 */}
      <div className="bg-white rounded-2xl p-2 border border-gray-100 shadow-2xs flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap items-center gap-1.5">
          <button
            onClick={() => setActiveTab('INVENTORY')}
            className={`px-4 py-2.5 rounded-xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
              activeTab === 'INVENTORY'
                ? 'bg-[#0B4E3A] text-white shadow-xs'
                : 'text-gray-600 hover:bg-[#EEF6F2] hover:text-[#0B4E3A]'
            }`}
          >
            <Boxes size={16} />
            <span>Tồn kho theo Lô & FIFO (STT 9)</span>
            <span className="px-2 py-0.5 rounded-full text-[10px] bg-amber-400/20 text-amber-300 border border-amber-300/30">
              3 lô cận hạn
            </span>
          </button>

          <button
            onClick={() => setActiveTab('INTAKE')}
            className={`px-4 py-2.5 rounded-xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
              activeTab === 'INTAKE'
                ? 'bg-[#0B4E3A] text-white shadow-xs'
                : 'text-gray-600 hover:bg-[#EEF6F2] hover:text-[#0B4E3A]'
            }`}
          >
            <PackagePlus size={16} />
            <span>Nhập lô hàng từ NSX (STT 10)</span>
          </button>

          <button
            onClick={() => setActiveTab('PRODUCTS')}
            className={`px-4 py-2.5 rounded-xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
              activeTab === 'PRODUCTS'
                ? 'bg-[#0B4E3A] text-white shadow-xs'
                : 'text-gray-600 hover:bg-[#EEF6F2] hover:text-[#0B4E3A]'
            }`}
          >
            <Tag size={16} />
            <span>Danh mục Cám & Quy cách (STT 7)</span>
          </button>

          <button
            onClick={() => setActiveTab('PRICING')}
            className={`px-4 py-2.5 rounded-xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
              activeTab === 'PRICING'
                ? 'bg-[#0B4E3A] text-white shadow-xs'
                : 'text-gray-600 hover:bg-[#EEF6F2] hover:text-[#0B4E3A]'
            }`}
          >
            <Calculator size={16} />
            <span>Công thức & Bậc giá sỉ/lẻ (STT 8)</span>
          </button>
        </div>

        <div className="flex items-center gap-2 pr-2">
          <span className="text-[11px] text-gray-400 font-medium hidden xl:inline">
            Đồng bộ Sổ cái kho (`stock_movements`)
          </span>
        </div>
      </div>

      {/* =====================================================================
          TAB 1: INVENTORY PAGE (STT 9 - TỒN KHO THEO LÔ, HẠN DÙNG, FIFO)
         ===================================================================== */}
      {activeTab === 'INVENTORY' && (
        <>
          {/* 4 KPI Cards */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="bg-[#0B4E3A] text-white rounded-2xl p-5 shadow-xs flex items-center justify-between">
              <div>
                <p className="text-xs text-emerald-200/90 font-semibold">Tổng tồn Kho Nhà (Bán lẻ)</p>
                <p className="text-[26px] font-black tracking-tight mt-1">1.120 bao</p>
                <span className="text-[11px] text-emerald-300 flex items-center gap-1 mt-1">
                  <ArrowUpRight size={13} /> Giá trị vốn: 458.200.000đ
                </span>
              </div>
              <div className="w-11 h-11 rounded-xl bg-white/10 flex items-center justify-center">
                <Warehouse size={22} />
              </div>
            </div>

            <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-xs flex items-center justify-between">
              <div>
                <p className="text-xs text-gray-400 font-semibold">Tồn kho tại các Trại Heo</p>
                <p className="text-[26px] font-black text-gray-900 tracking-tight mt-1">580 bao</p>
                <span className="text-[11px] text-gray-500 mt-1 block">
                  Trại Khu A: 350 bao · Khu B: 230 bao
                </span>
              </div>
              <div className="w-11 h-11 rounded-xl bg-[#EEF6F2] text-[#0B4E3A] flex items-center justify-center">
                <Layers size={22} />
              </div>
            </div>

            <div className="bg-white rounded-2xl p-5 border border-amber-200/80 shadow-xs flex items-center justify-between">
              <div>
                <p className="text-xs text-amber-700 font-bold">Lô sắp hết hạn (&le; 30 ngày)</p>
                <p className="text-[26px] font-black text-amber-600 tracking-tight mt-1">135 bao</p>
                <span className="text-[11px] text-amber-700 font-semibold mt-1 block">
                  2 lô cần ưu tiên xuất FIFO ngay
                </span>
              </div>
              <div className="w-11 h-11 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center">
                <Clock size={22} />
              </div>
            </div>

            <div className="bg-white rounded-2xl p-5 border border-rose-200/80 shadow-xs flex items-center justify-between">
              <div>
                <p className="text-xs text-rose-700 font-bold">Cảnh báo chạm đáy & Hết hạn</p>
                <p className="text-[26px] font-black text-rose-600 tracking-tight mt-1">2 mã / 1 lô</p>
                <span className="text-[11px] text-rose-600 font-semibold mt-1 block">
                  CG-566, DH-7602 dưới ngưỡng an toàn
                </span>
              </div>
              <div className="w-11 h-11 rounded-xl bg-rose-50 text-rose-600 flex items-center justify-center">
                <AlertTriangle size={22} />
              </div>
            </div>
          </div>

          {/* FIFO Rule Banner */}
          <div className="bg-[#EEF6F2] border border-[#D9E9DF] rounded-2xl px-4 py-3 flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-3">
              <div className="w-8 h-8 rounded-xl bg-[#0B4E3A] text-white flex items-center justify-center shrink-0">
                <Sparkles size={16} />
              </div>
              <p className="text-xs text-gray-700 leading-relaxed">
                <strong className="text-[#0B4E3A]">Quy tắc Sổ cái Kho & FIFO tự động:</strong> Hạn sử dụng cám tự động tính bằng <code className="bg-white px-1.5 py-0.5 rounded text-[#0B4E3A] font-bold">NSX + 2 tháng</code>. Khi tạo đơn bán hoặc xuất cám cho trại, hệ thống tự động đề xuất lô có <strong className="text-amber-700">FIFO Rank #1</strong> (cận hạn nhất).
              </p>
            </div>
            <button
              onClick={() => setActiveTab('INTAKE')}
              className="text-xs font-bold text-[#0B4E3A] hover:underline shrink-0 cursor-pointer"
            >
              + Nhập lô mới ngay &rarr;
            </button>
          </div>

          {/* Split Layout: Lot Table (8 cols) + FIFO & Lot Detail Inspector (4 cols) */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
            <div className="lg:col-span-8 bg-white rounded-2xl border border-gray-100 shadow-xs p-5">
              {/* Filter Bar */}
              <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
                <div className="flex items-center gap-1.5 bg-[#F7FAF8] p-1 rounded-xl border border-gray-200">
                  {[
                    { id: 'ALL', label: 'Tất cả vị trí' },
                    { id: 'HOME', label: 'Kho Nhà (Bán hàng)' },
                    { id: 'FARM', label: 'Kho Trại Heo' }
                  ].map((tab) => (
                    <button
                      key={tab.id}
                      onClick={() => setLocationFilter(tab.id)}
                      className={`px-3 py-1.5 rounded-lg text-xs font-bold transition-all cursor-pointer ${
                        locationFilter === tab.id
                          ? 'bg-[#0B4E3A] text-white shadow-2xs'
                          : 'text-gray-600 hover:text-gray-900'
                      }`}
                    >
                      {tab.label}
                    </button>
                  ))}
                </div>

                <div className="flex items-center gap-2">
                  <select
                    value={lotStatusFilter}
                    onChange={(e) => setLotStatusFilter(e.target.value)}
                    className="px-3 py-1.5 rounded-xl border border-gray-200 text-xs font-semibold text-gray-700 bg-white focus:outline-none focus:border-[#0B4E3A]"
                  >
                    <option value="ALL">Mọi trạng thái hạn dùng</option>
                    <option value="EXPIRING_SOON">Sắp hết hạn (&le; 30 ngày)</option>
                    <option value="EXPIRED">Đã quá hạn (Cần khóa/xử lý)</option>
                    <option value="GOOD">Còn hạn tốt (&gt; 30 ngày)</option>
                  </select>

                  <div className="relative w-48">
                    <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" />
                    <input
                      type="text"
                      placeholder="Tìm mã lô, tên cám..."
                      value={searchQuery}
                      onChange={(e) => setSearchQuery(e.target.value)}
                      className="w-full pl-8 pr-3 py-1.5 rounded-xl border border-gray-200 text-xs focus:outline-none focus:border-[#0B4E3A]"
                    />
                  </div>
                </div>
              </div>

              {/* Lots Table */}
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="bg-[#F7FAF8] text-gray-400 font-bold uppercase tracking-wider border-y border-gray-100">
                    <tr>
                      <th className="py-3 px-3">Mã Lô / Phiếu Nhập</th>
                      <th className="py-3 px-3">Sản phẩm & Vị trí</th>
                      <th className="py-3 px-3">NSX &rarr; HSD (+2 Tháng)</th>
                      <th className="py-3 px-3">Ưu tiên FIFO</th>
                      <th className="py-3 px-3 text-right">Tồn khả dụng</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {filteredLots.map((lot) => (
                      <tr
                        key={lot.detailId}
                        onClick={() => setSelectedLot(lot)}
                        className={`cursor-pointer transition-colors ${
                          selectedLot.detailId === lot.detailId
                            ? 'bg-[#EEF6F2]/75 border-l-4 border-l-[#0B4E3A]'
                            : 'hover:bg-gray-50'
                        }`}
                      >
                        <td className="py-3.5 px-3">
                          <p className="font-bold text-[#0B4E3A]">{lot.detailId}</p>
                          <p className="text-[11px] text-gray-400">{lot.batchCode}</p>
                        </td>
                        <td className="py-3.5 px-3">
                          <p className="font-bold text-gray-900">{lot.productName}</p>
                          <p className="text-[11px] text-gray-500">{lot.location}</p>
                        </td>
                        <td className="py-3.5 px-3">
                          <p className="font-semibold text-gray-700">{lot.mfgDate} &rarr; {lot.expDate}</p>
                          {lot.status === 'EXPIRED' ? (
                            <span className="inline-flex items-center gap-1 text-[10px] font-bold text-rose-600">
                              Quá hạn {Math.abs(lot.daysLeft)} ngày
                            </span>
                          ) : lot.status === 'EXPIRING_SOON' ? (
                            <span className="inline-flex items-center gap-1 text-[10px] font-bold text-amber-600">
                              Còn {lot.daysLeft} ngày (Cận date)
                            </span>
                          ) : (
                            <span className="text-[10px] text-emerald-600 font-medium">
                              Còn {lot.daysLeft} ngày
                            </span>
                          )}
                        </td>
                        <td className="py-3.5 px-3">
                          {lot.status === 'EXPIRED' ? (
                            <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-rose-50 text-rose-700 border border-rose-200">
                              Cấm xuất bán
                            </span>
                          ) : lot.fifoRank === 1 ? (
                            <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-emerald-50 text-[#0B4E3A] border border-emerald-200">
                              FIFO #1 (Xuất trước)
                            </span>
                          ) : (
                            <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-gray-100 text-gray-600">
                              FIFO #{lot.fifoRank}
                            </span>
                          )}
                        </td>
                        <td className="py-3.5 px-3 text-right">
                          <p className="text-sm font-black text-gray-900">{lot.remainingQty} bao</p>
                          <p className="text-[10px] text-gray-400">trên {lot.initialQty} bao gốc</p>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>

            {/* Right Detail Panel */}
            <div className="lg:col-span-4 bg-white rounded-2xl border border-gray-100 shadow-xs p-5 space-y-4">
              <div className="flex items-center justify-between pb-3 border-b border-gray-100">
                <div>
                  <span className="text-[11px] text-gray-400 font-semibold block">Chi tiết lô hàng (`v_lot_balances`)</span>
                  <h3 className="text-lg font-black text-gray-900">{selectedLot.detailId}</h3>
                </div>
                <span className={`px-3 py-1 rounded-full text-[11px] font-bold ${
                  selectedLot.status === 'EXPIRED'
                    ? 'bg-rose-100 text-rose-700'
                    : selectedLot.status === 'EXPIRING_SOON'
                      ? 'bg-amber-100 text-amber-800'
                      : 'bg-emerald-100 text-[#0B4E3A]'
                }`}>
                  {selectedLot.status === 'EXPIRED' ? 'Đã hết hạn' : selectedLot.status === 'EXPIRING_SOON' ? 'Cận hạn dùng' : 'Đạt chuẩn'}
                </span>
              </div>

              <div className="p-4 rounded-2xl bg-[#F7FAF8] border border-gray-100 space-y-2.5 text-xs">
                <div className="flex justify-between">
                  <span className="text-gray-400">Sản phẩm:</span>
                  <span className="font-bold text-gray-900">{selectedLot.productName}</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-gray-400">Nhà cung cấp:</span>
                  <span className="font-semibold text-gray-700">{selectedLot.supplier}</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-gray-400">Vị trí lưu kho:</span>
                  <span className="font-bold text-[#0B4E3A]">{selectedLot.location}</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-gray-400">Giá vốn nhập snapshot:</span>
                  <span className="font-bold text-gray-900">{formatVND(selectedLot.unitCost)}/bao</span>
                </div>
                <div className="flex justify-between pt-2 border-t border-gray-200/70">
                  <span className="text-gray-500 font-semibold">Giá trị tồn lô này:</span>
                  <span className="font-black text-[#0B4E3A] text-sm">
                    {formatVND(selectedLot.remainingQty * selectedLot.unitCost)}
                  </span>
                </div>
              </div>

              {/* Progress bar of remaining stock */}
              <div>
                <div className="flex justify-between text-xs mb-1.5">
                  <span className="font-semibold text-gray-600">Tỷ lệ tiêu thụ lô hàng</span>
                  <span className="font-bold text-[#0B4E3A]">
                    Còn {selectedLot.remainingQty}/{selectedLot.initialQty} bao
                  </span>
                </div>
                <div className="w-full h-2.5 bg-gray-100 rounded-full overflow-hidden">
                  <div
                    className="h-full bg-[#0B4E3A] rounded-full transition-all"
                    style={{ width: `${Math.round((selectedLot.remainingQty / selectedLot.initialQty) * 100)}%` }}
                  />
                </div>
              </div>

              <div className="pt-3 border-t border-gray-100 space-y-2">
                <button
                  onClick={() => triggerToast(`Đã tạo lệnh điều chuyển nội bộ từ lô ${selectedLot.detailId} sang Trại Khu A`)}
                  className="w-full py-2.5 rounded-xl bg-[#0B4E3A] hover:bg-[#18684F] text-white text-xs font-bold shadow-xs transition-colors cursor-pointer"
                >
                  Xuất điều chuyển về Trại Heo (FIFO)
                </button>
                <button
                  onClick={() => triggerToast(`Đã ghi nhận bút toán kiểm kê điều chỉnh (ADJUSTMENT) cho lô ${selectedLot.detailId}`)}
                  className="w-full py-2.5 rounded-xl border border-gray-200 hover:bg-gray-50 text-gray-700 text-xs font-bold transition-colors cursor-pointer"
                >
                  Kiểm kê / Báo hỏng mốc (Adjustment)
                </button>
              </div>
            </div>
          </div>
        </>
      )}

      {/* =====================================================================
          TAB 2: WAREHOUSE INTAKE PAGE (STT 10 - NHẬP LÔ HÀNG TỪ NSX & PHÂN BỔ)
         ===================================================================== */}
      {activeTab === 'INTAKE' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <div className="lg:col-span-8 bg-white rounded-2xl border border-gray-100 shadow-xs p-6">
            <div className="flex items-center justify-between pb-4 border-b border-gray-100 mb-5">
              <div>
                <h2 className="text-base font-bold text-gray-900">
                  Tạo Phiếu Nhập Lô Hàng Từ Nhà Sản Xuất (`import_batches`)
                </h2>
                <p className="text-xs text-gray-500 mt-0.5">
                  Hỗ trợ chia lô thẳng về Kho Nhà (bán hàng) hoặc chuyển thẳng về Kho Trại A / Trại B trong cùng 1 chuyến xe NSX.
                </p>
              </div>
              <span className="px-3 py-1 rounded-full text-xs font-bold bg-[#EEF6F2] text-[#0B4E3A]">
                FR-STF-04
              </span>
            </div>

            <form onSubmit={handleCommitIntake} className="space-y-5">
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                <div>
                  <label className="block text-xs font-bold text-gray-700 mb-1.5">Nhà sản xuất / Nhà cung cấp</label>
                  <select
                    value={intakeForm.supplier}
                    onChange={(e) => setIntakeForm({ ...intakeForm, supplier: e.target.value })}
                    className="w-full px-3.5 py-2.5 rounded-xl border border-gray-200 text-xs font-semibold bg-white focus:outline-none focus:border-[#0B4E3A]"
                  >
                    <option value="C.P. Việt Nam">Công ty C.P. Việt Nam</option>
                    <option value="Cargill">Tập đoàn Cargill</option>
                    <option value="Anco (Masan)">Anco (Masan Nutri-Science)</option>
                    <option value="De Heus">De Heus Việt Nam</option>
                    <option value="Japfa">Japfa Comfeed</option>
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-bold text-gray-700 mb-1.5">Ngày xe về kho (`import_date`)</label>
                  <input
                    type="date"
                    value={intakeForm.importDate}
                    onChange={(e) => setIntakeForm({ ...intakeForm, importDate: e.target.value })}
                    className="w-full px-3.5 py-2.5 rounded-xl border border-gray-200 text-xs font-semibold focus:outline-none focus:border-[#0B4E3A]"
                  />
                </div>

                <div>
                  <label className="block text-xs font-bold text-gray-700 mb-1.5">Ghi chú đợt nhập</label>
                  <input
                    type="text"
                    value={intakeForm.note}
                    onChange={(e) => setIntakeForm({ ...intakeForm, note: e.target.value })}
                    placeholder="Số xe tải NSX, hóa đơn..."
                    className="w-full px-3.5 py-2.5 rounded-xl border border-gray-200 text-xs focus:outline-none focus:border-[#0B4E3A]"
                  />
                </div>
              </div>

              {/* Lines of import_details */}
              <div className="space-y-3">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-bold text-gray-800 uppercase tracking-wider">
                    Chi tiết phân bổ từng dòng hàng (`import_details`)
                  </span>
                  <button
                    type="button"
                    onClick={addIntakeLine}
                    className="px-3 py-1.5 rounded-xl bg-[#EEF6F2] text-[#0B4E3A] hover:bg-emerald-100 text-xs font-bold flex items-center gap-1.5 cursor-pointer"
                  >
                    <Plus size={14} /> Thêm dòng phân bổ
                  </button>
                </div>

                {intakeForm.lines.map((line, idx) => (
                  <div key={idx} className="p-4 rounded-2xl bg-[#F7FAF8] border border-gray-200/80 grid grid-cols-1 sm:grid-cols-5 gap-3 items-end">
                    <div>
                      <label className="block text-[11px] font-bold text-gray-500 mb-1">Mã sản phẩm</label>
                      <select
                        value={line.productCode}
                        onChange={(e) => {
                          const updated = [...intakeForm.lines];
                          updated[idx].productCode = e.target.value;
                          setIntakeForm({ ...intakeForm, lines: updated });
                        }}
                        className="w-full px-3 py-2 rounded-xl border border-gray-200 text-xs font-bold bg-white"
                      >
                        {products.map(p => (
                          <option key={p.code} value={p.code}>{p.code} ({p.weightKg}kg)</option>
                        ))}
                      </select>
                    </div>

                    <div>
                      <label className="block text-[11px] font-bold text-gray-500 mb-1">Nơi hạ hàng (`destination`)</label>
                      <select
                        value={line.destination}
                        onChange={(e) => {
                          const updated = [...intakeForm.lines];
                          updated[idx].destination = e.target.value;
                          setIntakeForm({ ...intakeForm, lines: updated });
                        }}
                        className="w-full px-3 py-2 rounded-xl border border-gray-200 text-xs font-semibold bg-white"
                      >
                        <option value="HOME">Kho Nhà (NULL)</option>
                        <option value="FARM_A">Trại Heo Khu A</option>
                        <option value="FARM_B">Trại Heo Khu B</option>
                      </select>
                    </div>

                    <div>
                      <label className="block text-[11px] font-bold text-gray-500 mb-1">Số lượng (Bao)</label>
                      <input
                        type="number"
                        min="1"
                        value={line.qty}
                        onChange={(e) => {
                          const updated = [...intakeForm.lines];
                          updated[idx].qty = Number(e.target.value);
                          setIntakeForm({ ...intakeForm, lines: updated });
                        }}
                        className="w-full px-3 py-2 rounded-xl border border-gray-200 text-xs font-bold bg-white"
                      />
                    </div>

                    <div>
                      <label className="block text-[11px] font-bold text-gray-500 mb-1">Giá nhập (`unit_cost`)</label>
                      <input
                        type="number"
                        value={line.unitCost}
                        onChange={(e) => {
                          const updated = [...intakeForm.lines];
                          updated[idx].unitCost = Number(e.target.value);
                          setIntakeForm({ ...intakeForm, lines: updated });
                        }}
                        className="w-full px-3 py-2 rounded-xl border border-gray-200 text-xs font-bold bg-white"
                      />
                    </div>

                    <div>
                      <label className="block text-[11px] font-bold text-gray-500 mb-1">Ngày SX (`manufacture_date`)</label>
                      <input
                        type="date"
                        value={line.mfgDate}
                        onChange={(e) => {
                          const updated = [...intakeForm.lines];
                          updated[idx].mfgDate = e.target.value;
                          setIntakeForm({ ...intakeForm, lines: updated });
                        }}
                        className="w-full px-3 py-2 rounded-xl border border-gray-200 text-xs bg-white"
                      />
                    </div>
                  </div>
                ))}
              </div>

              <div className="pt-4 border-t border-gray-100 flex items-center justify-between">
                <div className="text-xs text-gray-500">
                  Tổng số lượng nhập: <strong className="text-gray-900 font-black">{intakeForm.lines.reduce((a, b) => a + Number(b.qty), 0)} bao</strong> ·
                  Tổng tiền: <strong className="text-[#0B4E3A] font-black ml-1">
                    {formatVND(intakeForm.lines.reduce((a, b) => a + Number(b.qty) * Number(b.unitCost), 0))}
                  </strong>
                </div>
                <button
                  type="submit"
                  className="px-6 py-3 rounded-xl bg-[#0B4E3A] hover:bg-[#18684F] text-white text-xs font-bold shadow-md cursor-pointer transition-all"
                >
                  Xác nhận Nhập Kho & Sinh Mã Lô
                </button>
              </div>
            </form>
          </div>

          <div className="lg:col-span-4 bg-white rounded-2xl border border-gray-100 shadow-xs p-5 space-y-4">
            <h3 className="text-sm font-bold text-gray-900">Gợi ý Xuất Kho FIFO Tức Thời</h3>
            <p className="text-xs text-gray-500 leading-relaxed">
              Khi nhân viên xuất bán hoặc cấp cám cho trại, hệ thống bắt buộc lấy từ các lô dưới đây trước để tránh lưu kho quá 2 tháng:
            </p>
            <div className="space-y-2.5">
              {lots.filter(l => l.fifoRank === 1 && l.status !== 'EXPIRED').map(l => (
                <div key={l.detailId} className="p-3.5 rounded-xl bg-[#EEF6F2] border border-[#D9E9DF] text-xs space-y-1">
                  <div className="flex justify-between font-bold text-[#0B4E3A]">
                    <span>{l.productName}</span>
                    <span>Còn {l.remainingQty} bao</span>
                  </div>
                  <div className="flex justify-between text-[11px] text-gray-600">
                    <span>Mã lô: <strong>{l.detailId}</strong></span>
                    <span className="text-amber-700 font-semibold">HSD: {l.expDate}</span>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* =====================================================================
          TAB 3: PRODUCT LIST & MODAL (STT 7 - DANH MỤC SẢN PHẨM CÁM)
         ===================================================================== */}
      {activeTab === 'PRODUCTS' && (
        <div className="bg-white rounded-2xl border border-gray-100 shadow-xs p-5 space-y-5">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="text-base font-bold text-gray-900">Danh Mục Sản Phẩm Cám Chăn Nuôi (`products`)</h2>
              <p className="text-xs text-gray-500">Quản lý quy cách bao (25kg / 40kg), giá nhập tham chiếu, giá bán lẻ và ngưỡng cảnh báo tồn tối thiểu.</p>
            </div>
            <button
              onClick={() => setShowProductModal(true)}
              className="px-4 py-2.5 rounded-xl bg-[#0B4E3A] hover:bg-[#18684F] text-white text-xs font-bold flex items-center gap-2 shadow-xs cursor-pointer"
            >
              <Plus size={16} /> Thêm sản phẩm cám mới
            </button>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-[#F7FAF8] text-gray-500 font-bold uppercase border-y border-gray-100">
                <tr>
                  <th className="py-3 px-3">Mã SKU</th>
                  <th className="py-3 px-3">Tên sản phẩm & Hãng SX</th>
                  <th className="py-3 px-3">Quy cách</th>
                  <th className="py-3 px-3 text-right">Giá vốn tham chiếu</th>
                  <th className="py-3 px-3 text-right">Giá bán niêm yết</th>
                  <th className="py-3 px-3 text-right">Tồn Kho Nhà</th>
                  <th className="py-3 px-3 text-center">Ngưỡng báo động</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {products.map((p) => {
                  const isLow = p.homeStock <= p.minStockAlert;
                  return (
                    <tr key={p.id} className="hover:bg-gray-50 transition-colors">
                      <td className="py-3.5 px-3 font-bold text-[#0B4E3A]">{p.code}</td>
                      <td className="py-3.5 px-3">
                        <p className="font-bold text-gray-900">{p.name}</p>
                        <p className="text-[11px] text-gray-400">{p.supplier} · {p.category}</p>
                      </td>
                      <td className="py-3.5 px-3">
                        <span className="px-2.5 py-1 rounded-lg bg-gray-100 text-gray-700 font-bold">
                          Bao {p.weightKg} kg
                        </span>
                      </td>
                      <td className="py-3.5 px-3 text-right font-semibold text-gray-600">{formatVND(p.importPrice)}</td>
                      <td className="py-3.5 px-3 text-right font-bold text-gray-900">{formatVND(p.salePrice)}</td>
                      <td className="py-3.5 px-3 text-right">
                        <span className={`font-black text-sm ${isLow ? 'text-rose-600' : 'text-[#0B4E3A]'}`}>
                          {p.homeStock} bao
                        </span>
                      </td>
                      <td className="py-3.5 px-3 text-center">
                        {isLow ? (
                          <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-rose-50 text-rose-700 border border-rose-200">
                            Dưới ngưỡng ({p.minStockAlert})
                          </span>
                        ) : (
                          <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-emerald-50 text-emerald-700">
                            An toàn (&ge; {p.minStockAlert})
                          </span>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* =====================================================================
          TAB 4: PRICING TIER PAGE (STT 8 - CÔNG THỨC GIÁ BẬC THANG EQ. 2.9)
         ===================================================================== */}
      {activeTab === 'PRICING' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <div className="lg:col-span-7 space-y-5">
            <div className="bg-white rounded-2xl border border-gray-100 shadow-xs p-5 space-y-4">
              <div className="flex items-center justify-between">
                <div>
                  <h2 className="text-base font-bold text-gray-900">1. Bậc Chiết Khấu Theo Nhóm Khách Hàng (&delta;_tier)</h2>
                  <p className="text-xs text-gray-500">Áp dụng theo hợp đồng đại lý hoặc trại chăn nuôi gia công (Eq. 2.9)</p>
                </div>
                <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-[#EEF6F2] text-[#0B4E3A]">FR-ADM-04</span>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                {customerTiers.map((tier) => (
                  <div
                    key={tier.id}
                    onClick={() => setSimTier(tier)}
                    className={`p-4 rounded-2xl border cursor-pointer transition-all ${
                      simTier.id === tier.id
                        ? 'bg-[#EEF6F2] border-[#0B4E3A] shadow-xs'
                        : 'bg-white border-gray-200 hover:border-gray-300'
                    }`}
                  >
                    <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-[#0B4E3A] text-white">
                      {tier.badge}
                    </span>
                    <h3 className="text-sm font-bold text-gray-900 mt-2">{tier.name}</h3>
                    <p className="text-[11px] text-gray-500 mt-1 leading-relaxed">{tier.desc}</p>
                  </div>
                ))}
              </div>
            </div>

            <div className="bg-white rounded-2xl border border-gray-100 shadow-xs p-5 space-y-4">
              <h2 className="text-base font-bold text-gray-900">2. Bậc Giảm Giá Theo Sản Lượng Mua Sỉ (&Delta;_volume(Q_i))</h2>
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="bg-[#F7FAF8] text-gray-500 font-bold uppercase border-y border-gray-100">
                    <tr>
                      <th className="py-3 px-3">Bậc sản lượng (Bao)</th>
                      <th className="py-3 px-3">Mức giảm trực tiếp / bao</th>
                      <th className="py-3 px-3">Chính sách ưu đãi kèm theo</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {volumeTiers.map((v, i) => (
                      <tr key={i} className={simQty >= v.minBags && simQty <= v.maxBags ? 'bg-[#EEF6F2]/70 font-bold' : ''}>
                        <td className="py-3 px-3 text-[#0B4E3A]">Từ {v.minBags} &rarr; {v.maxBags === 9999 ? 'trở lên' : `${v.maxBags} bao`}</td>
                        <td className="py-3 px-3 text-emerald-700 font-bold">-{formatVND(v.deltaPerBag)}/bao</td>
                        <td className="py-3 px-3 text-gray-600">{v.note}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>

          {/* Interactive Simulator for Eq 2.9 */}
          <div className="lg:col-span-5 bg-white rounded-2xl border border-gray-100 shadow-xs p-6 space-y-4">
            <div className="pb-3 border-b border-gray-100">
              <span className="text-[11px] font-bold text-[#0B4E3A] uppercase tracking-wider">Bộ mô phỏng giá Eq. 2.9</span>
              <h3 className="text-lg font-black text-gray-900 mt-0.5">Tính Giá Bán Ròng Tự Động</h3>
            </div>

            <div className="space-y-3 text-xs">
              <div>
                <label className="block font-bold text-gray-700 mb-1">Chọn mặt hàng cám</label>
                <select
                  value={simProduct.code}
                  onChange={(e) => setSimProduct(products.find(p => p.code === e.target.value) || products[0])}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-gray-200 font-bold bg-white"
                >
                  {products.map(p => (
                    <option key={p.code} value={p.code}>{p.code} - {p.name} (Gốc: {formatVND(p.salePrice)})</option>
                  ))}
                </select>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Hạng khách hàng</label>
                  <select
                    value={simTier.id}
                    onChange={(e) => setSimTier(customerTiers.find(t => t.id === e.target.value) || customerTiers[0])}
                    className="w-full px-3 py-2.5 rounded-xl border border-gray-200 font-semibold bg-white"
                  >
                    {customerTiers.map(t => (
                      <option key={t.id} value={t.id}>{t.name} (-{t.discountPercent}%)</option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block font-bold text-gray-700 mb-1">Số lượng đặt (Bao)</label>
                  <input
                    type="number"
                    min="1"
                    value={simQty}
                    onChange={(e) => setSimQty(Math.max(1, Number(e.target.value)))}
                    className="w-full px-3.5 py-2.5 rounded-xl border border-gray-200 font-black text-[#0B4E3A]"
                  />
                </div>
              </div>
            </div>

            <div className="p-4 rounded-2xl bg-[#0B4E3A] text-white space-y-2.5 text-xs">
              <div className="flex justify-between text-emerald-200">
                <span>Giá niêm yết gốc (P_base):</span>
                <span className="font-bold">{formatVND(simProduct.salePrice)}/bao</span>
              </div>
              <div className="flex justify-between text-emerald-200">
                <span>Chiết khấu hạng khách ({simTier.discountPercent}%):</span>
                <span>-{formatVND(simProduct.salePrice * (simTier.discountPercent / 100))}/bao</span>
              </div>
              <div className="flex justify-between text-emerald-200">
                <span>Giảm theo sản lượng ({simQty} bao):</span>
                <span>-{formatVND(activeVolRule.deltaPerBag)}/bao</span>
              </div>
              <div className="pt-2 border-t border-white/15 flex justify-between items-baseline">
                <span className="font-bold">Đơn giá chụp sau giảm:</span>
                <span className="text-lg font-black text-emerald-300">{formatVND(finalUnitPrice)}/bao</span>
              </div>
              <div className="pt-2 border-t border-white/15 flex justify-between items-baseline">
                <span className="font-bold">Tổng thành tiền (P_net):</span>
                <span className="text-2xl font-black text-white">{formatVND(totalNetPrice)}</span>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Modal Thêm Sản Phẩm Cám (STT 7) */}
      {showProductModal && (
        <div className="fixed inset-0 z-50 bg-black/40 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl border border-gray-100 shadow-2xl max-w-md w-full p-6 space-y-4">
            <div className="flex items-center justify-between pb-3 border-b border-gray-100">
              <h3 className="text-base font-bold text-gray-900">Thêm Sản Phẩm Cám Mới</h3>
              <button onClick={() => setShowProductModal(false)} className="text-gray-400 hover:text-gray-600">
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleCreateProduct} className="space-y-3.5 text-xs">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Mã sản phẩm (SKU)</label>
                  <input
                    type="text"
                    required
                    placeholder="VD: CP-552"
                    value={newProd.code}
                    onChange={(e) => setNewProd({ ...newProd, code: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl border border-gray-200 font-bold"
                  />
                </div>
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Quy cách đóng bao (Kg)</label>
                  <select
                    value={newProd.weightKg}
                    onChange={(e) => setNewProd({ ...newProd, weightKg: Number(e.target.value) })}
                    className="w-full px-3 py-2 rounded-xl border border-gray-200 font-bold bg-white"
                  >
                    <option value={25}>Bao 25 kg</option>
                    <option value={40}>Bao 40 kg</option>
                    <option value={20}>Bao 20 kg</option>
                  </select>
                </div>
              </div>
              <div>
                <label className="block font-bold text-gray-700 mb-1">Tên thương mại sản phẩm</label>
                <input
                  type="text"
                  required
                  placeholder="Cám hỗn hợp heo thịt..."
                  value={newProd.name}
                  onChange={(e) => setNewProd({ ...newProd, name: e.target.value })}
                  className="w-full px-3 py-2 rounded-xl border border-gray-200"
                />
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Giá vốn nhập (VNĐ)</label>
                  <input
                    type="number"
                    value={newProd.importPrice}
                    onChange={(e) => setNewProd({ ...newProd, importPrice: Number(e.target.value) })}
                    className="w-full px-3 py-2 rounded-xl border border-gray-200 font-bold"
                  />
                </div>
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Giá bán lẻ (VNĐ)</label>
                  <input
                    type="number"
                    value={newProd.salePrice}
                    onChange={(e) => setNewProd({ ...newProd, salePrice: Number(e.target.value) })}
                    className="w-full px-3 py-2 rounded-xl border border-gray-200 font-bold text-[#0B4E3A]"
                  />
                </div>
              </div>
              <div className="pt-2 flex gap-2">
                <button type="button" onClick={() => setShowProductModal(false)} className="flex-1 py-2.5 rounded-xl border border-gray-200 font-bold text-gray-600">
                  Hủy
                </button>
                <button type="submit" className="flex-1 py-2.5 rounded-xl bg-[#0B4E3A] text-white font-bold">
                  Lưu sản phẩm
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default InventoryAndProductPage;

