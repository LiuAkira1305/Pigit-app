import React, { useState, useEffect, useCallback } from 'react';
import {
  Truck,
  Smartphone,
  AlertTriangle,
  CheckCircle2
} from 'lucide-react';
import AnimatedIcon from '../components/common/AnimatedIcon';
import { apiFetch, getCurrentUser } from '../services/api';

const stopStatusText = {
  DELIVERED: 'Đã giao đủ',
  MISMATCH_QTY: 'Giao lệch số bao',
  PENDING: 'Đang trên đường',
  FAILED: 'Hẹn giao lại'
};

const formatVND = (val) => new Intl.NumberFormat('vi-VN').format(Math.round(Number(val) || 0)) + 'đ';

const LogisticsDeliveryPage = () => {
  const user = getCurrentUser();
  const isAdmin = user?.roleCode === 'ADMIN';
  const isShipper = user?.roleCode === 'SHIPPER';
  const canDispatch = ['ADMIN', 'SENIOR_STAFF'].includes(user?.roleCode);
  const canUpdateStop = ['ADMIN', 'SHIPPER'].includes(user?.roleCode);

  const [activeTab, setActiveTab] = useState(isShipper ? 'SHIPPER_MOBILE' : 'CONSOLIDATE');
  const [orders, setOrders] = useState([]);
  const [selectedOrderIds, setSelectedOrderIds] = useState([]);
  const [trips, setTrips] = useState([]);
  const [shippers, setShippers] = useState([]);
  const [selectedTripId, setSelectedTripId] = useState(null);
  const [selectedStopId, setSelectedStopId] = useState(null);
  const [shipperId, setShipperId] = useState('');
  const [tripRate, setTripRate] = useState(450000);
  const [actualQtyInput, setActualQtyInput] = useState(0);
  const [toast, setToast] = useState('');

  const triggerToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(''), 3500);
  };

  const loadData = useCallback(async () => {
    try {
      const data = await apiFetch('/logistics/overview');
      const pend = (data.pendingOrders || []).map((o) => ({
        rawId: o.order_id,
        orderCode: `ORD-${o.order_id}`,
        customerName: o.customer_name,
        phone: o.customer_phone,
        address: o.address_text,
        items: o.items_summary || o.note || 'Đơn hàng cám',
        totalBags: Number(o.total_bags || 0),
        weightKg: Number(o.total_weight_kg || 0),
        totalAmount: Number(o.total_amount || 0)
      }));
      const tripList = (data.trips || []).map((t) => ({
        tripId: t.trip_id,
        tripCode: t.trip_code,
        shipperName: t.shipper_name,
        shipperPhone: t.shipper_phone,
        tripDate: t.trip_date,
        tripStatus: t.trip_status,
        paymentAmount: Number(t.payment_amount || 0),
        paymentStatus: t.payment_status,
        stops: (t.stops || []).map((st) => ({
          stopId: st.stop_id,
          stopOrder: st.stop_order,
          orderId: `ORD-${st.order_id}`,
          customerName: st.customer_name,
          phone: st.customer_phone,
          address: st.address_text,
          productSummary: st.product_summary || st.order_note || '',
          orderedQty: Number(st.ordered_qty || 0),
          deliveredQty: Number(st.delivered_qty || 0),
          actualAmount: Number(st.actual_amount || st.total_amount || 0),
          stopStatus: st.stop_status,
          mismatchNote: st.order_note || st.fail_reason || ''
        }))
      }));

      setOrders(pend);
      setTrips(tripList);
      setShippers(data.shippers || []);
      if (data.shippers?.length > 0) {
        setShipperId((prev) => prev || String(data.shippers[0].user_id));
      }
      if (tripList.length > 0) {
        const activeTrip = tripList.find((t) => t.tripId === selectedTripId) || tripList[0];
        setSelectedTripId(activeTrip.tripId);
        const pendingStop = activeTrip.stops.find((s) => s.stopId === selectedStopId)
          || activeTrip.stops.find((s) => s.stopStatus === 'PENDING')
          || activeTrip.stops[0];
        if (pendingStop) {
          setSelectedStopId(pendingStop.stopId);
          setActualQtyInput(pendingStop.orderedQty);
        }
      }
    } catch (err) {
      triggerToast(err.message || 'Không tải được dữ liệu giao vận.');
    }
  }, [selectedTripId, selectedStopId]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const selectedTrip = trips.find((t) => t.tripId === selectedTripId) || trips[0] || null;
  const selectedStop = selectedTrip?.stops.find((s) => s.stopId === selectedStopId) || selectedTrip?.stops[0] || null;
  const mismatchStops = trips.flatMap((t) =>
    t.stops.filter((s) => s.stopStatus === 'MISMATCH_QTY').map((s) => ({ ...s, shipperName: t.shipperName, tripCode: t.tripCode }))
  );

  const toggleOrderSelection = (id) => {
    setSelectedOrderIds((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

  const handleCreateTrip = async () => {
    if (selectedOrderIds.length === 0 || !shipperId) {
      triggerToast('Vui lòng chọn ít nhất 1 đơn hàng và tài xế nhận chuyến.');
      return;
    }
    try {
      const res = await apiFetch('/logistics/trips', {
        method: 'POST',
        body: JSON.stringify({
          shipperId: Number(shipperId),
          paymentAmount: Number(tripRate),
          orderIds: selectedOrderIds
        })
      });
      setSelectedOrderIds([]);
      triggerToast(res.message || 'Đã xếp chuyến giao hàng thành công!');
      await loadData();
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const handleShipperUpdateStatus = async (newStatus) => {
    if (!selectedStop) return;
    try {
      const payload = newStatus === 'MISMATCH_QTY'
        ? { status: newStatus, deliveredQty: Math.max(0, Number(actualQtyInput)), note: `Thực giao ${actualQtyInput}/${selectedStop.orderedQty} bao` }
        : newStatus === 'FAILED'
          ? { status: newStatus, failReason: 'Khách hẹn giao lại sau' }
          : { status: newStatus };
      const res = await apiFetch(`/logistics/stops/${selectedStop.stopId}/status`, {
        method: 'POST',
        body: JSON.stringify(payload)
      });
      triggerToast(res.message || 'Đã cập nhật trạng thái điểm giao!');
      await loadData();
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const handleResolveMismatch = async (stop) => {
    try {
      const res = await apiFetch(`/logistics/stops/${stop.stopId}/resolve-mismatch`, {
        method: 'POST'
      });
      triggerToast(res.message || 'Đã chốt đơn lệch vào Sổ chính!');
      await loadData();
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const pickedOrders = orders.filter((o) => selectedOrderIds.includes(o.rawId));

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
          {canDispatch && (
            <button
              onClick={() => setActiveTab('CONSOLIDATE')}
              className={`px-4 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
                activeTab === 'CONSOLIDATE' ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:bg-[#EEF6F2]'
              }`}
            >
              <Truck size={15} />
              <span>Xếp chuyến &amp; Chọn tài xế</span>
            </button>
          )}

          <button
            onClick={() => setActiveTab('SHIPPER_MOBILE')}
            className={`px-4 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
              activeTab === 'SHIPPER_MOBILE' ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:bg-[#EEF6F2]'
            }`}
          >
            <Smartphone size={15} />
            <span>Lộ trình tài xế giao hàng</span>
          </button>

          {canDispatch && (
            <button
              onClick={() => setActiveTab('DISCREPANCY')}
              className={`px-4 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
                activeTab === 'DISCREPANCY' ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:bg-[#EEF6F2]'
              }`}
            >
              <AlertTriangle size={15} />
              <span>Xử lý đơn giao lệch số bao</span>
              {mismatchStops.length > 0 && (
                <span className="px-2 py-0.5 rounded-full text-[10px] font-extrabold bg-amber-500 text-white">
                  {mismatchStops.length} đơn chờ
                </span>
              )}
            </button>
          )}
        </div>
      </div>

      {/* TAB 1: TRIP CONSOLIDATION */}
      {activeTab === 'CONSOLIDATE' && canDispatch && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <div className="lg:col-span-7 card-friendly p-5 space-y-4">
            <div>
              <h2 className="heading-friendly text-lg font-extrabold text-gray-900">
                1. Chọn các đơn chờ giao để xếp chung một xe
              </h2>
              <p className="text-xs text-gray-500">
                Chạm vào từng đơn hàng để gộp chuyến và gửi lịch trình cho tài xế.
              </p>
            </div>

            {orders.length === 0 ? (
              <p className="text-xs text-gray-400 italic py-6 text-center">Hiện không có đơn chờ xếp chuyến. Bạn có thể tạo đơn giao xe từ trang Bán hàng.</p>
            ) : (
              <div className="space-y-2.5">
                {orders.map((o) => {
                  const selIdx = selectedOrderIds.indexOf(o.rawId);
                  const isSelected = selIdx >= 0;
                  return (
                    <div
                      key={o.rawId}
                      onClick={() => toggleOrderSelection(o.rawId)}
                      className={`p-4 rounded-2xl border-2 cursor-pointer transition-all flex items-center justify-between ${
                        isSelected ? 'bg-[#EEF8F2] border-[#16A34A]' : 'bg-white border-gray-200 hover:bg-gray-50'
                      }`}
                    >
                      <div className="flex items-center gap-3">
                        <div className={`px-2.5 py-1 rounded-xl flex items-center justify-center font-extrabold text-xs ${
                          isSelected ? 'bg-[#0B4E3A] text-white' : 'bg-gray-100 text-gray-400'
                        }`}>
                          {isSelected ? `Điểm #${selIdx + 1}` : 'Chưa chọn'}
                        </div>
                        <div>
                          <p className="font-extrabold text-xs text-gray-900">{o.customerName} ({o.orderCode})</p>
                          <p className="text-[11px] text-gray-500">{o.address} · {o.phone}</p>
                          <p className="text-[11px] font-bold text-[#15803D] mt-0.5">{o.items}</p>
                        </div>
                      </div>
                      <div className="text-right">
                        <p className="heading-friendly font-extrabold text-base text-gray-900">{o.totalBags} bao</p>
                        <p className="text-[11px] text-gray-500">{o.weightKg.toLocaleString('vi-VN')} kg</p>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>

          <div className="lg:col-span-5 card-friendly p-5 space-y-4">
            <div className="flex items-center gap-2.5 pb-3 border-b border-gray-100">
              <AnimatedIcon name="truck" size={28} />
              <h2 className="heading-friendly text-lg font-extrabold text-gray-900">2. Phân công tài xế &amp; tiền chuyến</h2>
            </div>

            <div className="space-y-3.5 text-xs">
              <div>
                <label className="block font-bold text-gray-700 mb-1">Chọn tài xế nhận chuyến</label>
                <select
                  value={shipperId}
                  onChange={(e) => setShipperId(e.target.value)}
                  className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 font-bold bg-white"
                >
                  {shippers.map((s) => (
                    <option key={s.user_id} value={s.user_id}>{s.full_name} · {s.phone}</option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block font-bold text-gray-700 mb-1">Tiền công trả tài xế chuyến này (VNĐ)</label>
                <input
                  type="number"
                  step="50000"
                  value={tripRate}
                  onChange={(e) => setTripRate(e.target.value)}
                  className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 font-extrabold text-[#0B4E3A]"
                />
              </div>

              <div className="p-4 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4] space-y-1.5">
                <div className="flex justify-between">
                  <span className="text-gray-500">Số điểm giao trong chuyến:</span>
                  <span className="font-bold text-gray-900">{pickedOrders.length} điểm dừng</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-gray-500">Tổng khối lượng bốc lên xe:</span>
                  <span className="font-extrabold text-[#0B4E3A]">
                    {pickedOrders.reduce((s, o) => s + o.totalBags, 0)} bao (
                    {pickedOrders.reduce((s, o) => s + o.weightKg, 0).toLocaleString('vi-VN')} kg)
                  </span>
                </div>
              </div>

              <button onClick={handleCreateTrip} className="btn-duo-leaf w-full py-3.5 text-xs">
                Chốt chuyến &amp; Gửi lộ trình cho tài xế
              </button>
            </div>
          </div>
        </div>
      )}

      {/* TAB 2: SHIPPER VIEW */}
      {activeTab === 'SHIPPER_MOBILE' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <div className="lg:col-span-5 flex justify-center">
            {!selectedTrip ? (
              <div className="card-friendly p-6 text-xs text-gray-400">Chưa có chuyến xe nào được phân công.</div>
            ) : (
              <div className="w-full max-w-[385px] bg-gray-900 rounded-[40px] p-3 shadow-2xl border-4 border-gray-800">
                <div className="bg-[#F4FAF6] rounded-[30px] overflow-hidden">
                  <div className="bg-[#0B4E3A] text-white p-4">
                    <div className="flex justify-between text-[11px] text-emerald-200">
                      <span>ỨNG DỤNG TÀI XẾ PIGIT</span>
                      <span>{selectedTrip.tripDate}</span>
                    </div>
                    <select
                      value={selectedTrip.tripId}
                      onChange={(e) => setSelectedTripId(Number(e.target.value))}
                      className="mt-1 bg-white/15 text-white font-extrabold text-sm rounded-xl px-2.5 py-1.5 w-full outline-none"
                    >
                      {trips.map((t) => (
                        <option key={t.tripId} value={t.tripId} className="text-gray-900">
                          Chuyến {t.tripCode} · {t.shipperName}
                        </option>
                      ))}
                    </select>
                    <p className="text-xs text-emerald-200 mt-1">Tiền công chuyến: {formatVND(selectedTrip.paymentAmount)}</p>
                  </div>

                  <div className="p-4 space-y-3 text-xs">
                    <span className="font-extrabold text-gray-500 uppercase block text-[10px]">
                      Thứ tự các trại cần giao ({selectedTrip.stops.length} điểm):
                    </span>

                    {selectedTrip.stops.map((st) => (
                      <div
                        key={st.stopId}
                        onClick={() => {
                          setSelectedStopId(st.stopId);
                          setActualQtyInput(st.orderedQty);
                        }}
                        className={`p-3 rounded-2xl border-2 cursor-pointer ${
                          selectedStop?.stopId === st.stopId ? 'bg-[#EEF8F2] border-[#16A34A]' : 'bg-white border-gray-200'
                        }`}
                      >
                        <div className="flex justify-between items-center">
                          <span className="font-extrabold text-gray-900">Điểm #{st.stopOrder}: {st.customerName}</span>
                          <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                            st.stopStatus === 'DELIVERED' ? 'bg-emerald-100 text-emerald-800' :
                            st.stopStatus === 'MISMATCH_QTY' ? 'bg-amber-100 text-amber-800' :
                            st.stopStatus === 'FAILED' ? 'bg-rose-100 text-rose-700' :
                            'bg-sky-100 text-sky-800'
                          }`}>
                            {stopStatusText[st.stopStatus] || st.stopStatus}
                          </span>
                        </div>
                        <p className="text-[11px] text-gray-500 mt-0.5">{st.address} · {st.phone}</p>
                        <p className="text-[11px] font-bold text-[#0B4E3A] mt-1">
                          Giao: {st.orderedQty} bao · {st.productSummary}
                        </p>
                      </div>
                    ))}

                    {canUpdateStop && selectedStop && selectedStop.stopStatus === 'PENDING' && (
                      <div className="p-3.5 rounded-2xl bg-white border-2 border-[#DFEDE4] space-y-3">
                        <div className="font-extrabold text-gray-900">
                          Xác nhận giao tại trại: {selectedStop.customerName}
                        </div>

                        <div>
                          <label className="text-[11px] font-bold text-gray-500 block mb-1">Số bao thực giao (nếu giao lệch)</label>
                          <input
                            type="number"
                            min="0"
                            max={selectedStop.orderedQty}
                            value={actualQtyInput}
                            onChange={(e) => setActualQtyInput(Number(e.target.value))}
                            className="w-full px-3 py-2 rounded-xl border-2 border-gray-200 font-bold"
                          />
                        </div>

                        <button
                          onClick={() => handleShipperUpdateStatus('DELIVERED')}
                          className="btn-duo-leaf w-full py-3 text-xs"
                        >
                          Đã giao đủ {selectedStop.orderedQty} bao
                        </button>

                        <div className="grid grid-cols-2 gap-2">
                          <button
                            onClick={() => handleShipperUpdateStatus('MISMATCH_QTY')}
                            className="py-2.5 rounded-xl bg-amber-500 hover:bg-amber-600 text-white font-bold cursor-pointer"
                          >
                            Báo giao lệch
                          </button>
                          <button
                            onClick={() => handleShipperUpdateStatus('FAILED')}
                            className="py-2.5 rounded-xl bg-rose-600 hover:bg-rose-700 text-white font-bold cursor-pointer"
                          >
                            Hẹn giao lại
                          </button>
                        </div>
                      </div>
                    )}
                  </div>
                </div>
              </div>
            )}
          </div>

          <div className="lg:col-span-7 card-friendly p-6 space-y-4">
            {selectedTrip && (
              <>
                <div className="flex items-center gap-3 pb-3 border-b border-gray-100">
                  <AnimatedIcon name="truck" size={32} />
                  <div>
                    <h2 className="heading-friendly text-lg font-extrabold text-gray-900">
                      Tiến độ chuyến xe {selectedTrip.tripCode}
                    </h2>
                    <p className="text-xs text-gray-500">
                      Tài xế {selectedTrip.shipperName} ({selectedTrip.shipperPhone}) · Ngày {selectedTrip.tripDate}
                    </p>
                  </div>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-xs">
                  <div className="p-4 rounded-2xl bg-[#EEF8F2] border border-[#CDE7D7]">
                    <span className="text-gray-500 block">Đã giao thành công</span>
                    <span className="heading-friendly text-xl font-extrabold text-[#15803D] mt-0.5 block">
                      {selectedTrip.stops.filter((s) => s.stopStatus === 'DELIVERED').length} / {selectedTrip.stops.length} điểm
                    </span>
                    <span className="text-[11px] text-emerald-700">Đã tự động vào Sổ chính</span>
                  </div>
                  <div className="p-4 rounded-2xl bg-amber-50 border border-amber-200">
                    <span className="text-amber-800 block">Đơn có chênh lệch</span>
                    <span className="heading-friendly text-xl font-extrabold text-amber-700 mt-0.5 block">
                      {selectedTrip.stops.filter((s) => s.stopStatus === 'MISMATCH_QTY').length} điểm dừng
                    </span>
                    <span className="text-[11px] text-amber-700">Chờ chủ đại lý chốt sổ</span>
                  </div>
                  <div className="p-4 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4]">
                    <span className="text-gray-500 block">Còn chưa giao</span>
                    <span className="heading-friendly text-xl font-extrabold text-gray-900 mt-0.5 block">
                      {selectedTrip.stops.filter((s) => s.stopStatus === 'PENDING').reduce((sum, s) => sum + s.orderedQty, 0)} bao cám
                    </span>
                    <span className="text-[11px] text-gray-500">Đang trên xe giao hàng</span>
                  </div>
                </div>

                <div className="p-4 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4] space-y-2 text-xs text-gray-700 leading-relaxed">
                  <p className="font-bold text-[#0B4E3A]">Tự động đồng bộ sổ sách khi xe giao xong:</p>
                  <p>• Khi tài xế bấm <strong>Đã giao đủ</strong>, hệ thống tự động trừ tồn kho cửa hàng và cộng vào Sổ chính công nợ.</p>
                  <p>• Nếu có bao rách hoặc khách lấy ít hơn dự kiến, đơn chuyển sang mục <strong>Xử lý đơn giao lệch</strong> để chủ đại lý chốt đúng số bao thực nhận.</p>
                </div>
              </>
            )}
          </div>
        </div>
      )}

      {/* TAB 3: DISCREPANCY RESOLUTION */}
      {activeTab === 'DISCREPANCY' && canDispatch && (
        <div className="card-friendly p-6 space-y-5">
          <div className="flex flex-wrap items-center justify-between gap-2 pb-3 border-b border-gray-100">
            <div className="flex items-center gap-2.5">
              <AnimatedIcon name="warning" size={28} />
              <div>
                <h2 className="heading-friendly text-lg font-extrabold text-gray-900">Xác nhận đơn hàng giao chênh lệch số bao</h2>
                <p className="text-xs text-gray-500">Tính tiền theo đúng số bao khách thực nhận và chốt trực tiếp vào Sổ chính.</p>
              </div>
            </div>
          </div>

          {mismatchStops.length === 0 ? (
            <p className="text-xs text-emerald-700 font-bold py-6 text-center">Hiện không có đơn giao lệch nào cần xử lý!</p>
          ) : (
            mismatchStops.map((st) => (
              <div key={st.stopId} className="p-5 rounded-3xl bg-[#F6FBF8] border-2 border-amber-300 grid grid-cols-1 lg:grid-cols-12 gap-6 items-center">
                <div className="lg:col-span-8 space-y-2 text-xs">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-amber-500 text-white">
                      Chênh lệch {st.deliveredQty - st.orderedQty} bao
                    </span>
                    <span className="font-extrabold text-sm text-gray-900">
                      Đơn {st.orderId} · {st.customerName} ({st.address})
                    </span>
                  </div>
                  <p className="text-gray-700">
                    <strong>Mặt hàng:</strong> {st.productSummary} · <strong>Số đặt:</strong> {st.orderedQty} bao · <strong className="text-rose-600">Thực nhận: {st.deliveredQty} bao</strong>
                  </p>
                  <p className="text-amber-900 bg-amber-50 p-3 rounded-2xl border border-amber-200">
                    <strong>Tài xế {st.shipperName} ({st.tripCode}) báo về:</strong> "{st.mismatchNote}"
                  </p>
                </div>

                <div className="lg:col-span-4 space-y-2.5 text-xs">
                  <div className="p-3.5 rounded-2xl bg-white border border-gray-200 flex justify-between items-baseline">
                    <span className="text-gray-500 font-semibold">Tiền tính đúng {st.deliveredQty} bao:</span>
                    <span className="heading-friendly text-lg font-extrabold text-[#0B4E3A]">{formatVND(st.actualAmount)}</span>
                  </div>
                  {isAdmin ? (
                    <button onClick={() => handleResolveMismatch(st)} className="btn-duo-leaf w-full py-3 text-xs">
                      Chốt {st.deliveredQty} bao vào Sổ chính
                    </button>
                  ) : (
                    <p className="text-[11px] text-amber-700 text-center font-semibold">Chỉ chủ đại lý có quyền chốt đơn lệch.</p>
                  )}
                </div>
              </div>
            ))
          )}
        </div>
      )}
    </div>
  );
};

export default LogisticsDeliveryPage;
