import React, { useState, useEffect, useCallback } from 'react';
import {
  Plus,
  Thermometer,
  Droplets,
  Wind,
  CheckCircle2,
  X,
  Utensils
} from 'lucide-react';
import AnimatedIcon from '../components/common/AnimatedIcon';
import { apiFetch, getCurrentUser } from '../services/api';

const FarmPage = () => {
  const user = getCurrentUser();
  const isAdmin = user?.roleCode === 'ADMIN';
  const canFeed = ['ADMIN', 'FARM_STAFF'].includes(user?.roleCode);

  const [farms, setFarms] = useState([]);
  const [pens, setPens] = useState([]);
  const [products, setProducts] = useState([]);
  const [selectedPen, setSelectedPen] = useState(null);
  const [filterFarmId, setFilterFarmId] = useState('all');
  const [showAddPenModal, setShowAddPenModal] = useState(false);
  const [newPenForm, setNewPenForm] = useState({ farmId: '', penName: '' });
  const [toastMsg, setToastMsg] = useState('');

  const triggerToast = (msg) => {
    setToastMsg(msg);
    setTimeout(() => setToastMsg(''), 3200);
  };

  const loadData = useCallback(async () => {
    try {
      const [farmData, invData] = await Promise.all([
        apiFetch('/farm/overview'),
        apiFetch('/inventory/overview').catch(() => ({ products: [] }))
      ]);
      const farmList = farmData.farms || [];
      setFarms(farmList);
      setProducts(invData.products || []);
      if (farmList.length > 0) {
        setNewPenForm((prev) => ({ ...prev, farmId: prev.farmId || String(farmList[0].farm_id) }));
      }

      const mappedPens = (farmData.pens || []).map((p) => {
        const count = Number(p.current_qty || 0);
        const capacity = Math.max(50, Number(p.initial_qty || 50));
        const alerts = Number(p.active_alerts || 0);
        const healthStatus = count === 0 ? 'empty' : alerts > 0 ? 'warning' : 'healthy';
        return {
          penId: p.pen_id,
          farmId: p.farm_id,
          farmName: p.farm_name,
          name: p.pen_name,
          allocationId: p.allocation_id,
          batchCode: p.batch_code || 'Ô đang trống',
          source: p.source || 'Đang để trống vệ sinh chuồng',
          count,
          capacity,
          allocatedDate: p.allocated_date || '-',
          expectedExportDate: p.expected_export_date || '-',
          activeAlerts: alerts,
          healthStatus
        };
      });
      setPens(mappedPens);
    } catch (err) {
      triggerToast(err.message || 'Không tải được sơ đồ trang trại.');
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const totalPigs = pens.reduce((sum, p) => sum + p.count, 0);
  const totalCapacity = pens.reduce((sum, p) => sum + p.capacity, 0) || 1;
  const occupiedPens = pens.filter((p) => p.count > 0).length;
  const warningCount = pens.filter((p) => p.activeAlerts > 0).length;
  const farmFeedBags = products.reduce((sum, p) => sum + Number(p.farm_stock || 0), 0);

  const handleAddPen = async (e) => {
    e.preventDefault();
    try {
      const res = await apiFetch('/farm/pens', {
        method: 'POST',
        body: JSON.stringify({
          farmId: Number(newPenForm.farmId),
          penName: newPenForm.penName
        })
      });
      setShowAddPenModal(false);
      setNewPenForm((prev) => ({ ...prev, penName: '' }));
      triggerToast(res.message || 'Đã thêm ô chuồng thành công!');
      await loadData();
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const handleQuickFeed = async (pen) => {
    if (!pen.allocationId || !products.length) {
      triggerToast('Ô chuồng hiện chưa có đàn đang nuôi hoặc chưa có mặt hàng cám.');
      return;
    }
    try {
      const res = await apiFetch('/farm/feed-logs', {
        method: 'POST',
        body: JSON.stringify({
          allocationId: pen.allocationId,
          productId: products[0].product_id,
          bags: 2
        })
      });
      setSelectedPen(null);
      triggerToast(res.message || 'Đã ghi nhận cho ăn và trừ tồn kho!');
      await loadData();
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const getHealthBadge = (status) => {
    switch (status) {
      case 'healthy':
        return { label: 'Khỏe mạnh', bg: 'bg-emerald-50 text-emerald-700 border-emerald-200', dot: 'bg-emerald-500', border: 'border-[#DFEDE4] hover:border-[#22C55E]' };
      case 'warning':
        return { label: 'Cần lưu ý', bg: 'bg-amber-50 text-amber-700 border-amber-200', dot: 'bg-amber-500', border: 'border-amber-200 hover:border-amber-400' };
      default:
        return { label: 'Đang trống', bg: 'bg-gray-100 text-gray-500 border-gray-200', dot: 'bg-gray-400', border: 'border-gray-200 hover:border-gray-300' };
    }
  };

  const visibleFarms = filterFarmId === 'all' ? farms : farms.filter((f) => String(f.farm_id) === String(filterFarmId));

  return (
    <div className="flex flex-col gap-6 max-w-[1700px] mx-auto pb-12 animate-pop">
      {toastMsg && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#0B4E3A] text-white px-5 py-3.5 rounded-2xl shadow-xl border border-emerald-400/30 flex items-center gap-3 text-xs font-bold">
          <CheckCircle2 size={18} className="text-emerald-300 shrink-0" />
          <span>{toastMsg}</span>
        </div>
      )}

      {/* 1. TOP KPI CARDS */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-gradient-to-br from-[#0B4E3A] to-[#136B4E] text-white p-5 rounded-3xl shadow-soft flex flex-col justify-between">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-emerald-100">Tổng đàn heo hiện có</span>
            <div className="w-11 h-11 rounded-2xl bg-white/15 flex items-center justify-center">
              <AnimatedIcon name="pig" size={28} />
            </div>
          </div>
          <div className="mt-2">
            <p className="heading-friendly text-[28px] font-extrabold tracking-tight text-white leading-none">
              {totalPigs.toLocaleString('vi-VN')} <span className="text-xs font-semibold text-emerald-200">con</span>
            </p>
            <span className="text-xs text-emerald-200 font-semibold mt-2 block">
              Sức chứa {totalCapacity} con ({Math.round((totalPigs / totalCapacity) * 100)}% chuồng)
            </span>
          </div>
        </div>

        <div className="card-friendly p-5 flex flex-col justify-between">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-gray-500">Ô chuồng đang nuôi</span>
            <div className="w-11 h-11 rounded-2xl bg-[#EEF8F2] flex items-center justify-center">
              <AnimatedIcon name="seedling" size={26} />
            </div>
          </div>
          <div className="mt-2">
            <p className="heading-friendly text-[28px] font-extrabold tracking-tight text-gray-900 leading-none">
              {occupiedPens} / {pens.length} <span className="text-xs font-semibold text-gray-400">ô</span>
            </p>
            <span className="text-xs text-gray-500 font-medium mt-2 block">
              {pens.length - occupiedPens} ô đang trống vệ sinh
            </span>
          </div>
        </div>

        <div className="card-friendly p-5 flex flex-col justify-between">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-gray-500">Tình trạng sức khỏe</span>
            <div className="w-11 h-11 rounded-2xl bg-amber-50 flex items-center justify-center">
              <AnimatedIcon name={warningCount > 0 ? 'warning' : 'check'} size={26} />
            </div>
          </div>
          <div className="mt-2">
            <p className={`heading-friendly text-[28px] font-extrabold tracking-tight leading-none ${warningCount > 0 ? 'text-amber-600' : 'text-[#15803D]'}`}>
              {warningCount > 0 ? `${warningCount} ô cần lưu ý` : 'Khỏe mạnh 100%'}
            </p>
            <span className="text-xs text-gray-500 font-medium mt-2 block">
              Đồng bộ trực tiếp với sổ thú y
            </span>
          </div>
        </div>

        <div className="card-friendly p-5 flex flex-col justify-between">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-gray-500">Kho cám dự trữ tại trại</span>
            <div className="w-11 h-11 rounded-2xl bg-sky-50 flex items-center justify-center">
              <AnimatedIcon name="package" size={26} />
            </div>
          </div>
          <div className="mt-2">
            <p className="heading-friendly text-[28px] font-extrabold tracking-tight text-gray-900 leading-none">
              {farmFeedBags.toLocaleString('vi-VN')} <span className="text-xs font-semibold text-gray-400">bao</span>
            </p>
            <span className="text-xs text-gray-500 font-medium mt-2 block">
              Tự động trừ tồn khi ghi cữ cho ăn
            </span>
          </div>
        </div>
      </div>

      {/* 2. TOOLBAR */}
      <div className="card-friendly p-4 flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex flex-wrap items-center gap-1.5 bg-[#F4FAF6] p-1 rounded-2xl border border-[#DFEDE4]">
          <button
            onClick={() => setFilterFarmId('all')}
            className={`px-3.5 py-1.5 rounded-xl text-xs font-bold transition-all cursor-pointer ${
              filterFarmId === 'all' ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:text-gray-900'
            }`}
          >
            Toàn bộ trang trại ({farms.length})
          </button>
          {farms.map((f) => (
            <button
              key={f.farm_id}
              onClick={() => setFilterFarmId(String(f.farm_id))}
              className={`px-3.5 py-1.5 rounded-xl text-xs font-bold transition-all cursor-pointer ${
                String(filterFarmId) === String(f.farm_id) ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:text-gray-900'
              }`}
            >
              {f.farm_name}
            </button>
          ))}
        </div>

        {isAdmin && (
          <button onClick={() => setShowAddPenModal(true)} className="btn-duo-leaf px-4 py-2 text-xs">
            <Plus size={15} />
            <span>Thêm ô chuồng mới</span>
          </button>
        )}
      </div>

      {/* 3. FARMS & PENS */}
      <div className="flex flex-col gap-6">
        {visibleFarms.map((farm, idx) => {
          const farmPens = pens.filter((p) => p.farmId === farm.farm_id);
          return (
            <div key={farm.farm_id} className="card-friendly p-6">
              <div className="flex flex-wrap items-center justify-between gap-3 pb-4 mb-5 border-b border-gray-100">
                <div className="flex items-center gap-3">
                  <div className={`w-11 h-11 rounded-2xl flex items-center justify-center font-extrabold text-base ${
                    idx % 2 === 0 ? 'bg-emerald-100 text-[#0B4E3A]' : 'bg-sky-100 text-sky-700'
                  }`}>
                    {String.fromCharCode(65 + idx)}
                  </div>
                  <div>
                    <h3 className="heading-friendly text-lg font-extrabold text-gray-900 leading-tight">{farm.farm_name}</h3>
                    <p className="text-xs text-gray-500 mt-0.5">{farm.address || 'Khu vực chăn nuôi tập trung'}</p>
                  </div>
                </div>
                <span className="px-3 py-1 rounded-full text-xs font-bold bg-[#EEF8F2] text-[#0B4E3A]">
                  {farmPens.length} ô chuồng
                </span>
              </div>

              <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-4 gap-4">
                {farmPens.map((pen) => {
                  const badge = getHealthBadge(pen.healthStatus);
                  return (
                    <div
                      key={pen.penId}
                      onClick={() => setSelectedPen(pen)}
                      className={`bg-[#FAFCFB] rounded-2xl p-4 border-2 border-b-4 transition-all duration-200 flex flex-col justify-between cursor-pointer group hover:-translate-y-0.5 hover:shadow-sm ${badge.border}`}
                    >
                      <div>
                        <div className="flex items-center justify-between">
                          <span className="font-extrabold text-sm text-gray-900 group-hover:text-[#0B4E3A] transition-colors">
                            {pen.name}
                          </span>
                          <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold border flex items-center gap-1 ${badge.bg}`}>
                            <span className={`w-1.5 h-1.5 rounded-full ${badge.dot}`} />
                            {badge.label}
                          </span>
                        </div>
                        <p className="text-[11px] text-gray-500 mt-1">{pen.batchCode}</p>

                        <div className="mt-3">
                          <div className="flex items-center justify-between text-xs mb-1">
                            <span className="text-gray-500 font-medium">Số heo trong ô:</span>
                            <span className="font-bold text-gray-900">{pen.count} / {pen.capacity} con</span>
                          </div>
                          <div className="w-full h-2.5 bg-gray-200/70 rounded-full overflow-hidden">
                            <div
                              className={`h-full rounded-full transition-all ${pen.activeAlerts > 0 ? 'bg-amber-500' : 'bg-[#22C55E]'}`}
                              style={{ width: `${Math.min(100, (pen.count / pen.capacity) * 100)}%` }}
                            />
                          </div>
                        </div>

                        <div className="grid grid-cols-2 gap-2 mt-3 pt-3 border-t border-gray-100 text-xs">
                          <div className="bg-white p-2 rounded-xl border border-gray-100">
                            <span className="text-[10px] text-gray-400 block">Ngày vào chuồng</span>
                            <span className="font-bold text-gray-800">{pen.allocatedDate}</span>
                          </div>
                          <div className="bg-white p-2 rounded-xl border border-gray-100">
                            <span className="text-[10px] text-gray-400 block">Cảnh báo thú y</span>
                            <span className={`font-extrabold ${pen.activeAlerts > 0 ? 'text-rose-600' : 'text-[#15803D]'}`}>
                              {pen.activeAlerts > 0 ? `${pen.activeAlerts} ca chờ` : 'Ổn định'}
                            </span>
                          </div>
                        </div>
                      </div>

                      <div className="mt-3 pt-3 border-t border-gray-100 flex items-center justify-between text-[11px] text-gray-500">
                        <div className="flex items-center gap-1"><Thermometer size={13} className="text-amber-500" /><span>26.5°C</span></div>
                        <div className="flex items-center gap-1"><Droplets size={13} className="text-sky-500" /><span>65%</span></div>
                        <div className="flex items-center gap-1 text-[#15803D] font-bold"><Wind size={13} /><span>Thông thoáng</span></div>
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>
          );
        })}
      </div>

      {/* PEN DETAIL MODAL */}
      {selectedPen && (
        <div className="fixed inset-0 bg-black/40 backdrop-blur-sm flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-3xl max-w-lg w-full p-6 sm:p-7 shadow-2xl border-2 border-[#D7EAE0] animate-pop">
            <div className="flex items-center justify-between pb-4 border-b border-gray-100">
              <div className="flex items-center gap-3">
                <AnimatedIcon name="pig" size={32} />
                <div>
                  <h3 className="heading-friendly text-xl font-extrabold text-gray-900">{selectedPen.name}</h3>
                  <p className="text-xs text-gray-500">{selectedPen.farmName} · {selectedPen.batchCode}</p>
                </div>
              </div>
              <button onClick={() => setSelectedPen(null)} className="p-1.5 rounded-full text-gray-400 hover:text-gray-600 cursor-pointer">
                <X size={20} />
              </button>
            </div>

            <div className="grid grid-cols-2 gap-3 mt-5 text-xs">
              <div className="p-3 bg-[#F6FBF8] rounded-2xl border border-[#DFEDE4]">
                <span className="text-gray-500 block text-[10px]">Số lượng đàn</span>
                <span className="heading-friendly text-lg font-extrabold text-gray-900 mt-0.5 block">{selectedPen.count} / {selectedPen.capacity} con</span>
              </div>
              <div className="p-3 bg-[#F6FBF8] rounded-2xl border border-[#DFEDE4]">
                <span className="text-gray-500 block text-[10px]">Nguồn giống</span>
                <span className="font-bold text-gray-800 mt-0.5 block">{selectedPen.source}</span>
              </div>
              <div className="p-3 bg-[#F6FBF8] rounded-2xl border border-[#DFEDE4]">
                <span className="text-gray-500 block text-[10px]">Ngày nhập chuồng</span>
                <span className="font-bold text-gray-800 mt-0.5 block">{selectedPen.allocatedDate}</span>
              </div>
              <div className="p-3 bg-[#F6FBF8] rounded-2xl border border-[#DFEDE4]">
                <span className="text-gray-500 block text-[10px]">Dự kiến xuất chuồng</span>
                <span className="font-bold text-[#15803D] mt-0.5 block">{selectedPen.expectedExportDate}</span>
              </div>
            </div>

            {canFeed && selectedPen.allocationId && (
              <div className="mt-6 pt-4 border-t border-gray-100">
                <button
                  onClick={() => handleQuickFeed(selectedPen)}
                  className="btn-duo-leaf w-full py-3 text-xs"
                >
                  <Utensils size={15} />
                  <span>Ghi nhanh cữ cho ăn (+2 bao cám &amp; trừ kho)</span>
                </button>
              </div>
            )}
          </div>
        </div>
      )}

      {/* ADD PEN MODAL */}
      {showAddPenModal && (
        <div className="fixed inset-0 bg-black/40 backdrop-blur-sm flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-3xl max-w-md w-full p-6 shadow-2xl border-2 border-[#D7EAE0] space-y-4 animate-pop">
            <div className="flex items-center justify-between pb-3 border-b border-gray-100">
              <h3 className="heading-friendly text-lg font-extrabold text-gray-900">Thêm ô chuồng mới</h3>
              <button onClick={() => setShowAddPenModal(false)} className="text-gray-400 hover:text-gray-600 cursor-pointer">
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleAddPen} className="space-y-3.5 text-xs">
              <div>
                <label className="block font-bold text-gray-700 mb-1">Thuộc khu trại</label>
                <select
                  value={newPenForm.farmId}
                  onChange={(e) => setNewPenForm({ ...newPenForm, farmId: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 font-bold bg-white"
                >
                  {farms.map((f) => (
                    <option key={f.farm_id} value={f.farm_id}>{f.farm_name}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block font-bold text-gray-700 mb-1">Tên ô chuồng</label>
                <input
                  type="text"
                  required
                  placeholder="Ví dụ: Chuồng A-04"
                  value={newPenForm.penName}
                  onChange={(e) => setNewPenForm({ ...newPenForm, penName: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 font-bold"
                />
              </div>
              <div className="flex gap-2 pt-2">
                <button type="button" onClick={() => setShowAddPenModal(false)} className="flex-1 py-2.5 rounded-xl border border-gray-200 font-bold text-gray-600 cursor-pointer">
                  Hủy
                </button>
                <button type="submit" className="btn-duo-leaf flex-1 py-2.5 text-xs">
                  Lưu ô chuồng
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default FarmPage;
