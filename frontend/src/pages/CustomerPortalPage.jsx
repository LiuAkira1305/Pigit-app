import React, { useState, useEffect } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  Truck,
  FileText,
  Scale,
  PhoneCall,
  MapPin,
  AlertTriangle,
  CheckCircle2,
  HelpCircle
} from 'lucide-react';
import AnimatedIcon from '../components/common/AnimatedIcon';
import { apiFetch, getCurrentUser } from '../services/api';

const formatVND = (val) => new Intl.NumberFormat('vi-VN').format(Math.round(Number(val) || 0)) + 'đ';

const orderStatusMeta = (status) => {
  switch (status) {
    case 'DELIVERING': return { label: 'Xe đang giao', cls: 'bg-amber-100 text-amber-800', eta: 'Xe tải đang trên đường giao tới trại' };
    case 'DELIVERED': return { label: 'Đã nhận đủ', cls: 'bg-emerald-100 text-emerald-800', eta: 'Đã giao hoàn tất' };
    case 'MISMATCH_QTY': return { label: 'Chờ chốt số bao', cls: 'bg-sky-100 text-sky-800', eta: 'Đang đối chiếu số bao thực nhận' };
    case 'PENDING': return { label: 'Đang chờ xếp xe', cls: 'bg-gray-100 text-gray-700', eta: 'Cửa hàng đang ghép chuyến xe giao' };
    default: return { label: status, cls: 'bg-gray-100 text-gray-700', eta: 'Đang xử lý' };
  }
};

