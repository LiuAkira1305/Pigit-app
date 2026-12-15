import React, { useState, useEffect } from 'react';
import {
  UserCheck,
  CheckCircle2,
  Plus,
  Minus,
  Trash2,
  Truck,
  Store,
  Send,
  Search
} from 'lucide-react';
import AnimatedIcon from '../components/common/AnimatedIcon';
import { apiFetch } from '../services/api';

const formatVND = (val) => new Intl.NumberFormat('vi-VN').format(Math.round(Number(val) || 0)) + 'đ';

const PosDraftOrderPage = () => {
  const [customers, setCustomers] = useState([]);
  const [products, setProducts] = useState([]);
  const [selectedCustomer, setSelectedCustomer] = useState(null);
  const [cart, setCart] = useState([]);
  const [deliveryMode, setDeliveryMode] = useState('COUNTER_PICKUP');
  /** immediate = chốt ngay; draft = lưu nháp chờ Admin (khi Admin đi vắng) */
  const [counterCommitMode, setCounterCommitMode] = useState('immediate');
  const [cashDeposit, setCashDeposit] = useState(0);
  const [orderNote, setOrderNote] = useState('Khách lấy cám cho lứa heo đang nuôi');
  const [searchProd, setSearchProd] = useState('');
  const [toast, setToast] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const triggerToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(''), 3500);
  };

  useEffect(() => {
    Promise.all([apiFetch('/customers'), apiFetch('/inventory/overview')])
      .then(([custRes, invRes]) => {
        setCustomers(custRes || []);
        if (custRes?.length) setSelectedCustomer(custRes[0]);
        const prods = invRes?.products || [];
        setProducts(prods);
        if (prods.length) setCart([{ ...prods[0], qty: 10 }]);
      })
      .catch((err) => triggerToast(err.message));
  }, []);

  const addToCart = (prod) => {
    const existing = cart.find((i) => i.product_id === prod.product_id);
    if (existing) {
      setCart(cart.map((i) => (i.product_id === prod.product_id ? { ...i, qty: i.qty + 5 } : i)));
    } else {
      setCart([...cart, { ...prod, qty: 10 }]);
    }
  };

  const updateQty = (id, nextQty) => {
    if (nextQty <= 0) {
      setCart(cart.filter((i) => i.product_id !== id));
    } else {
      setCart(cart.map((i) => (i.product_id === id ? { ...i, qty: nextQty } : i)));
    }
  };

  const getTierDiscount = (tier) => {
    if ((tier || '').includes('Đại lý')) return 6.0;
    if ((tier || '').includes('vệ tinh')) return 3.5;
    return 0;
  };

  const getVolDiscount = (qty) => {
    if (qty >= 100) return 25000;
    if (qty >= 50) return 18000;
    if (qty >= 20) return 10000;
    return 0;
  };

  const tierPct = getTierDiscount(selectedCustomer?.tier);

  const getUnitSnapshotPrice = (prod, qty) => {
    const afterTier = Number(prod.sale_price) * (1 - tierPct / 100);
    return Math.max(Number(prod.import_price), Math.round(afterTier - getVolDiscount(qty)));
  };

  const totalBags = cart.reduce((sum, i) => sum + i.qty, 0);
  const totalWeightKg = cart.reduce((sum, i) => sum + i.qty * Number(i.unit_weight_kg || 25), 0);
  const subTotalAmount = cart.reduce((sum, i) => sum + i.qty * getUnitSnapshotPrice(i, i.qty), 0);
  const newCreditDebt = Math.max(0, subTotalAmount - Number(cashDeposit));

  const currentDebt = Number(selectedCustomer?.current_debt || 0);
  const projectedBalance = currentDebt + newCreditDebt;

  const paymentLabel =
    Number(cashDeposit) <= 0
      ? 'Mua nợ'
      : Number(cashDeposit) >= subTotalAmount
        ? 'Trả đủ tiền mặt'
        : 'Trả một phần';

  const handleStageOrder = async () => {
    if (!selectedCustomer || cart.length === 0) return;
    setSubmitting(true);
    try {
      const summaryText = cart.map((i) => `${i.qty} bao ${i.product_code}`).join(' · ');
      if (deliveryMode === 'COUNTER_PICKUP') {
        const payload = {
          customerId: selectedCustomer.customer_id,
          cashAmount: Math.max(0, Number(cashDeposit) || 0),
          note: `${summaryText}${orderNote ? ' — ' + orderNote : ''}`,
          items: cart.map((i) => ({
            productId: i.product_id,
            qty: i.qty,
            unitPrice: getUnitSnapshotPrice(i, i.qty)
          }))
        };
        if (counterCommitMode === 'draft') {
          const res = await apiFetch('/orders/counter-sale-drafts', {
            method: 'POST',
            body: JSON.stringify(payload)
          });
          triggerToast(res.message || `Đã lưu nháp bán tại quầy #DN-${res.draftId}`);
        } else {
          const res = await apiFetch('/orders/counter-sale', {
            method: 'POST',
            body: JSON.stringify(payload)
          });
          const remain = res.remainingDebtAfter != null ? formatVND(res.remainingDebtAfter) : null;
          triggerToast(
            res.message ||
              `Bán tại quầy (${paymentLabel}) thành công` +
                (remain ? ` · Còn nợ: ${remain}` : '')
          );
          const custRes = await apiFetch('/customers');
          setCustomers(custRes || []);
          if (custRes?.length && selectedCustomer) {
            setSelectedCustomer(
              custRes.find((c) => c.customer_id === selectedCustomer.customer_id) || custRes[0]
            );
          }
        }
      } else {
        const res = await apiFetch('/logistics/orders', {
          method: 'POST',
          body: JSON.stringify({
            customerId: selectedCustomer.customer_id,
            note: `${summaryText}${orderNote ? ' — ' + orderNote : ''}`,
            items: cart.map((i) => ({
              productId: i.product_id,
              qty: i.qty,
              unitPrice: getUnitSnapshotPrice(i, i.qty)
            }))
          })
        });
        triggerToast(res.message);
      }
      setCart([]);
      setCashDeposit(0);
    } catch (err) {
      triggerToast(err.message);
    } finally {
      setSubmitting(false);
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

      <div className="bg-[#EAF7EF] border-2 border-[#CDE7D7] rounded-3xl px-5 py-3.5 flex items-center gap-3">
        <AnimatedIcon name="sparkles" size={26} />
        <p className="text-xs text-gray-700 leading-relaxed">
          <strong className="text-[#0B4E3A]">Bán tại quầy:</strong> trừ kho ngay · luôn ghi <strong>DEBT</strong> (sản lượng mua) · có tiền mặt thì ghi thêm <strong>PAYMENT</strong>.
          Đơn giao xe tải chuyển sang <strong>Điều phối giao hàng</strong>.
        </p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        <div className="lg:col-span-7 space-y-5">
          <div className="card-friendly p-5 space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="heading-friendly text-base font-extrabold text-gray-900 flex items-center gap-2">
                <UserCheck size={18} className="text-[#16A34A]" /> Chọn khách hàng mua cám
              </h2>
              <span className="text-[11px] font-bold text-emerald-700">{customers.length} khách hàng</span>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              {customers.map((c) => {
                const isSelected = selectedCustomer?.customer_id === c.customer_id;
                return (
                  <div
                    key={c.customer_id}
                    onClick={() => setSelectedCustomer(c)}
                    className={`p-3.5 rounded-2xl border-2 cursor-pointer transition-all ${
                      isSelected ? 'bg-[#EEF8F2] border-[#16A34A] shadow-sm' : 'bg-white border-gray-200 hover:border-emerald-300'
                    }`}
                  >
                    <div className="flex items-center justify-between">
                      <span className="font-extrabold text-xs text-gray-900">{c.full_name}</span>
                      <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-emerald-100 text-[#0B4E3A]">
                        {c.tier}
                      </span>
                    </div>
                    <p className="text-[11px] text-gray-500 mt-0.5">{c.phone} · {c.address_text}</p>
                    <div className="flex justify-between text-[11px] mt-2 pt-1.5 border-t border-gray-200/60">
                      <span className="text-gray-500">Đang nợ: <strong className="text-gray-800">{formatVND(c.current_debt)}</strong></span>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>

          <div className="card-friendly p-5 space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h2 className="heading-friendly text-base font-extrabold text-gray-900">Chọn mặt hàng cám trong kho</h2>
              <div className="relative w-56">
                <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" />
                <input
                  type="text"
                  placeholder="Tìm mã cám CP, Cargill..."
                  value={searchProd}
                  onChange={(e) => setSearchProd(e.target.value)}
                  className="w-full pl-8 pr-3 py-1.5 rounded-xl border-2 border-gray-200 text-xs focus:outline-none focus:border-[#22C55E]"
                />
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              {products
                .filter((p) => (p.product_name || '').toLowerCase().includes(searchProd.toLowerCase()) || (p.product_code || '').toLowerCase().includes(searchProd.toLowerCase()))
                .map((p) => (
                  <div
                    key={p.product_id}
                    onClick={() => addToCart(p)}
                    className="p-4 rounded-2xl border-2 border-[#E3EFE7] border-b-4 hover:border-[#22C55E] hover:bg-[#F7FCF9] transition-all cursor-pointer flex flex-col justify-between group"
                  >
                    <div>
                      <div className="flex items-center justify-between">
                        <span className="px-2.5 py-0.5 rounded-lg bg-[#EEF6F2] text-[#0B4E3A] text-[11px] font-extrabold">
                          {p.product_code} · {p.unit_weight_kg}kg
                        </span>
                        <span className="text-xs font-bold text-emerald-700">Còn {p.home_stock} bao</span>
                      </div>
                      <h3 className="text-xs font-extrabold text-gray-900 mt-2">{p.product_name}</h3>
                    </div>
                    <div className="mt-3 pt-2 border-t border-gray-100 flex items-center justify-between">
                      <span className="text-xs font-extrabold text-gray-900">{formatVND(p.sale_price)}/bao</span>
                      <span className="text-[11px] font-extrabold text-[#16A34A] flex items-center gap-1">
                        <Plus size={14} strokeWidth={2.5} /> Thêm vào đơn
                      </span>
                    </div>
                  </div>
                ))}
            </div>
          </div>
        </div>

        {/* Right Cart */}
        <div className="lg:col-span-5 card-friendly p-5 space-y-4">
          <div className="flex items-center justify-between pb-3 border-b border-gray-100">
            <div className="flex items-center gap-2.5">
              <AnimatedIcon name="package" size={28} />
              <div>
                <span className="text-[11px] text-emerald-700 font-bold block">Phiếu đang lập</span>
                <h2 className="heading-friendly text-lg font-extrabold text-gray-900 leading-tight">{selectedCustomer?.full_name || 'Chưa chọn'}</h2>
              </div>
            </div>
            <span className="px-3 py-1 rounded-full text-xs font-extrabold bg-[#EEF6F2] text-[#0B4E3A]">
              {totalBags} bao ({totalWeightKg.toLocaleString('vi-VN')} kg)
            </span>
          </div>

          <div className="grid grid-cols-2 gap-2 bg-[#F4FAF6] p-1.5 rounded-2xl border-2 border-[#DFEDE4]">
            <button type="button" onClick={() => setDeliveryMode('COUNTER_PICKUP')} className={`py-2 px-3 rounded-xl text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer ${deliveryMode === 'COUNTER_PICKUP' ? 'bg-[#0B4E3A] text-white' : 'text-gray-600'}`}>
              <Store size={15} /> Lấy tại quầy
            </button>
            <button type="button" onClick={() => setDeliveryMode('TRUCK_DELIVERY')} className={`py-2 px-3 rounded-xl text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer ${deliveryMode === 'TRUCK_DELIVERY' ? 'bg-[#0B4E3A] text-white' : 'text-gray-600'}`}>
              <Truck size={15} /> Giao xe tải
            </button>
          </div>

          {deliveryMode === 'COUNTER_PICKUP' && (
            <div className="grid grid-cols-2 gap-2 bg-white p-1.5 rounded-2xl border-2 border-[#DFEDE4]">
              <button
                type="button"
                onClick={() => setCounterCommitMode('immediate')}
                className={`py-2 px-2 rounded-xl text-[11px] font-bold cursor-pointer ${counterCommitMode === 'immediate' ? 'bg-emerald-700 text-white' : 'text-gray-600'}`}
              >
                Chốt ngay (trừ kho)
              </button>
              <button
                type="button"
                onClick={() => setCounterCommitMode('draft')}
                className={`py-2 px-2 rounded-xl text-[11px] font-bold cursor-pointer ${counterCommitMode === 'draft' ? 'bg-amber-600 text-white' : 'text-gray-600'}`}
              >
                Lưu nháp chờ Admin
              </button>
            </div>
          )}

          <div className="space-y-2.5 max-h-60 overflow-y-auto pr-1">
            {cart.length === 0 ? (
              <p className="text-center py-6 text-xs text-gray-400">Chạm vào mặt hàng bên trái để thêm vào đơn.</p>
            ) : cart.map((item) => {
              const snapPrice = getUnitSnapshotPrice(item, item.qty);
              return (
                <div key={item.product_id} className="p-3 rounded-2xl bg-[#F7FBF8] border border-[#DFEDE4] flex items-center justify-between text-xs">
                  <div className="min-w-0 pr-2">
                    <p className="font-bold text-gray-900 truncate">{item.product_name}</p>
                    <p className="text-[11px] text-emerald-700 font-semibold">Giá tính: {formatVND(snapPrice)}/bao</p>
                  </div>
                  <div className="flex items-center gap-1.5 shrink-0">
                    <button onClick={() => updateQty(item.product_id, item.qty - 5)} className="w-7 h-7 rounded-xl bg-white border border-gray-200 flex items-center justify-center cursor-pointer"><Minus size={13} /></button>
                    <input type="number" value={item.qty} onChange={(e) => updateQty(item.product_id, Number(e.target.value))} className="w-14 text-center py-1 rounded-xl border border-gray-200 font-extrabold bg-white" />
                    <button onClick={() => updateQty(item.product_id, item.qty + 5)} className="w-7 h-7 rounded-xl bg-white border border-gray-200 flex items-center justify-center cursor-pointer"><Plus size={13} /></button>
                    <button onClick={() => updateQty(item.product_id, 0)} className="text-gray-400 hover:text-rose-600 ml-1 cursor-pointer"><Trash2 size={14} /></button>
                  </div>
                </div>
              );
            })}
          </div>

          <div className="grid grid-cols-2 gap-3 pt-2 border-t border-gray-100 text-xs">
            <div>
              <label className="block font-bold text-gray-700 mb-1">Khách trả trước (đ)</label>
              <input type="number" step="500000" min="0" value={cashDeposit} onChange={(e) => setCashDeposit(e.target.value)} className="w-full px-3 py-2 rounded-xl border-2 border-gray-200 font-bold text-emerald-700" />
            </div>
            <div>
              <label className="block font-bold text-gray-700 mb-1">Ghi chú</label>
              <input type="text" value={orderNote} onChange={(e) => setOrderNote(e.target.value)} className="w-full px-3 py-2 rounded-xl border-2 border-gray-200" />
            </div>
          </div>

          <div className="p-4 rounded-2xl border-2 text-xs space-y-2 bg-[#EEF8F2] border-[#CDE7D7] text-gray-800">
            <div className="flex items-center justify-between font-bold">
              <span className="flex items-center gap-2"><AnimatedIcon name="check" size={20} /> Công nợ sau đơn</span>
            </div>
            <div className="flex justify-between text-[11px]"><span>Đang nợ:</span><span className="font-bold">{formatVND(currentDebt)}</span></div>
            <div className="flex justify-between text-[11px]"><span>Ghi nợ thêm đơn này:</span><span className="font-bold text-[#0B4E3A]">+{formatVND(newCreditDebt)}</span></div>
            <div className="flex justify-between pt-1.5 border-t border-gray-300/60 font-extrabold text-xs">
              <span>Tổng nợ sau đơn:</span>
              <span className="text-gray-900">{formatVND(projectedBalance)}</span>
            </div>
          </div>

          <button
            onClick={handleStageOrder}
            disabled={
              submitting ||
              cart.length === 0
            }
            className="btn-duo-leaf w-full py-3.5 text-xs disabled:opacity-60"
          >
            <Send size={15} />
            {deliveryMode === 'COUNTER_PICKUP'
              ? counterCommitMode === 'draft'
                ? `Lưu nháp chờ Admin · ${paymentLabel}`
                : `Chốt bán tại quầy · ${paymentLabel} (nợ thêm ${formatVND(newCreditDebt)})`
              : `Tạo đơn giao xe tải (${totalBags} bao)`}
          </button>
        </div>
      </div>
    </div>
  );
};

export default PosDraftOrderPage;
