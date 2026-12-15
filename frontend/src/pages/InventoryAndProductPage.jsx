import React, { useState, useEffect, useCallback } from 'react';
import {
  Boxes,
  PackagePlus,
  Tag,
  Calculator,
  Search,
  Plus,
  ArrowUpRight,
  CheckCircle2,
  X
} from 'lucide-react';
import AnimatedIcon from '../components/common/AnimatedIcon';
import { apiFetch, getCurrentUser } from '../services/api';

const customerTiers = [
  { id: 'RETAIL', name: 'Hộ chăn nuôi lẻ', discountPercent: 0, badge: 'Giá niêm yết', desc: 'Mua lẻ từng đợt, trả tiền mặt hoặc ghi nợ ngắn hạn trong tháng' },
  { id: 'FARM_PARTNER', name: 'Trại vệ tinh / Gia công', discountPercent: 3.5, badge: 'Giảm 3,5%', desc: 'Đồng hành trọn lứa nuôi 4 tháng, tất toán khi xuất heo' },
  { id: 'WHOLESALE_VIP', name: 'Đại lý cấp 1 (Thân thiết)', discountPercent: 6.0, badge: 'Giảm 6,0%', desc: 'Đại lý nhập đều đặn trên 300 bao mỗi tháng' },
];

const volumeTiers = [
  { minBags: 1, maxBags: 19, deltaPerBag: 0, note: 'Tính đúng theo giá nhóm khách hàng' },
  { minBags: 20, maxBags: 49, deltaPerBag: 10000, note: 'Giảm thêm 10.000đ mỗi bao' },
  { minBags: 50, maxBags: 99, deltaPerBag: 18000, note: 'Giảm 18.000đ/bao + hỗ trợ công bốc xếp' },
  { minBags: 100, maxBags: 9999, deltaPerBag: 25000, note: 'Giảm 25.000đ/bao + xe tải giao miễn phí tận trại' },
];

const formatVND = (val) => new Intl.NumberFormat('vi-VN').format(Math.round(Number(val) || 0)) + 'đ';