const CustomerPortalPage = () => {
  const [searchParams, setSearchParams] = useSearchParams();
  const currentUser = getCurrentUser();
  const isAdmin = currentUser?.roleCode === 'ADMIN';
  const customerIdParam = searchParams.get('customerId') || '';

  const [activeTab, setActiveTab] = useState('tracking');
  const [profile, setProfile] = useState(null);
  const [orders, setOrders] = useState([]);
  const [repayments, setRepayments] = useState([]);
  const [selectedOrderId, setSelectedOrderId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [toast, setToast] = useState('');
  const [adminCustomerIdInput, setAdminCustomerIdInput] = useState(customerIdParam);

  const triggerToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(''), 3200);
  };

  useEffect(() => {
    const endpoint = isAdmin
      ? (customerIdParam ? `/admin/customers/${customerIdParam}` : null)
      : '/portal/me';

    if (!endpoint) {
      setLoading(false);
      setProfile(null);
      setError('');
      return;
    }

    setLoading(true);
    setError('');
    apiFetch(endpoint)
      .then((data) => {
        const p = data.profile || {};
        const customerId = p.customerId ?? p.customer_id ?? customerIdParam;
        setProfile({
          code: `KH-${String(customerId || 1).padStart(4, '0')}`,
          name: p.fullName || p.full_name || 'Khách hàng',
          phone: p.phone || '',
          address: p.address || p.address_text || '',
          totalPurchased: Number(p.totalPurchased ?? p.total_purchased ?? 0),
          totalPaid: Number(p.totalPaid ?? p.total_paid ?? 0),
          currentDebt: Number(p.currentDebt ?? p.current_debt ?? 0)
        });
        const mappedOrders = (data.orders || []).map((o) => {
          const status = o.orderStatus || o.order_status;
          const meta = orderStatusMeta(status);
          return {
            rawId: o.orderCode || o.order_id || o.orderCode,
            orderId: o.orderCode || (o.order_id ? `ORD-${o.order_id}` : 'ORD-?'),
            tripCode: o.tripCode || o.trip_code || 'Chưa xếp chuyến',
            createdAt: o.orderDate || o.order_date || '',
            status,
            statusLabel: meta.label,
            statusCls: meta.cls,
            eta: meta.eta,
            shipperName: o.shipperName || o.shipper_name || 'Đang phân công',
            shipperPhone: o.shipperPhone || o.shipper_phone || '',
            totalAmount: Number(o.totalAmount ?? o.total_amount ?? 0),
            itemsSummary: o.itemsSummary || o.items_summary || o.note || 'Đơn cám chăn nuôi',
            orderedQty: Number(o.orderedQty ?? o.ordered_qty ?? 0),
            deliveredQty: Number(o.deliveredQty ?? o.delivered_qty ?? 0),
            note: o.note || ''
          };
        });
        setOrders(mappedOrders);
        if (mappedOrders.length > 0) setSelectedOrderId(mappedOrders[0].rawId);
        setRepayments((data.repayments || []).map((r) => ({
          id: r.repaymentCode || (r.ledger_id ? `SC-${r.ledger_id}` : 'TT-?'),
          date: r.transactionDate || r.transaction_date || '',
          amount: Number(r.amount || 0),
          collector: r.collectorName || r.collector_name || 'Cửa hàng',
          note: r.note || 'Thanh toán tiền cám'
        })));
      })
      .catch((err) => setError(err.message || 'Không tải được dữ liệu khách hàng.'))
      .finally(() => setLoading(false));
  }, [isAdmin, customerIdParam]);

  if (isAdmin && !customerIdParam) {
    return (
      <div className="card-friendly p-8 max-w-md space-y-4">
        <h3 className="heading-friendly text-base font-extrabold text-gray-900">Xem cổng khách hàng (Admin)</h3>
        <p className="text-xs text-gray-600">Nhập mã khách hàng để xem hồ sơ, đơn hàng và công nợ. Không dùng /api/portal/me.</p>
        <form
          className="flex gap-2"
          onSubmit={(e) => {
            e.preventDefault();
            const id = String(adminCustomerIdInput || '').trim();
            if (!id) return;
            setSearchParams({ customerId: id });
          }}
        >
          <input
            type="number"
            min="1"
            placeholder="customerId"
            value={adminCustomerIdInput}
            onChange={(e) => setAdminCustomerIdInput(e.target.value)}
            className="flex-1 px-3.5 py-2.5 rounded-xl border-2 border-gray-200 text-xs focus:outline-none focus:border-[#22C55E]"
          />
          <button type="submit" className="btn-duo-soft px-4 py-2.5 text-xs">Xem</button>
        </form>
      </div>
    );
  }

  if (loading) {
    return <div className="card-friendly p-10 text-center text-xs text-gray-500 font-bold">Đang tải cổng tra cứu khách hàng...</div>;
  }

  if (error || !profile) {
    return <div className="card-friendly p-10 text-center text-xs text-rose-600 font-bold">{error || 'Chưa có hồ sơ khách hàng.'}</div>;
  }

  const selectedOrder = orders.find((o) => o.rawId === selectedOrderId) || orders[0] || null;
  const inTransitCount = orders.filter((o) => o.status === 'DELIVERING').length;
  return (
    <div className="flex flex-col gap-6 pb-12 animate-pop">
      {toast && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#0B4E3A] text-white px-5 py-3.5 rounded-2xl shadow-xl border border-emerald-400/30 flex items-center gap-3 text-xs font-bold">
          <CheckCircle2 size={18} className="text-emerald-300 shrink-0" />
          <span>{toast}</span>
        </div>
      )}

      {/* Friendly Customer Header */}
      <div className="bg-gradient-to-br from-[#0B4E3A] via-[#106247] to-[#177857] text-white rounded-[32px] p-6 shadow-soft flex flex-col lg:flex-row lg:items-center justify-between gap-5 border-2 border-[#187D59]">
        <div className="flex items-start sm:items-center gap-4">
          <div className="w-14 h-14 rounded-2xl bg-white/15 flex items-center justify-center shrink-0 border-2 border-white/25">
            <AnimatedIcon name="pig" size={34} />
          </div>
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <span className="px-3 py-0.5 rounded-full text-[11px] font-bold bg-white/15 text-emerald-100 border border-white/15">
                Khách hàng thân thiết · {profile.code}
              </span>
              <span className="text-xs text-emerald-100 font-medium">SĐT: {profile.phone}</span>
            </div>
            <h2 className="heading-friendly text-2xl font-extrabold mt-1 tracking-tight">Xin chào, {profile.name}!</h2>
            <p className="text-xs text-emerald-100/90 mt-0.5 flex items-center gap-1.5">
              <MapPin size={13} />
              <span>{profile.address}</span>
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-4 bg-black/20 rounded-3xl p-4 border border-white/15">
          <div className="pr-3 border-r border-white/15">
            <span className="text-[11px] text-emerald-200 block">Đang nợ cửa hàng</span>
            <span className="heading-friendly text-lg font-extrabold text-amber-300">{formatVND(profile.currentDebt)}</span>
          </div>
          <div className="pr-3 border-r border-white/15">
            <span className="text-[11px] text-emerald-200 block">Đã thanh toán</span>
            <span className="heading-friendly text-lg font-extrabold text-white">{formatVND(profile.totalPaid)}</span>
          </div>
          <div>
            <span className="text-[11px] text-emerald-200 block">Tổng đã mua</span>
            <span className="heading-friendly text-lg font-extrabold text-emerald-300">
              {formatVND(profile.totalPurchased)}
            </span>
          </div>
        </div>
      </div>

      {/* Sub-tabs */}
      <div className="card-friendly p-2 flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-1.5">
          <button
            type="button"
            onClick={() => setActiveTab('tracking')}
            className={`flex items-center gap-2 px-4 py-2.5 rounded-2xl text-xs font-bold transition-all cursor-pointer ${
              activeTab === 'tracking' ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:bg-[#EEF6F2]'
            }`}
          >
            <Truck size={15} />
            <span>Theo dõi chuyến cám</span>
            {inTransitCount > 0 && (
              <span className="px-2 py-0.5 text-[10px] rounded-full bg-amber-400 text-gray-900 font-extrabold">
                {inTransitCount} xe đang tới
              </span>
            )}
          </button>

          <button
            type="button"
            onClick={() => setActiveTab('invoices')}
            className={`flex items-center gap-2 px-4 py-2.5 rounded-2xl text-xs font-bold transition-all cursor-pointer ${
              activeTab === 'invoices' ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:bg-[#EEF6F2]'
            }`}
          >
            <FileText size={15} />
            <span>Hóa đơn mua cám</span>
          </button>

          <button
            type="button"
            onClick={() => setActiveTab('debt')}
            className={`flex items-center gap-2 px-4 py-2.5 rounded-2xl text-xs font-bold transition-all cursor-pointer ${
              activeTab === 'debt' ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:bg-[#EEF6F2]'
            }`}
          >
            <Scale size={15} />
            <span>Sổ công nợ &amp; Lịch sử trả tiền</span>
          </button>

          <button
            type="button"
            onClick={() => setActiveTab('support')}
            className={`flex items-center gap-2 px-4 py-2.5 rounded-2xl text-xs font-bold transition-all cursor-pointer ${
              activeTab === 'support' ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:bg-[#EEF6F2]'
            }`}
          >
            <HelpCircle size={15} />
            <span>Đặt cám &amp; Hỗ trợ</span>
          </button>
        </div>

        <a href="tel:0905214387" className="btn-duo-soft px-3.5 py-2 text-xs">
          <PhoneCall size={14} className="text-[#16A34A]" />
          <span>Gọi đại lý: 0905.214.387</span>
        </a>
      </div>

      {/* TAB 1: TRACKING */}
      {activeTab === 'tracking' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          <div className="lg:col-span-5 flex flex-col gap-4">
            <div className="card-friendly p-5">
              <div className="flex items-center justify-between mb-4">
                <div>
                  <h3 className="heading-friendly text-lg font-extrabold text-gray-900">Đơn đặt cám của bạn</h3>
                  <p className="text-xs text-gray-500">Chạm vào đơn để xem trạng thái xe giao hàng</p>
                </div>
                <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-emerald-50 text-[#0B4E3A]">{orders.length} đơn</span>
              </div>

              {orders.length === 0 ? (
                <p className="text-xs text-gray-400 italic py-6 text-center">Chưa có đơn đặt cám nào.</p>
              ) : (
                <div className="flex flex-col gap-3">
                  {orders.map((ord) => (
                    <button
                      key={ord.rawId}
                      type="button"
                      onClick={() => setSelectedOrderId(ord.rawId)}
                      className={`w-full text-left p-4 rounded-2xl border-2 transition-all cursor-pointer ${
                        selectedOrder?.rawId === ord.rawId ? 'border-[#16A34A] bg-[#EEF8F2] shadow-sm' : 'border-gray-100 hover:border-emerald-200 bg-[#FAFCFB]'
                      }`}
                    >
                      <div className="flex items-center justify-between">
                        <span className="text-xs font-extrabold text-[#0B4E3A]">{ord.orderId}</span>
                        <span className={`px-2.5 py-0.5 rounded-full text-[11px] font-bold ${ord.statusCls}`}>{ord.statusLabel}</span>
                      </div>
                      <p className="text-xs font-bold text-gray-800 mt-1.5">{ord.itemsSummary}</p>
                      <div className="flex items-center justify-between mt-3 pt-2.5 border-t border-gray-200/60 text-[11px] text-gray-500">
                        <span>Chuyến: <strong className="text-gray-700">{ord.tripCode}</strong></span>
                        <span className="font-extrabold text-gray-900">{formatVND(ord.totalAmount)}</span>
                      </div>
                    </button>
                  ))}
                </div>
              )}
            </div>
          </div>

          <div className="lg:col-span-7 flex flex-col gap-5">
            {selectedOrder && (
              <div className="card-friendly p-6 flex flex-col gap-5">
                <div className="flex flex-wrap items-start justify-between gap-4 pb-4 border-b border-gray-100">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="text-xs font-bold text-emerald-700 bg-emerald-50 px-2.5 py-1 rounded-xl">Đơn {selectedOrder.orderId}</span>
                      <span className="text-xs text-gray-500">{selectedOrder.createdAt}</span>
                    </div>
                    <h3 className="heading-friendly text-xl font-extrabold text-gray-900 mt-1.5">{selectedOrder.eta}</h3>
                  </div>
                  <div className="text-right">
                    <span className="text-xs text-gray-400 block">Thành tiền đơn này</span>
                    <span className="heading-friendly text-2xl font-extrabold text-[#0B4E3A]">{formatVND(selectedOrder.totalAmount)}</span>
                  </div>
                </div>

                <div className="bg-[#F5FAF7] rounded-2xl p-4 border-2 border-[#DFEDE4] flex flex-wrap items-center justify-between gap-4">
                  <div className="flex items-center gap-3.5">
                    <div className="w-12 h-12 rounded-2xl bg-white border border-[#DFEDE4] flex items-center justify-center">
                      <AnimatedIcon name="truck" size={30} />
                    </div>
                    <div>
                      <span className="text-[11px] font-bold text-emerald-800 block">Tài xế phụ trách giao</span>
                      <p className="text-sm font-extrabold text-gray-900">{selectedOrder.shipperName} · Chuyến {selectedOrder.tripCode}</p>
                      <span className="text-xs text-gray-500">Điện thoại: {selectedOrder.shipperPhone}</span>
                    </div>
                  </div>
                  <a href={`tel:${selectedOrder.shipperPhone}`} className="btn-duo-leaf px-4 py-2.5 text-xs">
                    <PhoneCall size={14} />
                    <span>Gọi cho tài xế</span>
                  </a>
                </div>

                {selectedOrder.note && (
                  <div className="bg-amber-50 border border-amber-200 rounded-2xl p-3.5 text-xs text-amber-900 flex items-start gap-2.5">
                    <AlertTriangle size={16} className="text-amber-600 shrink-0 mt-0.5" />
                    <div>
                      <strong className="font-extrabold block">Ghi chú đơn hàng:</strong>
                      <span>{selectedOrder.note}</span>
                    </div>
                  </div>
                )}
              </div>
            )}
          </div>
        </div>
      )}

      {/* TAB 2: INVOICES */}
      {activeTab === 'invoices' && (
        <div className="card-friendly p-6 flex flex-col gap-5">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div>
              <h3 className="heading-friendly text-lg font-extrabold text-gray-900">Lịch sử hóa đơn mua cám</h3>
              <p className="text-xs text-gray-500">Hiển thị chính xác dữ liệu đơn hàng thuộc tài khoản của bạn.</p>
            </div>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-gray-100 text-[11px] font-extrabold text-gray-400 uppercase">
                  <th className="py-3 px-3">Mã đơn</th>
                  <th className="py-3 px-3">Ngày đặt</th>
                  <th className="py-3 px-3">Mặt hàng cám</th>
                  <th className="py-3 px-3 text-center">Thực nhận / Đặt</th>
                  <th className="py-3 px-3 text-right">Thành tiền</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100 text-xs">
                {orders.map((ord) => (
                  <tr key={ord.rawId} className="hover:bg-[#F8FCFA]">
                    <td className="py-3.5 px-3">
                      <span className="font-extrabold text-[#0B4E3A] block">{ord.orderId}</span>
                      <span className="text-[11px] text-gray-500">{ord.statusLabel}</span>
                    </td>
                    <td className="py-3.5 px-3 text-gray-600">{ord.createdAt}</td>
                    <td className="py-3.5 px-3 font-medium text-gray-800">{ord.itemsSummary}</td>
                    <td className="py-3.5 px-3 text-center">
                      <span className={`px-2.5 py-1 rounded-full text-[11px] font-bold ${
                        ord.orderedQty === ord.deliveredQty ? 'bg-emerald-50 text-[#15803D]' : 'bg-amber-100 text-amber-800'
                      }`}>
                        {ord.deliveredQty}/{ord.orderedQty} bao
                      </span>
                    </td>
                    <td className="py-3.5 px-3 text-right font-extrabold text-gray-900">{formatVND(ord.totalAmount)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* TAB 3: DEBT */}
      {activeTab === 'debt' && (
        <div className="flex flex-col gap-6">
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-5">
            <div className="card-friendly p-5 flex items-center justify-between">
              <div>
                <span className="text-xs text-gray-500 font-bold">Tổng tiền cám đã lấy</span>
                <p className="heading-friendly text-2xl font-extrabold text-gray-900 mt-1">{formatVND(profile.totalPurchased)}</p>
              </div>
              <AnimatedIcon name="package" size={32} />
            </div>
            <div className="card-friendly p-5 flex items-center justify-between">
              <div>
                <span className="text-xs text-gray-500 font-bold">Tổng tiền đã thanh toán</span>
                <p className="heading-friendly text-2xl font-extrabold text-[#15803D] mt-1">{formatVND(profile.totalPaid)}</p>
                <span className="text-[11px] text-gray-500 mt-1 block">{repayments.length} phiếu thu xác nhận</span>
              </div>
              <AnimatedIcon name="coin" size={32} />
            </div>
            <div className="bg-gradient-to-br from-[#0B4E3A] to-[#136B4E] text-white rounded-3xl p-5 shadow-soft">
              <div className="flex items-center justify-between">
                <span className="text-xs text-emerald-100 font-bold">Còn đang nợ lại</span>
              </div>
              <p className="heading-friendly text-2xl font-extrabold text-amber-300 mt-1">{formatVND(profile.currentDebt)}</p>
              <span className="text-[11px] text-emerald-100 mt-1.5 block">Đối chiếu theo Sổ chính cửa hàng</span>
            </div>
          </div>

          <div className="card-friendly p-6">
            <h3 className="heading-friendly text-lg font-extrabold text-gray-900 mb-1">Lịch sử các lần trả tiền cám</h3>
            <p className="text-xs text-gray-500 mb-4">Mọi khoản tiền mặt hoặc chuyển khoản đã chốt vào Sổ chính</p>
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="border-b border-gray-100 text-[11px] font-extrabold text-gray-400 uppercase">
                    <th className="py-3 px-3">Mã Sổ chính</th>
                    <th className="py-3 px-3">Ngày trả</th>
                    <th className="py-3 px-3">Người ghi nhận</th>
                    <th className="py-3 px-3">Nội dung</th>
                    <th className="py-3 px-3 text-right">Số tiền đã trả</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100 text-xs">
                  {repayments.map((rep) => (
                    <tr key={rep.id} className="hover:bg-[#F8FCFA]">
                      <td className="py-3.5 px-3 font-extrabold text-[#0B4E3A]">{rep.id}</td>
                      <td className="py-3.5 px-3 text-gray-600">{rep.date}</td>
                      <td className="py-3.5 px-3 text-gray-700">{rep.collector}</td>
                      <td className="py-3.5 px-3 text-gray-500">{rep.note}</td>
                      <td className="py-3.5 px-3 text-right font-extrabold text-[#15803D]">-{formatVND(rep.amount)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {/* TAB 4: SUPPORT */}
      {activeTab === 'support' && (
        <div className="card-friendly p-8 flex flex-col items-center text-center max-w-2xl mx-auto my-2">
          <div className="w-20 h-20 rounded-3xl bg-[#EEF8F2] border-2 border-[#CDE7D7] flex items-center justify-center mb-4 animate-float">
            <AnimatedIcon name="wave" size={44} />
          </div>
          <h3 className="heading-friendly text-2xl font-extrabold text-gray-900">Cần đặt cám gấp hoặc hỗ trợ giao hàng?</h3>
          <p className="text-xs sm:text-sm text-gray-600 mt-2 leading-relaxed max-w-lg">
            Đại lý Pigit luôn sẵn sàng ghép chuyến xe giao tận trại trong buổi sáng khi đàn heo vào giai đoạn thúc xuất chuồng.
          </p>
          <div className="bg-[#F6FBF8] border-2 border-[#DFEDE4] rounded-3xl p-5 w-full mt-6 text-left flex flex-col sm:flex-row items-center justify-between gap-4">
            <div>
              <span className="text-sm font-extrabold text-[#0B4E3A] block">Liên hệ trực tiếp anh Nguyễn Văn Phúc (Chủ đại lý)</span>
              <span className="text-xs text-gray-600">Hỗ trợ báo giá sỉ, xếp lịch xe tải và đối chiếu công nợ nhanh chóng.</span>
            </div>
            <button
              onClick={() => triggerToast('Đã ghi nhận yêu cầu gọi lại từ đại lý Pigit!')}
              className="btn-duo-leaf px-5 py-3 text-xs shrink-0"
            >
              <PhoneCall size={15} />
              <span>Gọi 0905.214.387</span>
            </button>
          </div>
        </div>
      )}
    </div>
  );
};

export default CustomerPortalPage;
