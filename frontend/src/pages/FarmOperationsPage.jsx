import React, { useState, useEffect, useCallback } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  Layers,
  TrendingUp,
  Smartphone,
  ShieldAlert,
  CheckCircle2,
  Scale,
  Utensils,
  HeartPulse
} from 'lucide-react';
import AnimatedIcon from '../components/common/AnimatedIcon';
import { apiFetch, getCurrentUser } from '../services/api';

const formatVND = (val) => new Intl.NumberFormat('vi-VN').format(Math.round(Number(val) || 0)) + 'đ';

const FarmOperationsPage = () => {
  const user = getCurrentUser();
  const isAdmin = user?.roleCode === 'ADMIN';
  const canFieldOps = ['ADMIN', 'FARM_STAFF'].includes(user?.roleCode);

  const [searchParams, setSearchParams] = useSearchParams();
  const initialTab = searchParams.get('tab') || 'BATCHES';
  const [activeTab, setActiveTab] = useState(initialTab);

  useEffect(() => {
    const t = searchParams.get('tab');
    if (t) setActiveTab(t);
  }, [searchParams]);

  const switchTab = (tab) => {
    setActiveTab(tab);
    setSearchParams({ tab });
  };

  const [allocations, setAllocations] = useState([]);
  const [selectedAllocId, setSelectedAllocId] = useState(null);
  const [alerts, setAlerts] = useState([]);
  const [selectedAlertId, setSelectedAlertId] = useState(null);
  const [feedLogs, setFeedLogs] = useState([]);
  const [products, setProducts] = useState([]);
  const [mobileMode, setMobileMode] = useState('FEED_LOG');
  const [toast, setToast] = useState('');

  const [harvestForm, setHarvestForm] = useState({
    allocationId: '',
    soldQty: 10,
    totalWeightKg: 1050,
    pricePerKg: 68000,
    buyer: 'Thương lái Hoàng Phúc · Đà Nẵng'
  });

  const [feedLogForm, setFeedLogForm] = useState({
    allocationId: '',
    productId: '',
    bags: 4
  });

  const [healthForm, setHealthForm] = useState({
    allocationId: '',
    deadQty: 0,
    sickQty: 2,
    symptoms: 'Heo ăn ít buổi sáng, cần bác sĩ thú y kiểm tra'
  });

  const [resolveNote, setResolveNote] = useState('Phun sát trùng chuồng, tiêm kháng viêm 3 ngày và pha điện giải');
  const [resolveCost, setResolveCost] = useState(1500000);

  const triggerToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(''), 3500);
  };

  const loadData = useCallback(async () => {
    try {
      const [farmData, invData] = await Promise.all([
        apiFetch('/farm/overview'),
        apiFetch('/inventory/overview').catch(() => ({ products: [] }))
      ]);

      const mappedAllocs = (farmData.allocations || []).map((a) => {
        const bags = Number(a.total_feed_bags || 0);
        return {
          rawId: a.allocation_id,
          allocationCode: `PBA-${String(a.allocation_id).padStart(3, '0')}`,
          batchCode: a.batch_code,
          farmName: a.farm_name,
          penName: a.pen_name,
          source: a.source || 'Trại giống',
          importDate: a.import_date || '',
          expectedExportDate: a.expected_export_date || '-',
          daysRaised: Math.max(1, Number(a.days_raised || 1)),
          initialQty: Number(a.initial_qty || 1),
          deadQty: Number(a.dead_qty || 0),
          soldQty: Number(a.sold_qty || 0),
          currentQty: Number(a.current_qty || 0),
          totalFeedBags: bags,
          totalFeedKg: bags * 25,
          seedCost: Number(a.seed_cost || 0),
          feedCost: Number(a.feed_cost || 0),
          medicineCost: Number(a.medicine_cost || 0),
          revenue: Number(a.revenue || 0),
          status: a.status
        };
      });

      const mappedAlerts = (farmData.healthReports || []).map((h) => ({
        rawId: h.health_id,
        healthCode: `SK-${String(h.health_id).padStart(2, '0')}`,
        allocationId: h.allocation_id,
        penName: `${h.farm_name} · ${h.pen_name}`,
        reportDate: h.report_date || '',
        sickQty: Number(h.sick_qty || 0),
        symptoms: h.symptoms || '',
        reportedBy: h.reported_by_name || 'Nhân viên trại',
        status: h.status,
        resolvedBy: h.resolved_by_name || '',
        resolvedAt: h.resolved_at || '',
        treatmentNote: h.treatment_note || '',
        treatmentCost: Number(h.treatment_cost || 0)
      }));

      setAllocations(mappedAllocs);
      setAlerts(mappedAlerts);
      setFeedLogs(farmData.feedLogs || []);
      const prods = invData.products || [];
      setProducts(prods);

      const raising = mappedAllocs.filter((a) => a.status === 'RAISING');
      if (mappedAllocs.length > 0) {
        setSelectedAllocId((prev) => (prev && mappedAllocs.some((x) => x.rawId === prev) ? prev : mappedAllocs[0].rawId));
      }
      if (mappedAlerts.length > 0) {
        setSelectedAlertId((prev) => (prev && mappedAlerts.some((x) => x.rawId === prev) ? prev : mappedAlerts[0].rawId));
      }
      if (raising.length > 0) {
        setHarvestForm((prev) => (prev.allocationId ? prev : {
          ...prev,
          allocationId: String(raising[0].rawId),
          soldQty: Math.min(10, raising[0].currentQty)
        }));
        setFeedLogForm((prev) => ({
          ...prev,
          allocationId: prev.allocationId || String(raising[0].rawId),
          productId: prev.productId || String(prods[0]?.product_id || '')
        }));
        setHealthForm((prev) => ({
          ...prev,
          allocationId: prev.allocationId || String(raising[0].rawId)
        }));
      }
    } catch (err) {
      triggerToast(err.message || 'Không tải được dữ liệu vận hành trại.');
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const selectedAlloc = allocations.find((a) => a.rawId === selectedAllocId) || allocations[0] || null;
  const selectedAlert = alerts.find((a) => a.rawId === selectedAlertId) || alerts[0] || null;
  const unresolvedCount = alerts.filter((a) => a.status === 'NEEDS_RESOLUTION').length;

  const calcMetrics = (a) => {
    if (!a) return { mortalityPct: '0.0', totalCost: 0 };
    const mortalityPct = ((a.deadQty / Math.max(1, a.initialQty)) * 100).toFixed(1);
    const totalCost = a.seedCost + a.feedCost + a.medicineCost;
    return { mortalityPct, totalCost };
  };

  const selectedStats = calcMetrics(selectedAlloc);
  const harvestAlloc = allocations.find((a) => String(a.rawId) === String(harvestForm.allocationId)) || allocations[0];
  const harvestCost = harvestAlloc ? harvestAlloc.seedCost + harvestAlloc.feedCost + harvestAlloc.medicineCost : 0;

  const handleHarvestSubmit = async (e) => {
    e.preventDefault();
    try {
      const res = await apiFetch('/farm/harvest', {
        method: 'POST',
        body: JSON.stringify({
          allocationId: Number(harvestForm.allocationId),
          soldQty: Number(harvestForm.soldQty),
          totalWeightKg: Number(harvestForm.totalWeightKg),
          pricePerKg: Number(harvestForm.pricePerKg),
          buyer: harvestForm.buyer
        })
      });
      triggerToast(res.message || 'Đã chốt xuất chuồng thành công!');
      await loadData();
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const handleWorkerFeedSubmit = async (e) => {
    e.preventDefault();
    try {
      const res = await apiFetch('/farm/feed-logs', {
        method: 'POST',
        body: JSON.stringify({
          allocationId: Number(feedLogForm.allocationId),
          productId: Number(feedLogForm.productId),
          bags: Number(feedLogForm.bags)
        })
      });
      triggerToast(res.message || 'Đã lưu cữ cho ăn!');
      await loadData();
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const handleWorkerHealthSubmit = async (e) => {
    e.preventDefault();
    try {
      const res = await apiFetch('/farm/health-reports', {
        method: 'POST',
        body: JSON.stringify({
          allocationId: Number(healthForm.allocationId),
          sickQty: Number(healthForm.sickQty),
          deadQty: Number(healthForm.deadQty),
          symptoms: healthForm.symptoms
        })
      });
      triggerToast(res.message || 'Đã gửi báo cáo sức khỏe về chủ trại!');
      await loadData();
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const handleResolveQuarantine = async (e) => {
    e.preventDefault();
    if (!selectedAlert) return;
    try {
      const res = await apiFetch(`/farm/health-reports/${selectedAlert.rawId}/resolve`, {
        method: 'POST',
        body: JSON.stringify({
          treatmentNote: resolveNote,
          treatmentCost: Number(resolveCost)
        })
      });
      triggerToast(res.message || 'Đã lưu phác đồ điều trị!');
      await loadData();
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
            onClick={() => switchTab('BATCHES')}
            className={`px-3.5 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
              activeTab === 'BATCHES' ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:bg-[#EEF6F2]'
            }`}
          >
            <Layers size={15} />
            <span>Đàn heo theo chuồng</span>
          </button>

          {isAdmin && (
            <button
              onClick={() => switchTab('INTAKE_HARVEST')}
              className={`px-3.5 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
                activeTab === 'INTAKE_HARVEST' ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:bg-[#EEF6F2]'
              }`}
            >
              <Scale size={15} />
              <span>Cân xuất bán thương phẩm</span>
            </button>
          )}

          <button
            onClick={() => switchTab('METRICS')}
            className={`px-3.5 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
              activeTab === 'METRICS' ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:bg-[#EEF6F2]'
            }`}
          >
            <TrendingUp size={15} />
            <span>Chi phí &amp; Hiệu quả lứa nuôi</span>
          </button>

          {canFieldOps && (
            <button
              onClick={() => switchTab('WORKER_MOBILE')}
              className={`px-3.5 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
                activeTab === 'WORKER_MOBILE' ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:bg-[#EEF6F2]'
              }`}
            >
              <Smartphone size={15} />
              <span>Ghi nhanh tại chuồng</span>
            </button>
          )}

          <button
            onClick={() => switchTab('QUARANTINE')}
            className={`px-3.5 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
              activeTab === 'QUARANTINE' ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:bg-[#EEF6F2]'
            }`}
          >
            <ShieldAlert size={15} />
            <span>Sức khỏe &amp; Điều trị</span>
            {unresolvedCount > 0 && (
              <span className="px-2 py-0.5 rounded-full text-[10px] font-extrabold bg-rose-500 text-white">
                {unresolvedCount} cần khám
              </span>
            )}
          </button>
        </div>
      </div>

      {/* TAB 1: PIG BATCH LIST */}
      {activeTab === 'BATCHES' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <div className="lg:col-span-7 card-friendly p-5 space-y-4">
            <div>
              <h2 className="heading-friendly text-lg font-extrabold text-gray-900">
                Danh sách các lứa heo đang nuôi &amp; đã xuất
              </h2>
              <p className="text-xs text-gray-500">
                Theo dõi số lượng thực tế, hao hụt và tổng chi phí đầu tư từng ô chuồng.
              </p>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="bg-[#F6FBF8] text-gray-400 font-extrabold uppercase border-y border-gray-100">
                  <tr>
                    <th className="py-3 px-3">Ô chuồng / Lứa nuôi</th>
                    <th className="py-3 px-3">Ngày bắt – Dự kiến xuất</th>
                    <th className="py-3 px-3 text-center">Số lượng heo</th>
                    <th className="py-3 px-3 text-right">Cám đã ăn / Tổng vốn</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {allocations.map((a) => {
                    const m = calcMetrics(a);
                    return (
                      <tr
                        key={a.rawId}
                        onClick={() => setSelectedAllocId(a.rawId)}
                        className={`cursor-pointer transition-colors ${
                          selectedAlloc?.rawId === a.rawId
                            ? 'bg-[#EEF8F2] border-l-4 border-l-[#16A34A]'
                            : 'hover:bg-[#F8FCFA]'
                        }`}
                      >
                        <td className="py-3.5 px-3">
                          <p className="font-extrabold text-[#0B4E3A]">{a.penName}</p>
                          <p className="text-[11px] text-gray-500">{a.batchCode} · {a.farmName}</p>
                        </td>
                        <td className="py-3.5 px-3">
                          <p className="font-semibold text-gray-800">{a.importDate} – {a.expectedExportDate}</p>
                          <span className="text-[10px] text-emerald-700 font-bold">Ngày nuôi thứ {a.daysRaised}</span>
                        </td>
                        <td className="py-3.5 px-3 text-center">
                          <span className="font-extrabold text-sm text-gray-900">
                            {a.status === 'CLOSED' ? `Đã bán ${a.soldQty} con` : `${a.currentQty}/${a.initialQty} con`}
                          </span>
                          <span className="block text-[10px] text-rose-600">Hao hụt: {a.deadQty} con ({m.mortalityPct}%)</span>
                        </td>
                        <td className="py-3.5 px-3 text-right">
                          <p className="font-extrabold text-[#0B4E3A]">{a.totalFeedBags} bao cám</p>
                          <p className="text-[10px] text-gray-500">{formatVND(m.totalCost)}</p>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </div>

          {/* Right: Detail */}
          <div className="lg:col-span-5 card-friendly p-5 space-y-4">
            {!selectedAlloc ? (
              <p className="text-xs text-gray-400 text-center py-8">Chưa có lứa heo nào.</p>
            ) : (
              <>
                <div className="flex items-center justify-between pb-3 border-b border-gray-100">
                  <div className="flex items-center gap-2.5">
                    <AnimatedIcon name="pig" size={28} />
                    <div>
                      <span className="text-[11px] text-emerald-700 font-bold block">Sổ theo dõi lứa nuôi</span>
                      <h3 className="heading-friendly text-xl font-extrabold text-gray-900">{selectedAlloc.penName}</h3>
                    </div>
                  </div>
                  <span className={`px-3 py-1 rounded-full text-xs font-bold ${
                    selectedAlloc.status === 'RAISING' ? 'bg-emerald-100 text-[#0B4E3A]' : 'bg-gray-200 text-gray-700'
                  }`}>
                    {selectedAlloc.status === 'RAISING' ? 'Đang nuôi' : 'Đã xuất chuồng'}
                  </span>
                </div>

                <div className="grid grid-cols-3 gap-2.5">
                  <div className="p-3 rounded-2xl bg-[#EEF8F2] border border-[#CDE7D7] text-center">
                    <span className="text-[10px] font-bold text-gray-500 block">Đang nuôi</span>
                    <span className="heading-friendly text-xl font-extrabold text-[#0B4E3A]">{selectedAlloc.currentQty}</span>
                    <span className="text-[10px] text-emerald-700 block">con trong ô</span>
                  </div>
                  <div className="p-3 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4] text-center">
                    <span className="text-[10px] font-bold text-gray-500 block">Cám đã ăn</span>
                    <span className="heading-friendly text-xl font-extrabold text-gray-900">{selectedAlloc.totalFeedBags}</span>
                    <span className="text-[10px] text-gray-500 block">bao ({selectedAlloc.totalFeedKg} kg)</span>
                  </div>
                  <div className="p-3 rounded-2xl bg-rose-50/60 border border-rose-200 text-center">
                    <span className="text-[10px] font-bold text-rose-700 block">Hao hụt</span>
                    <span className="heading-friendly text-xl font-extrabold text-rose-600">{selectedStats.mortalityPct}%</span>
                    <span className="text-[10px] text-rose-600 block">{selectedAlloc.deadQty}/{selectedAlloc.initialQty} con</span>
                  </div>
                </div>

                <div className="p-4 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4] space-y-2 text-xs">
                  <div className="flex justify-between">
                    <span className="text-gray-500">Nguồn bắt giống:</span>
                    <span className="font-bold text-gray-800">{selectedAlloc.source}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-gray-500">Tiền con giống phân bổ:</span>
                    <span className="font-bold text-gray-900">{formatVND(selectedAlloc.seedCost)}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-gray-500">Tiền cám + thuốc thú y:</span>
                    <span className="font-bold text-gray-900">{formatVND(selectedAlloc.feedCost + selectedAlloc.medicineCost)}</span>
                  </div>
                  <div className="flex justify-between pt-2 border-t border-gray-200">
                    <span className="font-bold text-gray-700">Tổng vốn đã đầu tư:</span>
                    <span className="font-extrabold text-[#0B4E3A] text-sm">{formatVND(selectedStats.totalCost)}</span>
                  </div>
                  {selectedAlloc.revenue > 0 && (
                    <div className="flex justify-between">
                      <span className="font-bold text-emerald-700">Doanh thu đã bán:</span>
                      <span className="font-extrabold text-[#15803D]">{formatVND(selectedAlloc.revenue)}</span>
                    </div>
                  )}
                </div>

                <div className="grid grid-cols-2 gap-2 pt-1">
                  {canFieldOps && (
                    <button onClick={() => switchTab('WORKER_MOBILE')} className="btn-duo-soft py-2.5 text-xs">
                      + Ghi nhận cho ăn
                    </button>
                  )}
                  {isAdmin && (
                    <button onClick={() => switchTab('INTAKE_HARVEST')} className="btn-duo-leaf py-2.5 text-xs">
                      Cân xuất bán đàn này
                    </button>
                  )}
                </div>
              </>
            )}
          </div>
        </div>
      )}

      {/* TAB 2: HARVEST (ADMIN) */}
      {activeTab === 'INTAKE_HARVEST' && isAdmin && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <div className="lg:col-span-7 card-friendly p-6 space-y-4">
            <div className="pb-3 border-b border-gray-100">
              <h2 className="heading-friendly text-lg font-extrabold text-gray-900">
                Phiếu cân heo xuất chuồng &amp; tính lãi ròng
              </h2>
              <p className="text-xs text-gray-500">
                Nhập số con và tổng số ký cân thực tế để hệ thống cập nhật tồn đàn và doanh thu lứa nuôi.
              </p>
            </div>

            <form onSubmit={handleHarvestSubmit} className="space-y-4 text-xs">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Chọn ô chuồng xuất bán</label>
                  <select
                    value={harvestForm.allocationId}
                    onChange={(e) => {
                      const found = allocations.find((x) => String(x.rawId) === e.target.value);
                      setHarvestForm({ ...harvestForm, allocationId: e.target.value, soldQty: found ? Math.min(10, found.currentQty) : 1 });
                    }}
                    className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 font-bold bg-white"
                  >
                    {allocations.filter((a) => a.status === 'RAISING').map((a) => (
                      <option key={a.rawId} value={a.rawId}>
                        {a.penName} · {a.farmName} (Còn {a.currentQty} con)
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block font-bold text-gray-700 mb-1">Số con xuất bán</label>
                  <input
                    type="number"
                    min="1"
                    required
                    value={harvestForm.soldQty}
                    onChange={(e) => setHarvestForm({ ...harvestForm, soldQty: Number(e.target.value) })}
                    className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 font-extrabold text-gray-900"
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Tổng số ký cân được (Kg)</label>
                  <input
                    type="number"
                    min="1"
                    required
                    value={harvestForm.totalWeightKg}
                    onChange={(e) => setHarvestForm({ ...harvestForm, totalWeightKg: Number(e.target.value) })}
                    className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 font-extrabold text-[#0B4E3A]"
                  />
                </div>

                <div>
                  <label className="block font-bold text-gray-700 mb-1">Giá heo hơi tại trại (VNĐ/kg)</label>
                  <input
                    type="number"
                    min="1000"
                    required
                    value={harvestForm.pricePerKg}
                    onChange={(e) => setHarvestForm({ ...harvestForm, pricePerKg: Number(e.target.value) })}
                    className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 font-extrabold text-[#15803D]"
                  />
                </div>
              </div>

              <div>
                <label className="block font-bold text-gray-700 mb-1">Thương lái / Đơn vị thu mua</label>
                <input
                  type="text"
                  required
                  value={harvestForm.buyer}
                  onChange={(e) => setHarvestForm({ ...harvestForm, buyer: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200"
                />
              </div>

              <button type="submit" className="btn-duo-leaf w-full py-3.5 text-xs">
                Xác nhận xuất chuồng &amp; lưu doanh thu
              </button>
            </form>
          </div>

          <div className="lg:col-span-5 bg-gradient-to-br from-[#0B4E3A] to-[#136B4E] text-white rounded-3xl p-6 space-y-4 shadow-soft">
            <div className="flex items-center justify-between">
              <span className="text-xs font-bold text-emerald-200">Ước tính phiếu xuất bán</span>
              <AnimatedIcon name="trophy" size={30} />
            </div>
            <h3 className="heading-friendly text-2xl font-extrabold">{harvestAlloc?.penName || 'Chưa chọn ô'} ({harvestForm.soldQty} con)</h3>
            <div className="space-y-2.5 text-xs border-y border-white/15 py-4">
              <div className="flex justify-between">
                <span className="text-emerald-100">Biểu cân bình quân:</span>
                <span className="font-bold">{(harvestForm.totalWeightKg / Math.max(1, harvestForm.soldQty)).toFixed(1)} kg/con</span>
              </div>
              <div className="flex justify-between">
                <span className="text-emerald-100">Tổng tiền bán đợt này:</span>
                <span className="font-bold">{formatVND(harvestForm.totalWeightKg * harvestForm.pricePerKg)}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-emerald-100">Tổng vốn đầu tư cả ô:</span>
                <span>{formatVND(harvestCost)}</span>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* TAB 3: METRICS */}
      {activeTab === 'METRICS' && (
        <div className="card-friendly p-5 space-y-4">
          <h2 className="heading-friendly text-lg font-extrabold text-gray-900">
            So sánh chi phí &amp; tỷ lệ hao hụt giữa các ô chuồng
          </h2>
          <div className="space-y-3.5">
            {allocations.map((a) => {
              const m = calcMetrics(a);
              const survivalPct = Math.max(0, 100 - Number(m.mortalityPct));
              return (
                <div key={a.rawId} className="p-4 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4] space-y-2">
                  <div className="flex flex-wrap items-center justify-between text-xs gap-2">
                    <span className="font-extrabold text-gray-900">{a.penName} · {a.batchCode}</span>
                    <div className="flex items-center gap-4 font-bold">
                      <span className="text-[#0B4E3A]">Cám: {a.totalFeedBags} bao</span>
                      <span className="text-sky-700">Tổng vốn: {formatVND(m.totalCost)}</span>
                      <span className="text-rose-600">Hao hụt: {m.mortalityPct}%</span>
                    </div>
                  </div>
                  <div className="w-full h-3 bg-gray-200 rounded-full overflow-hidden flex">
                    <div className="bg-[#22C55E] h-full rounded-full" style={{ width: `${survivalPct}%` }} />
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {/* TAB 4: WORKER QUICK LOG */}
      {activeTab === 'WORKER_MOBILE' && canFieldOps && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <div className="lg:col-span-5 flex justify-center">
            <div className="w-full max-w-[385px] bg-gray-900 rounded-[40px] p-3 shadow-2xl border-4 border-gray-800">
              <div className="bg-[#F4FAF6] rounded-[30px] overflow-hidden">
                <div className="bg-[#0B4E3A] text-white p-4">
                  <div className="flex items-center justify-between text-[11px] text-emerald-200 mb-1">
                    <span>SỔ TAY ĐIỆN THOẠI TẠI TRẠI</span>
                    <span>Trực tuyến</span>
                  </div>
                  <h3 className="heading-friendly text-lg font-extrabold">{user?.name || user?.fullName || 'Nhân viên trại'}</h3>
                  <p className="text-xs text-emerald-200">{user?.role || user?.roleName || 'Phụ trách chuồng nuôi'}</p>

                  <div className="grid grid-cols-2 gap-2 mt-3">
                    <button
                      type="button"
                      onClick={() => setMobileMode('FEED_LOG')}
                      className={`py-2.5 rounded-xl text-xs font-extrabold flex items-center justify-center gap-1.5 cursor-pointer ${
                        mobileMode === 'FEED_LOG' ? 'bg-white text-[#0B4E3A] shadow-sm' : 'bg-white/10 text-white'
                      }`}
                    >
                      <Utensils size={14} /> Cho heo ăn
                    </button>
                    <button
                      type="button"
                      onClick={() => setMobileMode('HEALTH_MORTALITY')}
                      className={`py-2.5 rounded-xl text-xs font-extrabold flex items-center justify-center gap-1.5 cursor-pointer ${
                        mobileMode === 'HEALTH_MORTALITY' ? 'bg-rose-600 text-white shadow-sm' : 'bg-white/10 text-white'
                      }`}
                    >
                      <HeartPulse size={14} /> Báo heo ốm
                    </button>
                  </div>
                </div>

                <div className="p-4 space-y-4 text-xs">
                  {mobileMode === 'FEED_LOG' ? (
                    <form onSubmit={handleWorkerFeedSubmit} className="space-y-3.5">
                      <div>
                        <label className="block font-extrabold text-gray-800 mb-1">1. Chọn ô chuồng cho ăn</label>
                        <select
                          value={feedLogForm.allocationId}
                          onChange={(e) => setFeedLogForm({ ...feedLogForm, allocationId: e.target.value })}
                          className="w-full p-3 rounded-xl border-2 border-[#16A34A] font-bold bg-white text-gray-900"
                        >
                          {allocations.filter((a) => a.status === 'RAISING').map((a) => (
                            <option key={a.rawId} value={a.rawId}>{a.penName} ({a.currentQty} con)</option>
                          ))}
                        </select>
                      </div>

                      <div>
                        <label className="block font-extrabold text-gray-800 mb-1">2. Loại cám lấy trong kho</label>
                        <select
                          value={feedLogForm.productId}
                          onChange={(e) => setFeedLogForm({ ...feedLogForm, productId: e.target.value })}
                          className="w-full p-3 rounded-xl border-2 border-gray-200 font-bold bg-white"
                        >
                          {products.map((p) => (
                            <option key={p.product_id} value={p.product_id}>
                              {p.product_code} · {p.product_name} (Trại: {p.farm_stock} · CH: {p.home_stock})
                            </option>
                          ))}
                        </select>
                      </div>

                      <div>
                        <label className="block font-extrabold text-gray-800 mb-1">3. Chọn nhanh số bao đổ máng</label>
                        <div className="grid grid-cols-4 gap-2">
                          {[2, 4, 6, 8].map((n) => (
                            <button
                              key={n}
                              type="button"
                              onClick={() => setFeedLogForm({ ...feedLogForm, bags: n })}
                              className={`py-3 rounded-xl font-extrabold text-sm border-2 cursor-pointer ${
                                feedLogForm.bags === n
                                  ? 'bg-[#22C55E] text-white border-[#16A34A] shadow-[0_2px_0_0_#15803D]'
                                  : 'bg-white text-gray-800 border-gray-200'
                              }`}
                            >
                              {n} bao
                            </button>
                          ))}
                        </div>
                      </div>

                      <button type="submit" className="btn-duo-leaf w-full py-3.5 text-sm">
                        Lưu cữ ăn ({feedLogForm.bags} bao)
                      </button>
                    </form>
                  ) : (
                    <form onSubmit={handleWorkerHealthSubmit} className="space-y-3.5">
                      <div>
                        <label className="block font-extrabold text-gray-800 mb-1">1. Ô chuồng cần báo</label>
                        <select
                          value={healthForm.allocationId}
                          onChange={(e) => setHealthForm({ ...healthForm, allocationId: e.target.value })}
                          className="w-full p-3 rounded-xl border-2 border-rose-500 font-bold bg-white"
                        >
                          {allocations.filter((a) => a.status === 'RAISING').map((a) => (
                            <option key={a.rawId} value={a.rawId}>{a.penName} ({a.batchCode})</option>
                          ))}
                        </select>
                      </div>

                      <div className="grid grid-cols-2 gap-2.5">
                        <div>
                          <label className="block font-bold text-gray-700 mb-1">Số con hao hụt</label>
                          <input
                            type="number"
                            min="0"
                            value={healthForm.deadQty}
                            onChange={(e) => setHealthForm({ ...healthForm, deadQty: e.target.value })}
                            className="w-full p-2.5 rounded-xl border-2 border-gray-200 font-extrabold text-rose-600 bg-white"
                          />
                        </div>
                        <div>
                          <label className="block font-bold text-gray-700 mb-1">Số con mệt / bỏ ăn</label>
                          <input
                            type="number"
                            min="0"
                            value={healthForm.sickQty}
                            onChange={(e) => setHealthForm({ ...healthForm, sickQty: e.target.value })}
                            className="w-full p-2.5 rounded-xl border-2 border-gray-200 font-extrabold text-amber-600 bg-white"
                          />
                        </div>
                      </div>

                      <div>
                        <label className="block font-bold text-gray-700 mb-1">Biểu hiện quan sát thấy</label>
                        <textarea
                          rows={2}
                          value={healthForm.symptoms}
                          onChange={(e) => setHealthForm({ ...healthForm, symptoms: e.target.value })}
                          className="w-full p-2.5 rounded-xl border-2 border-gray-200 bg-white"
                        />
                      </div>

                      <button
                        type="submit"
                        className="w-full py-3.5 rounded-2xl bg-rose-600 hover:bg-rose-700 text-white font-extrabold text-sm shadow-[0_3px_0_0_#9F1239] active:translate-y-[2px] cursor-pointer"
                      >
                        Gửi báo cáo về chủ trại
                      </button>
                    </form>
                  )}
                </div>
              </div>
            </div>
          </div>

          <div className="lg:col-span-7 card-friendly p-6 space-y-4">
            <div className="flex items-center gap-3 pb-3 border-b border-gray-100">
              <AnimatedIcon name="seedling" size={30} />
              <div>
                <h2 className="heading-friendly text-lg font-extrabold text-gray-900">Nhật ký đổ cám gần đây</h2>
                <p className="text-xs text-gray-500">Mọi cữ ăn ghi từ điện thoại đều trừ trực tiếp vào tồn kho cám.</p>
              </div>
            </div>
            <div className="space-y-3">
              {feedLogs.map((log) => (
                <div key={log.usage_id} className="p-4 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4] flex items-center justify-between gap-3 text-xs">
                  <div>
                    <p className="font-extrabold text-[#0B4E3A]">{log.farm_name} · {log.pen_name || 'Chung'}</p>
                    <p className="text-gray-700 mt-0.5 font-medium">
                      Xuất {log.quantity} {log.unit} {log.feed_label} ({formatVND(Number(log.quantity) * Number(log.unit_cost || 0))})
                    </p>
                  </div>
                  <div className="text-right shrink-0">
                    <span className="px-2.5 py-1 rounded-full bg-white border border-[#DFEDE4] text-[11px] font-bold text-gray-700 block">
                      {log.recorded_by_name}
                    </span>
                    <span className="text-[10px] text-gray-400 mt-1 block">{log.usage_date}</span>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* TAB 5: QUARANTINE & HEALTH */}
      {activeTab === 'QUARANTINE' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <div className="lg:col-span-7 card-friendly p-5 space-y-4">
            <div className="flex items-center justify-between">
              <div>
                <h2 className="heading-friendly text-lg font-extrabold text-gray-900">Sổ theo dõi sức khỏe &amp; chăm sóc thú y</h2>
                <p className="text-xs text-gray-500">Tổng hợp các báo cáo từ nhân viên chuồng để chủ trại chốt hướng điều trị.</p>
              </div>
              <span className="px-3 py-1 rounded-full text-xs font-extrabold bg-rose-100 text-rose-700">
                {unresolvedCount} ca cần xử lý
              </span>
            </div>

            <div className="space-y-2.5">
              {alerts.map((al) => (
                <div
                  key={al.rawId}
                  onClick={() => setSelectedAlertId(al.rawId)}
                  className={`p-4 rounded-2xl border-2 cursor-pointer transition-all ${
                    selectedAlert?.rawId === al.rawId ? 'bg-[#EEF8F2] border-[#16A34A] shadow-sm' : 'bg-white border-gray-200 hover:bg-gray-50'
                  }`}
                >
                  <div className="flex items-center justify-between">
                    <span className="font-extrabold text-xs text-gray-900">{al.penName} · Mã {al.healthCode}</span>
                    <span className={`px-2.5 py-0.5 rounded-full text-[10px] font-bold ${
                      al.status === 'NEEDS_RESOLUTION' ? 'bg-rose-600 text-white' : 'bg-emerald-100 text-[#0B4E3A]'
                    }`}>
                      {al.status === 'NEEDS_RESOLUTION' ? 'Đang cần khám' : 'Đã điều trị ổn định'}
                    </span>
                  </div>
                  <p className="text-xs text-rose-700 font-semibold mt-1.5">Phát hiện {al.sickQty} con: {al.symptoms}</p>
                  <div className="flex justify-between text-[11px] text-gray-400 mt-2">
                    <span>Người báo: {al.reportedBy}</span>
                    <span>Ngày: {al.reportDate}</span>
                  </div>
                </div>
              ))}
            </div>
          </div>

          <div className="lg:col-span-5 card-friendly p-5 space-y-4">
            {!selectedAlert ? (
              <p className="text-xs text-gray-400 text-center py-8">Chưa có báo cáo sức khỏe nào.</p>
            ) : (
              <>
                <div className="pb-3 border-b border-gray-100">
                  <span className="text-[11px] font-bold text-emerald-700">Hướng xử lý thú y &amp; Tiền thuốc</span>
                  <h3 className="heading-friendly text-xl font-extrabold text-gray-900">{selectedAlert.penName}</h3>
                </div>

                <div className="p-3.5 rounded-2xl bg-rose-50 border border-rose-200 text-xs text-rose-900 space-y-1">
                  <span className="font-extrabold block">Biểu hiện ghi nhận ({selectedAlert.sickQty} con):</span>
                  <p>{selectedAlert.symptoms}</p>
                </div>

                {selectedAlert.status === 'NEEDS_RESOLUTION' ? (
                  isAdmin ? (
                    <form onSubmit={handleResolveQuarantine} className="space-y-3.5 text-xs">
                      <div>
                        <label className="block font-bold text-gray-700 mb-1">Thuốc sử dụng &amp; Hướng chăm sóc</label>
                        <textarea
                          rows={3}
                          required
                          value={resolveNote}
                          onChange={(e) => setResolveNote(e.target.value)}
                          className="w-full p-3 rounded-xl border-2 border-gray-200 focus:border-[#22C55E] outline-none"
                        />
                      </div>
                      <div>
                        <label className="block font-bold text-gray-700 mb-1">Chi phí thuốc đợt này (VNĐ)</label>
                        <input
                          type="number"
                          required
                          value={resolveCost}
                          onChange={(e) => setResolveCost(e.target.value)}
                          className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 font-extrabold text-[#0B4E3A] focus:border-[#22C55E] outline-none"
                        />
                      </div>
                      <button type="submit" className="btn-duo-leaf w-full py-3 text-xs">
                        Lưu hướng điều trị &amp; Cộng chi phí thuốc
                      </button>
                    </form>
                  ) : (
                    <p className="text-xs text-amber-800 bg-amber-50 p-3.5 rounded-2xl border border-amber-200">
                      Báo cáo đang chờ chủ trại phê duyệt phác đồ điều trị và chi phí thuốc.
                    </p>
                  )
                ) : (
                  <div className="p-4 rounded-2xl bg-emerald-50 border border-emerald-200 text-xs text-emerald-900 space-y-2">
                    <p className="font-extrabold flex items-center gap-1.5">
                      <AnimatedIcon name="check" size={18} /> Đã xử lý bởi {selectedAlert.resolvedBy}
                    </p>
                    <p><strong>Thuốc &amp; Chăm sóc:</strong> {selectedAlert.treatmentNote}</p>
                    <p><strong>Chi phí thuốc:</strong> {formatVND(selectedAlert.treatmentCost)}</p>
                  </div>
                )}
              </>
            )}
          </div>
        </div>
      )}
    </div>
  );
};

export default FarmOperationsPage;