const InventoryAndProductPage = () => {
  const user = getCurrentUser();
  const canManage = ['ADMIN', 'SENIOR_STAFF'].includes(user?.roleCode);

  const [activeTab, setActiveTab] = useState('INVENTORY');
  const [products, setProducts] = useState([]);
  const [lots, setLots] = useState([]);
  const [suppliers, setSuppliers] = useState([]);
  const [farms, setFarms] = useState([]);
  const [selectedLotId, setSelectedLotId] = useState(null);
  const [locationFilter, setLocationFilter] = useState('ALL');
  const [lotStatusFilter, setLotStatusFilter] = useState('ALL');
  const [searchQuery, setSearchQuery] = useState('');
  const [showProductModal, setShowProductModal] = useState(false);
  const [showTransferModal, setShowTransferModal] = useState(false);
  const [transferForm, setTransferForm] = useState({ farmId: '', qty: 20 });
  const [toast, setToast] = useState('');

  const [simProductCode, setSimProductCode] = useState('');
  const [simTier, setSimTier] = useState(customerTiers[1]);
  const [simQty, setSimQty] = useState(35);

  const todayStr = new Date().toISOString().slice(0, 10);
  const [intakeForm, setIntakeForm] = useState({
    supplierId: '',
    importDate: todayStr,
    note: 'Nhập bổ sung cám từ nhà máy',
    lines: []
  });

  const [newProd, setNewProd] = useState({
    code: '',
    name: '',
    weightKg: 25,
    importPrice: 400000,
    salePrice: 465000,
    minStockAlert: 100
  });

  const triggerToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(''), 3200);
  };

  const loadOverview = useCallback(async () => {
    try {
      const [data, farmData] = await Promise.all([
        apiFetch('/inventory/overview'),
        apiFetch('/farm/overview').catch(() => ({ farms: [] }))
      ]);
      const mappedProducts = (data.products || []).map((p) => ({
        id: p.productId ?? p.product_id,
        code: p.productCode ?? p.product_code,
        name: p.productName ?? p.product_name,
        category: p.categoryName ?? p.category_name,
        supplier: p.supplierName ?? p.supplier_name,
        unit: p.unit || 'bao',
        weightKg: Number(p.unitWeightKg ?? p.unit_weight_kg ?? 25),
        importPrice: Number(p.importPrice ?? p.import_price ?? 0),
        salePrice: Number(p.salePrice ?? p.sale_price ?? 0),
        minStockAlert: Number(p.minStockAlert ?? p.min_stock_alert ?? 50),
        homeStock: Number(p.homeStock ?? p.home_stock ?? 0),
        farmStock: Number(p.farmStock ?? p.farm_stock ?? 0)
      }));

      // Compute FIFO rank per product+location
      const rankCounters = {};
      const mappedLots = (data.lots || []).map((l) => {
        const productId = l.productId ?? l.product_id;
        const destFarmId = l.destinationFarmId ?? l.destination_farm_id;
        const detailId = l.detailId ?? l.detail_id;
        const batchId = l.batchId ?? l.batch_id;
        const daysLeft = Number(l.daysLeft ?? l.days_left ?? 30);
        const status = daysLeft < 0 ? 'EXPIRED' : daysLeft <= 30 ? 'EXPIRING_SOON' : 'GOOD';
        const key = `${productId}_${destFarmId || 0}`;
        rankCounters[key] = (rankCounters[key] || 0) + 1;
        return {
          rawId: detailId,
          detailId: `LOT-${String(detailId).padStart(4, '0')}`,
          batchCode: `NK-${String(batchId).padStart(4, '0')}`,
          productId,
          productCode: l.productCode ?? l.product_code,
          productName: `${l.productName ?? l.product_name} (${Number(l.unitWeightKg ?? l.unit_weight_kg ?? 25)}kg)`,
          supplier: l.supplierName ?? l.supplier_name,
          location: (l.locationName ?? l.location_name) || 'Kho Cửa hàng',
          isHome: !destFarmId,
          mfgDate: (l.manufactureDate ?? l.manufacture_date) || '',
          expDate: (l.expiryDate ?? l.expiry_date) || '',
          daysLeft,
          initialQty: Number(l.initialQty ?? l.initial_qty ?? 0),
          remainingQty: Number(l.qtyRemaining ?? l.qty_remaining ?? 0),
          unitCost: Number(l.unitCost ?? l.unit_cost ?? 0),
          fifoRank: rankCounters[key],
          status
        };
      });

      const farmList = (farmData.farms || []).map((f) => ({
        farm_id: f.farmId ?? f.farm_id,
        farmId: f.farmId ?? f.farm_id,
        farm_name: f.farmName ?? f.farm_name,
        farmName: f.farmName ?? f.farm_name
      }));

      setProducts(mappedProducts);
      setLots(mappedLots);
      setSuppliers(data.suppliers || []);
      setFarms(farmList);

      if (mappedLots.length > 0) {
        setSelectedLotId((prev) => (prev && mappedLots.some((m) => m.rawId === prev) ? prev : mappedLots[0].rawId));
      }
      if (mappedProducts.length > 0) {
        const firstSupplierId = (data.suppliers?.[0]?.supplierId ?? data.suppliers?.[0]?.supplier_id) || '';
        setSimProductCode((prev) => prev || mappedProducts[0].code);
        setIntakeForm((prev) => (prev.lines.length > 0 ? prev : {
          ...prev,
          supplierId: String(firstSupplierId),
          lines: [{
            productId: mappedProducts[0].id,
            qty: 50,
            unitCost: mappedProducts[0].importPrice,
            farmId: '',
            mfgDate: todayStr
          }]
        }));
      }
      if (farmList.length > 0) {
        setTransferForm((prev) => ({
          ...prev,
          farmId: prev.farmId || String(farmList[0].farm_id)
        }));
      }
    } catch (err) {
      triggerToast(err.message || 'Không tải được dữ liệu kho.');
    }
  }, [todayStr]);

  useEffect(() => {
    loadOverview();
  }, [loadOverview]);

  const selectedLot = lots.find((l) => l.rawId === selectedLotId) || lots[0] || null;
  const simProduct = products.find((p) => p.code === simProductCode) || products[0] || {
    code: '', name: '', salePrice: 0, importPrice: 0
  };

  const filteredLots = lots.filter((l) => {
    const matchLoc = locationFilter === 'ALL' ||
      (locationFilter === 'HOME' && l.isHome) ||
      (locationFilter === 'FARM' && !l.isHome);
    const matchStatus = lotStatusFilter === 'ALL' || l.status === lotStatusFilter;
    const q = searchQuery.toLowerCase();
    const matchSearch = l.productName.toLowerCase().includes(q) ||
      l.detailId.toLowerCase().includes(q) ||
      l.batchCode.toLowerCase().includes(q);
    return matchLoc && matchStatus && matchSearch;
  });

  const activeVolRule = volumeTiers.find((v) => simQty >= v.minBags && simQty <= v.maxBags) || volumeTiers[0];
  const discountedBase = simProduct.salePrice * (1 - simTier.discountPercent / 100);
  const finalUnitPrice = Math.max(simProduct.importPrice, discountedBase - activeVolRule.deltaPerBag);
  const totalNetPrice = simQty * finalUnitPrice;

  const totalHomeBags = products.reduce((s, p) => s + p.homeStock, 0);
  const totalHomeValue = products.reduce((s, p) => s + p.homeStock * p.importPrice, 0);
  const totalFarmBags = products.reduce((s, p) => s + p.farmStock, 0);
  const expiringLots = lots.filter((l) => l.status === 'EXPIRING_SOON');
  const expiringBags = expiringLots.reduce((s, l) => s + l.remainingQty, 0);
  const lowProducts = products.filter((p) => p.homeStock <= p.minStockAlert);

  const addIntakeLine = () => {
    if (!products.length) return;
    const p = products[0];
    setIntakeForm({
      ...intakeForm,
      lines: [...intakeForm.lines, { productId: p.id, qty: 50, unitCost: p.importPrice, farmId: '', mfgDate: todayStr }]
    });
  };

  const handleCommitIntake = async (e) => {
    e.preventDefault();
    try {
      const res = await apiFetch('/inventory/intake', {
        method: 'POST',
        body: JSON.stringify({
          supplierId: intakeForm.supplierId ? Number(intakeForm.supplierId) : null,
          importDate: intakeForm.importDate,
          note: intakeForm.note,
          lines: intakeForm.lines.map((l) => ({
            productId: Number(l.productId),
            qty: Number(l.qty),
            unitCost: Number(l.unitCost),
            farmId: l.farmId ? Number(l.farmId) : null,
            mfgDate: l.mfgDate
          }))
        })
      });
      triggerToast(res.message || 'Đã nhập kho thành công!');
      await loadOverview();
      setActiveTab('INVENTORY');
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const handleCreateProduct = async (e) => {
    e.preventDefault();
    try {
      const res = await apiFetch('/inventory/products', {
        method: 'POST',
        body: JSON.stringify(newProd)
      });
      setShowProductModal(false);
      setNewProd({ code: '', name: '', weightKg: 25, importPrice: 400000, salePrice: 465000, minStockAlert: 100 });
      triggerToast(res.message || 'Đã thêm mặt hàng thành công!');
      await loadOverview();
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const handleTransfer = async (e) => {
    e.preventDefault();
    if (!selectedLot) return;
    try {
      const res = await apiFetch('/inventory/transfer', {
        method: 'POST',
        body: JSON.stringify({
          productId: selectedLot.productId,
          farmId: Number(transferForm.farmId),
          qty: Number(transferForm.qty)
        })
      });
      setShowTransferModal(false);
      triggerToast(res.message || 'Đã chuyển cám về trại thành công!');
      await loadOverview();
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

      {/* Top Navigation Pill Bar */}
      <div className="card-friendly p-2 flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap items-center gap-1.5">
          <button
            onClick={() => setActiveTab('INVENTORY')}
            className={`px-4 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
              activeTab === 'INVENTORY'
                ? 'bg-[#0B4E3A] text-white shadow-sm'
                : 'text-gray-600 hover:bg-[#EEF6F2] hover:text-[#0B4E3A]'
            }`}
          >
            <Boxes size={16} />
            <span>Tồn kho &amp; Hạn sử dụng</span>
            {expiringLots.length > 0 && (
              <span className={`px-2 py-0.5 rounded-full text-[10px] font-extrabold ${
                activeTab === 'INVENTORY' ? 'bg-amber-400 text-gray-900' : 'bg-amber-100 text-amber-800'
              }`}>
                {expiringLots.length} lô cận hạn
              </span>
            )}
          </button>

          {canManage && (
            <button
              onClick={() => setActiveTab('INTAKE')}
              className={`px-4 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
                activeTab === 'INTAKE'
                  ? 'bg-[#0B4E3A] text-white shadow-sm'
                  : 'text-gray-600 hover:bg-[#EEF6F2] hover:text-[#0B4E3A]'
              }`}
            >
              <PackagePlus size={16} />
              <span>Nhập hàng từ nhà máy</span>
            </button>
          )}

          <button
            onClick={() => setActiveTab('PRODUCTS')}
            className={`px-4 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
              activeTab === 'PRODUCTS'
                ? 'bg-[#0B4E3A] text-white shadow-sm'
                : 'text-gray-600 hover:bg-[#EEF6F2] hover:text-[#0B4E3A]'
            }`}
          >
            <Tag size={16} />
            <span>Danh mục cám</span>
          </button>

          <button
            onClick={() => setActiveTab('PRICING')}
            className={`px-4 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
              activeTab === 'PRICING'
                ? 'bg-[#0B4E3A] text-white shadow-sm'
                : 'text-gray-600 hover:bg-[#EEF6F2] hover:text-[#0B4E3A]'
            }`}
          >
            <Calculator size={16} />
            <span>Bảng giá &amp; Ưu đãi mua sỉ</span>
          </button>
        </div>
      </div>

      {/* TAB 1: INVENTORY */}
      {activeTab === 'INVENTORY' && (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="bg-gradient-to-br from-[#0B4E3A] to-[#136B4E] text-white rounded-3xl p-5 shadow-soft flex items-center justify-between">
              <div>
                <p className="text-xs text-emerald-100 font-bold">Tồn tại Kho Cửa hàng</p>
                <p className="heading-friendly text-[28px] font-extrabold tracking-tight mt-1">{totalHomeBags.toLocaleString('vi-VN')} bao</p>
                <span className="text-[11px] text-emerald-200 flex items-center gap-1 mt-1">
                  <ArrowUpRight size={13} /> Trị giá vốn: {formatVND(totalHomeValue)}
                </span>
              </div>
              <div className="w-12 h-12 rounded-2xl bg-white/15 flex items-center justify-center">
                <AnimatedIcon name="package" size={28} />
              </div>
            </div>

            <div className="card-friendly p-5 flex items-center justify-between">
              <div>
                <p className="text-xs text-gray-500 font-bold">Tồn tại Kho Trại Heo</p>
                <p className="heading-friendly text-[28px] font-extrabold text-gray-900 tracking-tight mt-1">{totalFarmBags.toLocaleString('vi-VN')} bao</p>
                <span className="text-[11px] text-gray-500 mt-1 block">
                  Phân bổ cho {farms.length} khu trại đang nuôi
                </span>
              </div>
              <div className="w-12 h-12 rounded-2xl bg-pink-50 flex items-center justify-center">
                <AnimatedIcon name="pig" size={28} />
              </div>
            </div>

            <div className="card-friendly p-5 border-amber-200 flex items-center justify-between">
              <div>
                <p className="text-xs text-amber-700 font-bold">Sắp hết hạn (dưới 30 ngày)</p>
                <p className="heading-friendly text-[28px] font-extrabold text-amber-600 tracking-tight mt-1">{expiringBags} bao</p>
                <span className="text-[11px] text-amber-700 font-semibold mt-1 block">
                  {expiringLots.length} lô cần ưu tiên xuất bán trước
                </span>
              </div>
              <div className="w-12 h-12 rounded-2xl bg-amber-50 flex items-center justify-center">
                <AnimatedIcon name="clock" size={28} />
              </div>
            </div>

            <div className="card-friendly p-5 border-rose-200 flex items-center justify-between">
              <div>
                <p className="text-xs text-rose-700 font-bold">Sắp hết hàng tại cửa hàng</p>
                <p className="heading-friendly text-[28px] font-extrabold text-rose-600 tracking-tight mt-1">{lowProducts.length} mã cám</p>
                <span className="text-[11px] text-rose-600 font-semibold mt-1 block truncate max-w-[160px]">
                  {lowProducts.length > 0 ? lowProducts.map((p) => p.code).join(', ') : 'Tồn kho đang ở mức an toàn'}
                </span>
              </div>
              <div className="w-12 h-12 rounded-2xl bg-rose-50 flex items-center justify-center">
                <AnimatedIcon name="warning" size={28} />
              </div>
            </div>
          </div>

          <div className="bg-[#EAF7EF] border-2 border-[#CDE7D7] rounded-3xl px-5 py-3.5 flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-3">
              <AnimatedIcon name="sparkles" size={24} />
              <p className="text-xs text-gray-700 leading-relaxed">
                <strong className="text-[#0B4E3A]">Tự động nhắc hạn sử dụng (2 tháng kể từ ngày sản xuất):</strong> Khi tạo đơn bán hoặc xuất cám cho trại, hệ thống luôn gợi ý lấy lô nhập trước để cám luôn thơm mới.
              </p>
            </div>
            {canManage && (
              <button
                onClick={() => setActiveTab('INTAKE')}
                className="text-xs font-extrabold text-[#15803D] hover:underline shrink-0 cursor-pointer"
              >
                + Nhập chuyến hàng mới
              </button>
            )}
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
            <div className="lg:col-span-8 card-friendly p-5">
              <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
                <div className="flex items-center gap-1.5 bg-[#F4FAF6] p-1 rounded-2xl border border-[#DFEDE4]">
                  {[
                    { id: 'ALL', label: 'Tất cả kho' },
                    { id: 'HOME', label: 'Kho Cửa hàng' },
                    { id: 'FARM', label: 'Kho Trại Heo' }
                  ].map((tab) => (
                    <button
                      key={tab.id}
                      onClick={() => setLocationFilter(tab.id)}
                      className={`px-3 py-1.5 rounded-xl text-xs font-bold transition-all cursor-pointer ${
                        locationFilter === tab.id
                          ? 'bg-[#0B4E3A] text-white shadow-sm'
                          : 'text-gray-600 hover:text-gray-900'
                      }`}
                    >
                      {tab.label}
                    </button>
                  ))}
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  <select
                    value={lotStatusFilter}
                    onChange={(e) => setLotStatusFilter(e.target.value)}
                    className="px-3 py-1.5 rounded-xl border-2 border-gray-200 text-xs font-bold text-gray-700 bg-white focus:outline-none focus:border-[#22C55E]"
                  >
                    <option value="ALL">Mọi hạn sử dụng</option>
                    <option value="EXPIRING_SOON">Sắp hết hạn (dưới 30 ngày)</option>
                    <option value="EXPIRED">Đã quá hạn (tạm khóa)</option>
                    <option value="GOOD">Còn hạn dài</option>
                  </select>

                  <div className="relative w-48">
                    <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" />
                    <input
                      type="text"
                      placeholder="Tìm mã lô, tên cám..."
                      value={searchQuery}
                      onChange={(e) => setSearchQuery(e.target.value)}
                      className="w-full pl-8 pr-3 py-1.5 rounded-xl border-2 border-gray-200 text-xs focus:outline-none focus:border-[#22C55E]"
                    />
                  </div>
                </div>
              </div>

              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="bg-[#F6FBF8] text-gray-400 font-extrabold uppercase tracking-wider border-y border-gray-100">
                    <tr>
                      <th className="py-3 px-3">Mã lô / Đợt nhập</th>
                      <th className="py-3 px-3">Mặt hàng &amp; Kho lưu</th>
                      <th className="py-3 px-3">Ngày SX – Hạn dùng</th>
                      <th className="py-3 px-3">Thứ tự xuất</th>
                      <th className="py-3 px-3 text-right">Còn tồn</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {filteredLots.map((lot) => (
                      <tr
                        key={lot.rawId}
                        onClick={() => setSelectedLotId(lot.rawId)}
                        className={`cursor-pointer transition-colors ${
                          selectedLot?.rawId === lot.rawId
                            ? 'bg-[#EEF8F2] border-l-4 border-l-[#16A34A]'
                            : 'hover:bg-[#F8FCFA]'
                        }`}
                      >
                        <td className="py-3.5 px-3">
                          <p className="font-extrabold text-[#0B4E3A]">{lot.detailId}</p>
                          <p className="text-[11px] text-gray-400">{lot.batchCode}</p>
                        </td>
                        <td className="py-3.5 px-3">
                          <p className="font-bold text-gray-900">{lot.productName}</p>
                          <p className="text-[11px] text-gray-500">{lot.location}</p>
                        </td>
                        <td className="py-3.5 px-3">
                          <p className="font-semibold text-gray-700">{lot.mfgDate} – {lot.expDate}</p>
                          {lot.status === 'EXPIRED' ? (
                            <span className="text-[10px] font-bold text-rose-600">
                              Quá hạn {Math.abs(lot.daysLeft)} ngày
                            </span>
                          ) : lot.status === 'EXPIRING_SOON' ? (
                            <span className="text-[10px] font-bold text-amber-600">
                              Còn {lot.daysLeft} ngày
                            </span>
                          ) : (
                            <span className="text-[10px] text-emerald-600 font-semibold">
                              Còn {lot.daysLeft} ngày
                            </span>
                          )}
                        </td>
                        <td className="py-3.5 px-3">
                          {lot.status === 'EXPIRED' ? (
                            <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-rose-50 text-rose-700 border border-rose-200">
                              Ngưng xuất bán
                            </span>
                          ) : lot.fifoRank === 1 ? (
                            <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-emerald-50 text-[#15803D] border border-emerald-200">
                              Ưu tiên xuất #1
                            </span>
                          ) : (
                            <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-gray-100 text-gray-600">
                              Xuất sau (#{lot.fifoRank})
                            </span>
                          )}
                        </td>
                        <td className="py-3.5 px-3 text-right">
                          <p className="text-sm font-extrabold text-gray-900">{lot.remainingQty} bao</p>
                          <p className="text-[10px] text-gray-400">nhập {lot.initialQty} bao</p>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>

            {/* Right Detail Panel */}
            <div className="lg:col-span-4 card-friendly p-5 space-y-4">
              {!selectedLot ? (
                <p className="text-xs text-gray-400 text-center py-8">Chọn một lô hàng để xem chi tiết.</p>
              ) : (
                <>
                  <div className="flex items-center justify-between pb-3 border-b border-gray-100">
                    <div>
                      <span className="text-[11px] text-emerald-700 font-bold block">Thông tin lô cám</span>
                      <h3 className="heading-friendly text-xl font-extrabold text-gray-900">{selectedLot.detailId}</h3>
                    </div>
                    <span className={`px-3 py-1 rounded-full text-[11px] font-bold ${
                      selectedLot.status === 'EXPIRED'
                        ? 'bg-rose-100 text-rose-700'
                        : selectedLot.status === 'EXPIRING_SOON'
                          ? 'bg-amber-100 text-amber-800'
                          : 'bg-emerald-100 text-[#0B4E3A]'
                    }`}>
                      {selectedLot.status === 'EXPIRED' ? 'Đã quá hạn' : selectedLot.status === 'EXPIRING_SOON' ? 'Cận hạn dùng' : 'Chất lượng tốt'}
                    </span>
                  </div>

                  <div className="p-4 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4] space-y-2.5 text-xs">
                    <div className="flex justify-between">
                      <span className="text-gray-500">Mặt hàng:</span>
                      <span className="font-bold text-gray-900 text-right">{selectedLot.productName}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-gray-500">Hãng sản xuất:</span>
                      <span className="font-semibold text-gray-700">{selectedLot.supplier}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-gray-500">Đang để tại:</span>
                      <span className="font-bold text-[#0B4E3A]">{selectedLot.location}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-gray-500">Giá nhập vào:</span>
                      <span className="font-bold text-gray-900">{formatVND(selectedLot.unitCost)}/bao</span>
                    </div>
                    <div className="flex justify-between pt-2 border-t border-gray-200/70">
                      <span className="text-gray-600 font-bold">Giá trị tồn lô này:</span>
                      <span className="font-extrabold text-[#0B4E3A] text-sm">
                        {formatVND(selectedLot.remainingQty * selectedLot.unitCost)}
                      </span>
                    </div>
                  </div>

                  <div>
                    <div className="flex justify-between text-xs mb-1.5">
                      <span className="font-semibold text-gray-600">Số bao còn lại trong lô</span>
                      <span className="font-bold text-[#15803D]">
                        {selectedLot.remainingQty}/{selectedLot.initialQty} bao
                      </span>
                    </div>
                    <div className="w-full h-3 bg-gray-100 rounded-full overflow-hidden">
                      <div
                        className="h-full bg-[#22C55E] rounded-full transition-all"
                        style={{ width: `${selectedLot.initialQty > 0 ? Math.min(100, Math.round((selectedLot.remainingQty / selectedLot.initialQty) * 100)) : 0}%` }}
                      />
                    </div>
                  </div>

                  {canManage && selectedLot.isHome && (
                    <div className="pt-3 border-t border-gray-100 space-y-2.5">
                      <button
                        onClick={() => setShowTransferModal(true)}
                        className="btn-duo-leaf w-full py-2.5 text-xs"
                      >
                        Chuyển cám về Trại Heo
                      </button>
                    </div>
                  )}
                </>
              )}
            </div>
          </div>
        </>
      )}

      {/* TAB 2: WAREHOUSE INTAKE */}
      {activeTab === 'INTAKE' && canManage && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <div className="lg:col-span-8 card-friendly p-6">
            <div className="pb-4 border-b border-gray-100 mb-5">
              <h2 className="heading-friendly text-lg font-extrabold text-gray-900">
                Lập phiếu nhập cám từ nhà máy
              </h2>
              <p className="text-xs text-gray-500 mt-0.5">
                Có thể chia hàng trên cùng một chuyến xe về Kho Cửa hàng hoặc hạ thẳng xuống Kho Trại.
              </p>
            </div>

            <form onSubmit={handleCommitIntake} className="space-y-5">
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                <div>
                  <label className="block text-xs font-bold text-gray-700 mb-1.5">Hãng cám cung cấp</label>
                  <select
                    value={intakeForm.supplierId}
                    onChange={(e) => setIntakeForm({ ...intakeForm, supplierId: e.target.value })}
                    className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 text-xs font-semibold bg-white focus:outline-none focus:border-[#22C55E]"
                  >
                    {suppliers.map((s) => (
                      <option key={s.supplier_id} value={s.supplier_id}>{s.supplier_name}</option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-bold text-gray-700 mb-1.5">Ngày xe về kho</label>
                  <input
                    type="date"
                    value={intakeForm.importDate}
                    onChange={(e) => setIntakeForm({ ...intakeForm, importDate: e.target.value })}
                    className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 text-xs font-semibold focus:outline-none focus:border-[#22C55E]"
                  />
                </div>

                <div>
                  <label className="block text-xs font-bold text-gray-700 mb-1.5">Ghi chú chuyến xe</label>
                  <input
                    type="text"
                    value={intakeForm.note}
                    onChange={(e) => setIntakeForm({ ...intakeForm, note: e.target.value })}
                    placeholder="Biển số xe hãng, số hóa đơn..."
                    className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 text-xs focus:outline-none focus:border-[#22C55E]"
                  />
                </div>
              </div>

              <div className="space-y-3">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-extrabold text-gray-800 uppercase tracking-wider">
                    Danh sách mặt hàng &amp; nơi hạ hàng
                  </span>
                  <button
                    type="button"
                    onClick={addIntakeLine}
                    className="btn-duo-soft px-3 py-1.5 text-xs"
                  >
                    <Plus size={14} /> Thêm dòng hàng
                  </button>
                </div>

                {intakeForm.lines.map((line, idx) => (
                  <div key={idx} className="p-4 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4] grid grid-cols-1 sm:grid-cols-5 gap-3 items-end">
                    <div>
                      <label className="block text-[11px] font-bold text-gray-500 mb-1">Mã cám</label>
                      <select
                        value={line.productId}
                        onChange={(e) => {
                          const p = products.find((x) => x.id === Number(e.target.value));
                          const updated = [...intakeForm.lines];
                          updated[idx].productId = Number(e.target.value);
                          if (p) updated[idx].unitCost = p.importPrice;
                          setIntakeForm({ ...intakeForm, lines: updated });
                        }}
                        className="w-full px-3 py-2 rounded-xl border border-gray-200 text-xs font-bold bg-white"
                      >
                        {products.map((p) => (
                          <option key={p.id} value={p.id}>{p.code} ({p.weightKg}kg)</option>
                        ))}
                      </select>
                    </div>

                    <div>
                      <label className="block text-[11px] font-bold text-gray-500 mb-1">Hạ hàng tại kho</label>
                      <select
                        value={line.farmId}
                        onChange={(e) => {
                          const updated = [...intakeForm.lines];
                          updated[idx].farmId = e.target.value;
                          setIntakeForm({ ...intakeForm, lines: updated });
                        }}
                        className="w-full px-3 py-2 rounded-xl border border-gray-200 text-xs font-semibold bg-white"
                      >
                        <option value="">Kho Cửa hàng</option>
                        {farms.map((f) => (
                          <option key={f.farm_id} value={f.farm_id}>{f.farm_name}</option>
                        ))}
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
                      <label className="block text-[11px] font-bold text-gray-500 mb-1">Giá nhập (đ/bao)</label>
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
                      <label className="block text-[11px] font-bold text-gray-500 mb-1">Ngày sản xuất</label>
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

              <div className="pt-4 border-t border-gray-100 flex flex-wrap items-center justify-between gap-3">
                <div className="text-xs text-gray-600">
                  Tổng nhập: <strong className="text-gray-900 font-extrabold">{intakeForm.lines.reduce((a, b) => a + Number(b.qty), 0)} bao</strong> ·
                  Thành tiền: <strong className="text-[#0B4E3A] font-extrabold ml-1">
                    {formatVND(intakeForm.lines.reduce((a, b) => a + Number(b.qty) * Number(b.unitCost), 0))}
                  </strong>
                </div>
                <button type="submit" className="btn-duo-leaf px-6 py-3 text-xs">
                  Xác nhận nhập kho
                </button>
              </div>
            </form>
          </div>

          <div className="lg:col-span-4 card-friendly p-5 space-y-4">
            <div className="flex items-center gap-2">
              <AnimatedIcon name="clock" size={24} />
              <h3 className="heading-friendly text-base font-extrabold text-gray-900">Các lô cần ưu tiên xuất trước</h3>
            </div>
            <p className="text-xs text-gray-500 leading-relaxed">
              Nhắc anh em kho xuất hết các lô cũ dưới đây trước khi khui lô hàng mới nhập:
            </p>
            <div className="space-y-2.5">
              {lots.filter((l) => l.fifoRank === 1 && l.status !== 'EXPIRED').map((l) => (
                <div key={l.rawId} className="p-3.5 rounded-2xl bg-[#EEF8F2] border border-[#CDE7D7] text-xs space-y-1">
                  <div className="flex justify-between font-bold text-[#0B4E3A]">
                    <span>{l.productName}</span>
                    <span>Còn {l.remainingQty} bao</span>
                  </div>
                  <div className="flex justify-between text-[11px] text-gray-600">
                    <span>Mã lô: <strong>{l.detailId}</strong></span>
                    <span className="text-amber-700 font-bold">HSD: {l.expDate}</span>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* TAB 3: PRODUCT LIST */}
      {activeTab === 'PRODUCTS' && (
        <div className="card-friendly p-5 space-y-5">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="heading-friendly text-lg font-extrabold text-gray-900">Danh mục mặt hàng cám chăn nuôi</h2>
              <p className="text-xs text-gray-500">Quản lý quy cách bao (25kg / 40kg), giá nhập, giá bán lẻ và mức báo động sắp hết hàng.</p>
            </div>
            {canManage && (
              <button onClick={() => setShowProductModal(true)} className="btn-duo-leaf px-4 py-2.5 text-xs">
                <Plus size={16} strokeWidth={2.5} /> Thêm mặt hàng mới
              </button>
            )}
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-[#F6FBF8] text-gray-500 font-extrabold uppercase border-y border-gray-100">
                <tr>
                  <th className="py-3 px-3">Mã cám</th>
                  <th className="py-3 px-3">Tên thương mại &amp; Hãng</th>
                  <th className="py-3 px-3">Quy cách</th>
                  <th className="py-3 px-3 text-right">Giá nhập</th>
                  <th className="py-3 px-3 text-right">Giá bán lẻ</th>
                  <th className="py-3 px-3 text-right">Tồn cửa hàng</th>
                  <th className="py-3 px-3 text-center">Mức an toàn</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {products.map((p) => {
                  const isLow = p.homeStock <= p.minStockAlert;
                  return (
                    <tr key={p.id} className="hover:bg-[#F8FCFA] transition-colors">
                      <td className="py-3.5 px-3 font-extrabold text-[#0B4E3A]">{p.code}</td>
                      <td className="py-3.5 px-3">
                        <p className="font-bold text-gray-900">{p.name}</p>
                        <p className="text-[11px] text-gray-400">{p.supplier} · {p.category}</p>
                      </td>
                      <td className="py-3.5 px-3">
                        <span className="px-2.5 py-1 rounded-xl bg-gray-100 text-gray-700 font-bold">
                          Bao {p.weightKg} kg
                        </span>
                      </td>
                      <td className="py-3.5 px-3 text-right font-semibold text-gray-600">{formatVND(p.importPrice)}</td>
                      <td className="py-3.5 px-3 text-right font-bold text-gray-900">{formatVND(p.salePrice)}</td>
                      <td className="py-3.5 px-3 text-right">
                        <span className={`font-extrabold text-sm ${isLow ? 'text-rose-600' : 'text-[#0B4E3A]'}`}>
                          {p.homeStock} bao
                        </span>
                      </td>
                      <td className="py-3.5 px-3 text-center">
                        {isLow ? (
                          <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-rose-50 text-rose-700 border border-rose-200">
                            Cần nhập thêm (&lt; {p.minStockAlert})
                          </span>
                        ) : (
                          <span className="px-2.5 py-1 rounded-full text-[10px] font-bold bg-emerald-50 text-[#15803D]">
                            Đủ hàng (&ge; {p.minStockAlert})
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

      {/* TAB 4: PRICING TIER */}
      {activeTab === 'PRICING' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <div className="lg:col-span-7 space-y-5">
            <div className="card-friendly p-5 space-y-4">
              <div>
                <h2 className="heading-friendly text-lg font-extrabold text-gray-900">1. Mức chiết khấu theo nhóm khách hàng</h2>
                <p className="text-xs text-gray-500">Tự động giảm trực tiếp trên giá bán lẻ khi lên đơn cho đại lý hoặc trại liên kết</p>
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                {customerTiers.map((tier) => (
                  <div
                    key={tier.id}
                    onClick={() => setSimTier(tier)}
                    className={`p-4 rounded-2xl border-2 cursor-pointer transition-all ${
                      simTier.id === tier.id
                        ? 'bg-[#EEF8F2] border-[#16A34A] shadow-sm'
                        : 'bg-white border-gray-200 hover:border-emerald-300'
                    }`}
                  >
                    <span className="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-[#0B4E3A] text-white">
                      {tier.badge}
                    </span>
                    <h3 className="text-sm font-extrabold text-gray-900 mt-2">{tier.name}</h3>
                    <p className="text-[11px] text-gray-500 mt-1 leading-relaxed">{tier.desc}</p>
                  </div>
                ))}
              </div>
            </div>

            <div className="card-friendly p-5 space-y-4">
              <h2 className="heading-friendly text-lg font-extrabold text-gray-900">2. Ưu đãi thêm khi lấy số lượng lớn</h2>
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="bg-[#F6FBF8] text-gray-500 font-extrabold uppercase border-y border-gray-100">
                    <tr>
                      <th className="py-3 px-3">Số lượng mua (Bao)</th>
                      <th className="py-3 px-3">Giảm thêm mỗi bao</th>
                      <th className="py-3 px-3">Quyền lợi đi kèm</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {volumeTiers.map((v, i) => (
                      <tr key={i} className={simQty >= v.minBags && simQty <= v.maxBags ? 'bg-[#EEF8F2] font-bold' : ''}>
                        <td className="py-3 px-3 text-[#0B4E3A]">Từ {v.minBags} – {v.maxBags === 9999 ? 'trở lên' : `${v.maxBags} bao`}</td>
                        <td className="py-3 px-3 text-[#15803D] font-extrabold">-{formatVND(v.deltaPerBag)}/bao</td>
                        <td className="py-3 px-3 text-gray-600">{v.note}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>

          <div className="lg:col-span-5 card-friendly p-6 space-y-4">
            <div className="pb-3 border-b border-gray-100 flex items-center gap-2.5">
              <AnimatedIcon name="coin" size={28} />
              <div>
                <span className="text-[11px] font-bold text-emerald-700 block">Công cụ báo giá nhanh</span>
                <h3 className="heading-friendly text-lg font-extrabold text-gray-900 leading-tight">Tính thử giá bán cho khách</h3>
              </div>
            </div>

            <div className="space-y-3 text-xs">
              <div>
                <label className="block font-bold text-gray-700 mb-1">Chọn mặt hàng cám</label>
                <select
                  value={simProduct.code}
                  onChange={(e) => setSimProductCode(e.target.value)}
                  className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 font-bold bg-white"
                >
                  {products.map((p) => (
                    <option key={p.code} value={p.code}>{p.code} · {p.name} ({formatVND(p.salePrice)})</option>
                  ))}
                </select>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Nhóm khách hàng</label>
                  <select
                    value={simTier.id}
                    onChange={(e) => setSimTier(customerTiers.find((t) => t.id === e.target.value) || customerTiers[0])}
                    className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 font-semibold bg-white"
                  >
                    {customerTiers.map((t) => (
                      <option key={t.id} value={t.id}>{t.name} (-{t.discountPercent}%)</option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block font-bold text-gray-700 mb-1">Số bao khách lấy</label>
                  <input
                    type="number"
                    min="1"
                    value={simQty}
                    onChange={(e) => setSimQty(Math.max(1, Number(e.target.value)))}
                    className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 font-extrabold text-[#0B4E3A]"
                  />
                </div>
              </div>
            </div>

            <div className="p-5 rounded-3xl bg-gradient-to-br from-[#0B4E3A] to-[#136B4E] text-white space-y-2.5 text-xs shadow-soft">
              <div className="flex justify-between text-emerald-100">
                <span>Giá bán lẻ niêm yết:</span>
                <span className="font-bold">{formatVND(simProduct.salePrice)}/bao</span>
              </div>
              <div className="flex justify-between text-emerald-100">
                <span>Ưu đãi nhóm khách ({simTier.discountPercent}%):</span>
                <span>-{formatVND(simProduct.salePrice * (simTier.discountPercent / 100))}/bao</span>
              </div>
              <div className="flex justify-between text-emerald-100">
                <span>Giảm thêm theo số bao ({simQty} bao):</span>
                <span>-{formatVND(activeVolRule.deltaPerBag)}/bao</span>
              </div>
              <div className="pt-2 border-t border-white/15 flex justify-between items-baseline">
                <span className="font-bold">Đơn giá thực tính:</span>
                <span className="heading-friendly text-lg font-extrabold text-emerald-300">{formatVND(finalUnitPrice)}/bao</span>
              </div>
              <div className="pt-2 border-t border-white/15 flex justify-between items-baseline">
                <span className="font-bold">Tổng thanh toán:</span>
                <span className="heading-friendly text-2xl font-extrabold text-white">{formatVND(totalNetPrice)}</span>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Modal Chuyển cám về Trại */}
      {showTransferModal && selectedLot && (
        <div className="fixed inset-0 z-50 bg-black/40 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl border-2 border-[#D7EAE0] shadow-2xl max-w-md w-full p-6 space-y-4 animate-pop">
            <div className="flex items-center justify-between pb-3 border-b border-gray-100">
              <h3 className="heading-friendly text-lg font-extrabold text-gray-900">Chuyển cám từ cửa hàng về Trại</h3>
              <button onClick={() => setShowTransferModal(false)} className="text-gray-400 hover:text-gray-600 cursor-pointer">
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleTransfer} className="space-y-4 text-xs">
              <div className="p-3.5 rounded-2xl bg-[#EEF8F2] text-[#0B4E3A] border border-[#CDE7D7]">
                Mặt hàng: <strong>{selectedLot.productName}</strong>
              </div>
              <div>
                <label className="block font-bold text-gray-700 mb-1">Chuyển đến khu trại</label>
                <select
                  value={transferForm.farmId}
                  onChange={(e) => setTransferForm({ ...transferForm, farmId: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 font-bold bg-white"
                >
                  {farms.map((f) => (
                    <option key={f.farm_id} value={f.farm_id}>{f.farm_name}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block font-bold text-gray-700 mb-1">Số bao cần chuyển</label>
                <input
                  type="number"
                  min="1"
                  required
                  value={transferForm.qty}
                  onChange={(e) => setTransferForm({ ...transferForm, qty: Number(e.target.value) })}
                  className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 font-extrabold text-[#0B4E3A]"
                />
              </div>
              <div className="flex gap-2 pt-2">
                <button type="button" onClick={() => setShowTransferModal(false)} className="flex-1 py-2.5 rounded-xl border border-gray-200 font-bold text-gray-600 cursor-pointer">
                  Hủy
                </button>
                <button type="submit" className="btn-duo-leaf flex-1 py-2.5 text-xs">
                  Xác nhận chuyển kho
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Thêm Sản Phẩm Cám */}
      {showProductModal && (
        <div className="fixed inset-0 z-50 bg-black/40 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl border-2 border-[#D7EAE0] shadow-2xl max-w-md w-full p-6 space-y-4 animate-pop">
            <div className="flex items-center justify-between pb-3 border-b border-gray-100">
              <h3 className="heading-friendly text-lg font-extrabold text-gray-900">Thêm mặt hàng cám mới</h3>
              <button onClick={() => setShowProductModal(false)} className="text-gray-400 hover:text-gray-600 cursor-pointer">
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleCreateProduct} className="space-y-3.5 text-xs">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Mã cám</label>
                  <input
                    type="text"
                    required
                    placeholder="VD: CP-552"
                    value={newProd.code}
                    onChange={(e) => setNewProd({ ...newProd, code: e.target.value })}
                    className="w-full px-3 py-2.5 rounded-xl border-2 border-gray-200 font-bold"
                  />
                </div>
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Quy cách đóng bao</label>
                  <select
                    value={newProd.weightKg}
                    onChange={(e) => setNewProd({ ...newProd, weightKg: Number(e.target.value) })}
                    className="w-full px-3 py-2.5 rounded-xl border-2 border-gray-200 font-bold bg-white"
                  >
                    <option value={25}>Bao 25 kg</option>
                    <option value={40}>Bao 40 kg</option>
                    <option value={20}>Bao 20 kg</option>
                  </select>
                </div>
              </div>
              <div>
                <label className="block font-bold text-gray-700 mb-1">Tên thương mại mặt hàng</label>
                <input
                  type="text"
                  required
                  placeholder="Cám hỗn hợp heo thịt..."
                  value={newProd.name}
                  onChange={(e) => setNewProd({ ...newProd, name: e.target.value })}
                  className="w-full px-3 py-2.5 rounded-xl border-2 border-gray-200"
                />
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Giá nhập (VNĐ)</label>
                  <input
                    type="number"
                    value={newProd.importPrice}
                    onChange={(e) => setNewProd({ ...newProd, importPrice: Number(e.target.value) })}
                    className="w-full px-3 py-2.5 rounded-xl border-2 border-gray-200 font-bold"
                  />
                </div>
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Giá bán lẻ (VNĐ)</label>
                  <input
                    type="number"
                    value={newProd.salePrice}
                    onChange={(e) => setNewProd({ ...newProd, salePrice: Number(e.target.value) })}
                    className="w-full px-3 py-2.5 rounded-xl border-2 border-gray-200 font-bold text-[#0B4E3A]"
                  />
                </div>
              </div>
              <div className="pt-2 flex gap-2">
                <button type="button" onClick={() => setShowProductModal(false)} className="flex-1 py-2.5 rounded-xl border border-gray-200 font-bold text-gray-600 cursor-pointer">
                  Hủy
                </button>
                <button type="submit" className="btn-duo-leaf flex-1 py-2.5 text-xs">
                  Lưu mặt hàng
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
