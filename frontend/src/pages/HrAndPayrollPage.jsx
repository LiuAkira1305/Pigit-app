import React, { useState, useEffect, useCallback } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  Clock,
  Users,
  Calculator,
  CheckCircle2,
  Truck
} from 'lucide-react';
import AnimatedIcon from '../components/common/AnimatedIcon';
import { apiFetch, getCurrentUser } from '../services/api';

const formatVND = (val) => new Intl.NumberFormat('vi-VN').format(Math.round(Number(val) || 0)) + 'đ';

const HrAndPayrollPage = () => {
  const user = getCurrentUser();
  const isAdmin = user?.roleCode === 'ADMIN';
  const isShipper = user?.roleCode === 'SHIPPER';

  const [searchParams, setSearchParams] = useSearchParams();
  const defaultTab = isShipper ? 'SHIPPER_RATES' : 'PAYROLL';
  const [activeTab, setActiveTab] = useState(searchParams.get('tab') || defaultTab);

  useEffect(() => {
    const t = searchParams.get('tab');
    if (t) setActiveTab(t);
  }, [searchParams]);

  const switchTab = (tab) => {
    setActiveTab(tab);
    setSearchParams({ tab });
  };

  const [employees, setEmployees] = useState([]);
  const [selectedPayrollId, setSelectedPayrollId] = useState(null);
  const [timesheets, setTimesheets] = useState([]);
  const [shipperTrips, setShipperTrips] = useState([]);
  const [staffOptions, setStaffOptions] = useState([]);
  const [toast, setToast] = useState('');

  const [checkInForm, setCheckInForm] = useState({
    userId: '',
    morning: true,
    afternoon: true,
    otHours: 0,
    farmId: '',
    note: 'Đủ ca làm việc trong ngày'
  });

  const triggerToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(''), 3500);
  };

  const loadData = useCallback(async () => {
    try {
      const data = await apiFetch('/hr/overview');
      const mappedEmps = (data.payrolls || []).map((p) => ({
        payrollId: p.payroll_id,
        userId: p.user_id,
        code: `NV-${String(p.user_id).padStart(3, '0')}`,
        name: p.full_name,
        roleLabel: p.role_name,
        phone: p.phone,
        assignedFarms: p.assigned_farms ? p.assigned_farms.split(', ') : ['Cửa hàng chính'],
        farmCount: Number(p.farm_count || 0),
        salaryType: p.salary_type,
        baseRate: Number(p.base_rate || 0),
        effectiveFrom: p.effective_from || '',
        workDays: Number(p.total_work_days || 0),
        workHours: Number(p.total_hours || 0),
        otHours: Number(p.total_overtime_hours || 0),
        calculatedAmount: Number(p.calculated_amount || 0),
        adjustmentAmount: Number(p.adjustment_amount || 0),
        adjustmentNote: p.adjustment_note || 'Không có ghi chú thêm',
        finalAmount: Number(p.final_amount || 0),
        payrollStatus: p.status,
        payMonth: p.pay_month,
        payYear: p.pay_year
      }));

      const mappedTs = (data.timesheets || []).map((ts) => ({
        id: ts.timesheet_id,
        empName: ts.emp_name,
        workDate: ts.work_date,
        morning: Boolean(ts.morning_worked),
        afternoon: Boolean(ts.afternoon_worked),
        otHours: Number(ts.overtime_hours || 0),
        farmName: ts.farm_name,
        anomaly: (!ts.morning_worked || !ts.afternoon_worked) || Number(ts.overtime_hours || 0) >= 4,
        note: ts.note || ''
      }));

      const mappedTrips = (data.shipperTrips || []).map((t) => ({
        tripId: t.trip_id,
        tripCode: t.trip_code,
        shipperName: t.shipper_name,
        route: `${t.stop_count || 0} điểm giao hàng`,
        tripDate: t.trip_date,
        paymentAmount: Number(t.payment_amount || 0),
        paymentStatus: t.payment_status
      }));

      setEmployees(mappedEmps);
      setTimesheets(mappedTs);
      setShipperTrips(mappedTrips);
      setStaffOptions(data.staffOptions || []);

      if (mappedEmps.length > 0) {
        setSelectedPayrollId((prev) => (prev && mappedEmps.some((e) => e.payrollId === prev) ? prev : mappedEmps[0].payrollId));
      }
      if (data.staffOptions?.length > 0) {
        setCheckInForm((prev) => ({ ...prev, userId: prev.userId || String(data.staffOptions[0].user_id) }));
      }
    } catch (err) {
      triggerToast(err.message || 'Không tải được dữ liệu nhân sự.');
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const selectedEmp = employees.find((e) => e.payrollId === selectedPayrollId) || employees[0] || null;

  const handleSelfAttendanceSubmit = async (e) => {
    e.preventDefault();
    try {
      const res = await apiFetch('/hr/timesheets', {
        method: 'POST',
        body: JSON.stringify({
          userId: checkInForm.userId ? Number(checkInForm.userId) : null,
          morning: checkInForm.morning,
          afternoon: checkInForm.afternoon,
          otHours: Number(checkInForm.otHours || 0),
          farmId: checkInForm.farmId ? Number(checkInForm.farmId) : null,
          note: checkInForm.note
        })
      });
      triggerToast(res.message || 'Đã lưu chấm công hôm nay!');
      await loadData();
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const handleFinalizePayroll = async (emp) => {
    try {
      const res = await apiFetch(`/hr/payrolls/${emp.payrollId}/finalize`, { method: 'POST' });
      triggerToast(res.message || `Đã chốt phiếu lương cho ${emp.name}!`);
      await loadData();
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const handlePayShipperTrip = async (tripId) => {
    try {
      const res = await apiFetch(`/hr/trips/${tripId}/pay`, { method: 'POST' });
      triggerToast(res.message || 'Đã thanh toán tiền chuyến cho tài xế!');
      await loadData();
    } catch (err) {
      triggerToast(err.message);
    }
  };

  const totalShipperIncome = shipperTrips.reduce((s, t) => s + t.paymentAmount, 0);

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
          {!isShipper && (
            <>
              <button
                onClick={() => switchTab('PAYROLL')}
                className={`px-3.5 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
                  activeTab === 'PAYROLL' ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:bg-[#EEF6F2]'
                }`}
              >
                <Calculator size={15} />
                <span>Bảng lương &amp; Phiếu lương</span>
              </button>

              <button
                onClick={() => switchTab('ATTENDANCE')}
                className={`px-3.5 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
                  activeTab === 'ATTENDANCE' ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:bg-[#EEF6F2]'
                }`}
              >
                <Clock size={15} />
                <span>Chấm công hàng ngày</span>
              </button>

              <button
                onClick={() => switchTab('EMPLOYEES')}
                className={`px-3.5 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
                  activeTab === 'EMPLOYEES' ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:bg-[#EEF6F2]'
                }`}
              >
                <Users size={15} />
                <span>Hồ sơ &amp; Mức lương</span>
              </button>
            </>
          )}

          {(isAdmin || isShipper) && (
            <button
              onClick={() => switchTab('SHIPPER_RATES')}
              className={`px-3.5 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
                activeTab === 'SHIPPER_RATES' ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:bg-[#EEF6F2]'
              }`}
            >
              <Truck size={15} />
              <span>Tiền chuyến của tài xế</span>
            </button>
          )}
        </div>
      </div>

      {/* TAB 1: PAYROLL */}
      {activeTab === 'PAYROLL' && !isShipper && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <div className="lg:col-span-7 card-friendly p-5 space-y-4">
            <div>
              <h2 className="heading-friendly text-lg font-extrabold text-gray-900">
                Bảng tính lương nhân viên
              </h2>
              <p className="text-xs text-gray-500">
                {isAdmin ? 'Hiển thị toàn bộ nhân sự cửa hàng và trang trại.' : 'Chỉ hiển thị phiếu lương cá nhân của bạn.'}
              </p>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="bg-[#F6FBF8] text-gray-400 font-extrabold uppercase border-y border-gray-100">
                  <tr>
                    <th className="py-3 px-3">Nhân viên &amp; Hình thức lương</th>
                    <th className="py-3 px-3 text-center">Ngày công / Tăng ca</th>
                    <th className="py-3 px-3 text-right">Lương công</th>
                    <th className="py-3 px-3 text-right">Thực nhận</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {employees.map((emp) => (
                    <tr
                      key={emp.payrollId}
                      onClick={() => setSelectedPayrollId(emp.payrollId)}
                      className={`cursor-pointer transition-colors ${
                        selectedEmp?.payrollId === emp.payrollId ? 'bg-[#EEF8F2] border-l-4 border-l-[#16A34A]' : 'hover:bg-[#F8FCFA]'
                      }`}
                    >
                      <td className="py-3.5 px-3">
                        <p className="font-bold text-gray-900">{emp.name}</p>
                        <span className="text-[11px] font-semibold text-[#15803D]">
                          {emp.salaryType === 'FIXED_DAILY' ? 'Theo ngày công' : 'Theo giờ làm'} · {formatVND(emp.baseRate)}/{emp.salaryType === 'FIXED_DAILY' ? 'ngày' : 'giờ'}
                        </span>
                      </td>
                      <td className="py-3.5 px-3 text-center">
                        <p className="font-bold text-gray-800">{emp.workDays} ngày ({emp.workHours}h)</p>
                        <span className="text-[10px] text-amber-700 font-bold">Làm thêm: +{emp.otHours} giờ</span>
                      </td>
                      <td className="py-3.5 px-3 text-right font-semibold text-gray-700">
                        {formatVND(emp.calculatedAmount)}
                      </td>
                      <td className="py-3.5 px-3 text-right">
                        <p className="font-extrabold text-sm text-[#0B4E3A]">{formatVND(emp.finalAmount)}</p>
                        <span className={`text-[10px] font-bold ${emp.payrollStatus === 'FINALIZED' ? 'text-[#15803D]' : 'text-amber-600'}`}>
                          {emp.payrollStatus === 'FINALIZED' ? 'Đã chốt lương' : 'Đang tính tạm'}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          <div className="lg:col-span-5 card-friendly p-5 space-y-4">
            {!selectedEmp ? (
              <p className="text-xs text-gray-400 text-center py-8">Chưa có phiếu lương nào.</p>
            ) : (
              <>
                <div className="flex items-center justify-between pb-3 border-b border-gray-100">
                  <div className="flex items-center gap-2.5">
                    <AnimatedIcon name="coin" size={28} />
                    <div>
                      <span className="text-[11px] font-bold text-emerald-700 block">
                        Phiếu lương tháng {selectedEmp.payMonth}/{selectedEmp.payYear}
                      </span>
                      <h3 className="heading-friendly text-xl font-extrabold text-gray-900">{selectedEmp.name}</h3>
                    </div>
                  </div>
                  <span className={`px-3 py-1 rounded-full text-xs font-bold ${
                    selectedEmp.payrollStatus === 'FINALIZED' ? 'bg-emerald-100 text-[#0B4E3A]' : 'bg-amber-100 text-amber-800'
                  }`}>
                    {selectedEmp.payrollStatus === 'FINALIZED' ? 'Đã chốt' : 'Bản tạm'}
                  </span>
                </div>

                <div className="p-4 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4] space-y-2.5 text-xs">
                  <div className="flex justify-between">
                    <span className="text-gray-500">Lương tính theo công:</span>
                    <span className="font-bold text-gray-900">{formatVND(selectedEmp.calculatedAmount)}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-gray-500">Thưởng / Khấu trừ thêm:</span>
                    <span className={`font-bold ${selectedEmp.adjustmentAmount >= 0 ? 'text-[#15803D]' : 'text-rose-600'}`}>
                      {selectedEmp.adjustmentAmount >= 0 ? `+${formatVND(selectedEmp.adjustmentAmount)}` : formatVND(selectedEmp.adjustmentAmount)}
                    </span>
                  </div>
                  <p className="text-[11px] text-gray-500 italic">Ghi chú: "{selectedEmp.adjustmentNote}"</p>
                  <div className="pt-2 border-t border-gray-200 flex justify-between items-baseline">
                    <span className="font-bold text-gray-800">Tổng thực nhận:</span>
                    <span className="heading-friendly text-2xl font-extrabold text-[#0B4E3A]">{formatVND(selectedEmp.finalAmount)}</span>
                  </div>
                </div>

                {selectedEmp.farmCount > 0 && (
                  <div className="p-3.5 rounded-2xl bg-[#EAF7EF] border border-[#CDE7D7] text-xs text-gray-700 leading-relaxed">
                    <strong className="text-[#0B4E3A] block mb-0.5">Phân bổ chi phí công chăm sóc:</strong>
                    Nhân viên phụ trách <strong>{selectedEmp.farmCount} khu ({selectedEmp.assignedFarms.join(', ')})</strong> nên chi phí lương được chia đều <strong>{formatVND(selectedEmp.finalAmount / selectedEmp.farmCount)}/trại</strong>.
                  </div>
                )}

                {isAdmin && selectedEmp.payrollStatus === 'DRAFT' && (
                  <button onClick={() => handleFinalizePayroll(selectedEmp)} className="btn-duo-leaf w-full py-3 text-xs">
                    Duyệt &amp; Chốt phiếu lương tháng này
                  </button>
                )}
              </>
            )}
          </div>
        </div>
      )}

      {/* TAB 2: ATTENDANCE */}
      {activeTab === 'ATTENDANCE' && !isShipper && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <div className="lg:col-span-5 card-friendly p-5 space-y-4">
            <h2 className="heading-friendly text-lg font-extrabold text-gray-900 pb-2 border-b border-gray-100">
              Ghi nhận buổi làm hôm nay
            </h2>
            <form onSubmit={handleSelfAttendanceSubmit} className="space-y-3.5 text-xs">
              <div>
                <label className="block font-bold text-gray-700 mb-1">Nhân viên</label>
                <select
                  value={checkInForm.userId}
                  onChange={(e) => setCheckInForm({ ...checkInForm, userId: e.target.value })}
                  disabled={!isAdmin}
                  className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 font-bold bg-white disabled:bg-gray-50"
                >
                  {staffOptions.map((s) => (
                    <option key={s.user_id} value={s.user_id}>{s.full_name} · {s.role_name}</option>
                  ))}
                </select>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <label className={`p-3 rounded-xl border-2 flex items-center gap-2 font-bold cursor-pointer ${
                  checkInForm.morning ? 'bg-[#EEF8F2] border-[#16A34A] text-[#0B4E3A]' : 'border-gray-200'
                }`}>
                  <input
                    type="checkbox"
                    checked={checkInForm.morning}
                    onChange={(e) => setCheckInForm({ ...checkInForm, morning: e.target.checked })}
                  />
                  Có làm buổi sáng
                </label>

                <label className={`p-3 rounded-xl border-2 flex items-center gap-2 font-bold cursor-pointer ${
                  checkInForm.afternoon ? 'bg-[#EEF8F2] border-[#16A34A] text-[#0B4E3A]' : 'border-gray-200'
                }`}>
                  <input
                    type="checkbox"
                    checked={checkInForm.afternoon}
                    onChange={(e) => setCheckInForm({ ...checkInForm, afternoon: e.target.checked })}
                  />
                  Có làm buổi chiều
                </label>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Số giờ làm thêm</label>
                  <input
                    type="number"
                    step="0.5"
                    min="0"
                    value={checkInForm.otHours}
                    onChange={(e) => setCheckInForm({ ...checkInForm, otHours: e.target.value })}
                    className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 font-bold text-[#0B4E3A]"
                  />
                </div>
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Ghi chú công việc</label>
                  <input
                    type="text"
                    value={checkInForm.note}
                    onChange={(e) => setCheckInForm({ ...checkInForm, note: e.target.value })}
                    className="w-full px-3 py-2.5 rounded-xl border-2 border-gray-200"
                  />
                </div>
              </div>

              <button type="submit" className="btn-duo-leaf w-full py-3 text-xs">
                Lưu chấm công hôm nay
              </button>
            </form>
          </div>

          <div className="lg:col-span-7 card-friendly p-5 space-y-4">
            <div>
              <h2 className="heading-friendly text-lg font-extrabold text-gray-900">Bảng theo dõi buổi làm gần đây</h2>
              <p className="text-xs text-gray-500">Các ca thiếu buổi hoặc tăng ca nhiều sẽ được tô màu vàng để dễ rà soát.</p>
            </div>
            <div className="space-y-2.5">
              {timesheets.map((ts) => (
                <div
                  key={ts.id}
                  className={`p-3.5 rounded-2xl border-2 text-xs flex items-center justify-between ${
                    ts.anomaly ? 'bg-amber-50/70 border-amber-300' : 'bg-[#F6FBF8] border-[#DFEDE4]'
                  }`}
                >
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-bold text-gray-900">{ts.empName}</span>
                      <span className="text-[11px] text-gray-500">({ts.workDate} · {ts.farmName})</span>
                      {ts.anomaly && (
                        <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-amber-500 text-white">Cần xem lại</span>
                      )}
                    </div>
                    <p className="text-[11px] text-gray-600 mt-0.5">{ts.note}</p>
                  </div>
                  <div className="text-right shrink-0">
                    <p className="font-extrabold text-[#0B4E3A]">
                      {ts.morning && ts.afternoon ? 'Đủ cả ngày (8h)' : ts.morning || ts.afternoon ? 'Nửa ngày (4h)' : 'Nghỉ'}
                    </p>
                    {ts.otHours > 0 && <span className="text-[10px] font-bold text-amber-700">Tăng ca: +{ts.otHours}h</span>}
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* TAB 3: EMPLOYEES */}
      {activeTab === 'EMPLOYEES' && !isShipper && (
        <div className="card-friendly p-5 space-y-4">
          <h2 className="heading-friendly text-lg font-extrabold text-gray-900">Hồ sơ &amp; mức lương hiện áp dụng</h2>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            {employees.map((emp) => (
              <div key={emp.payrollId} className="p-5 rounded-3xl bg-[#F6FBF8] border-2 border-[#DFEDE4] space-y-2.5 text-xs">
                <div className="flex items-center justify-between">
                  <span className="heading-friendly font-extrabold text-base text-gray-900">{emp.name}</span>
                  <span className="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-[#0B4E3A] text-white">{emp.code}</span>
                </div>
                <p className="text-gray-600 font-medium">{emp.roleLabel} · {emp.phone}</p>
                <div className="pt-2.5 border-t border-gray-200 space-y-1.5">
                  <div className="flex justify-between">
                    <span className="text-gray-500">Nơi làm việc:</span>
                    <span className="font-bold text-[#0B4E3A]">{emp.assignedFarms.join(', ')}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-gray-500">Đơn giá lương:</span>
                    <span className="font-extrabold text-gray-900">
                      {formatVND(emp.baseRate)} / {emp.salaryType === 'FIXED_DAILY' ? 'ngày' : 'giờ'}
                    </span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-gray-500">Áp dụng từ ngày:</span>
                    <span className="font-semibold text-gray-700">{emp.effectiveFrom}</span>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* TAB 4: SHIPPER RATES */}
      {activeTab === 'SHIPPER_RATES' && (isAdmin || isShipper) && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <div className="lg:col-span-7 card-friendly p-5 space-y-4">
            <div>
              <h2 className="heading-friendly text-lg font-extrabold text-gray-900">
                Thanh toán tiền chuyến cho đội tài xế giao cám
              </h2>
              <p className="text-xs text-gray-500">
                Tài xế nhận thù lao trọn gói theo từng chuyến giao hàng hoàn thành.
              </p>
            </div>

            <div className="space-y-2.5">
              {shipperTrips.map((t) => (
                <div key={t.tripId} className="p-4 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4] flex flex-wrap items-center justify-between gap-3 text-xs">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-extrabold text-[#0B4E3A]">{t.tripCode}</span>
                      <span className="font-bold text-gray-900">{t.shipperName}</span>
                      <span className="text-[11px] text-gray-400">({t.tripDate})</span>
                    </div>
                    <p className="text-[11px] text-gray-600 mt-0.5">{t.route}</p>
                  </div>
                  <div className="flex items-center gap-3">
                    <div className="text-right">
                      <p className="font-extrabold text-sm text-gray-900">{formatVND(t.paymentAmount)}</p>
                      <span className={`text-[10px] font-bold ${t.paymentStatus === 'PAID' ? 'text-[#15803D]' : 'text-amber-600'}`}>
                        {t.paymentStatus === 'PAID' ? 'Đã trả tiền chuyến' : 'Chưa thanh toán'}
                      </span>
                    </div>
                    {isAdmin && t.paymentStatus === 'UNPAID' && (
                      <button onClick={() => handlePayShipperTrip(t.tripId)} className="btn-duo-leaf px-3.5 py-2 text-xs">
                        Trả tiền
                      </button>
                    )}
                  </div>
                </div>
              ))}
            </div>
          </div>

          <div className="lg:col-span-5 bg-gray-900 rounded-[36px] p-3 shadow-xl border-4 border-gray-800 max-w-[380px] mx-auto w-full">
            <div className="bg-[#F4FAF6] rounded-[28px] overflow-hidden">
              <div className="bg-[#0B4E3A] text-white p-4">
                <span className="text-[10px] text-emerald-200 font-bold uppercase">SỔ THU NHẬP CHUYẾN XE</span>
                <h3 className="heading-friendly text-lg font-extrabold mt-0.5">
                  {isShipper ? (user?.name || user?.fullName) : 'Tổng hợp thù lao tài xế'}
                </h3>
                <div className="mt-3 p-3 rounded-2xl bg-white/15 flex justify-between items-baseline">
                  <span className="text-xs text-emerald-100">Tổng tiền chuyến:</span>
                  <span className="heading-friendly text-xl font-extrabold text-amber-300">{formatVND(totalShipperIncome)}</span>
                </div>
              </div>
              <div className="p-4 space-y-2.5 text-xs">
                {shipperTrips.map((t) => (
                  <div key={t.tripId} className="p-3 rounded-2xl bg-white border border-gray-200 flex justify-between items-center">
                    <div>
                      <p className="font-bold text-gray-900">{t.tripCode} · {t.tripDate}</p>
                      <p className="text-[10px] text-gray-500">{t.shipperName} · {t.route}</p>
                    </div>
                    <div className="text-right shrink-0 ml-2">
                      <p className="font-extrabold text-[#0B4E3A]">+{formatVND(t.paymentAmount)}</p>
                      <span className={`text-[10px] font-bold ${t.paymentStatus === 'PAID' ? 'text-[#15803D]' : 'text-amber-600'}`}>
                        {t.paymentStatus === 'PAID' ? 'Đã nhận' : 'Chờ nhận'}
                      </span>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default HrAndPayrollPage;
