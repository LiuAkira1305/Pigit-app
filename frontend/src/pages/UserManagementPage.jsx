import React, { useState, useEffect, useCallback } from 'react';
import {
  Plus,
  Search,
  CheckCircle,
  Ban,
  Key,
  AlertTriangle,
  ShieldCheck,
  X
} from 'lucide-react';
import AnimatedIcon from '../components/common/AnimatedIcon';
import { apiFetch } from '../services/api';

const ROLE_OPTIONS = [
  { code: 'COMPANY_STAFF', label: 'Nhân viên công ty (Kho & POS)' },
  { code: 'FARM_STAFF', label: 'Nhân viên trang trại' },
  { code: 'SHIPPER', label: 'Tài xế giao cám' },
  { code: 'CUSTOMER', label: 'Khách hàng tra cứu' },
  { code: 'SENIOR_STAFF', label: 'Nhân viên cấp cao (Tối đa 1)' },
  { code: 'ADMIN', label: 'Chủ đại lý (Tối đa 1)' }
];

const ROLE_BADGE_CLASS = {
  ADMIN: 'bg-rose-50 text-rose-700 border-rose-200',
  SENIOR_STAFF: 'bg-purple-50 text-purple-700 border-purple-200',
  COMPANY_STAFF: 'bg-teal-50 text-[#0F766E] border-teal-200',
  FARM_STAFF: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  SHIPPER: 'bg-amber-50 text-amber-700 border-amber-200',
  CUSTOMER: 'bg-sky-50 text-sky-700 border-sky-200'
};

const UserManagementPage = () => {
  const [users, setUsers] = useState([]);
  const [selectedUserId, setSelectedUserId] = useState(null);
  const [searchTerm, setSearchTerm] = useState('');
  const [roleFilter, setRoleFilter] = useState('ALL');
  const [showAddModal, setShowAddModal] = useState(false);
  const [toastMessage, setToastMessage] = useState('');

  const [newUser, setNewUser] = useState({
    name: '',
    email: '',
    phone: '',
    roleCode: 'COMPANY_STAFF',
    password: ''
  });

  const showToast = (msg) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(''), 3200);
  };

  const loadUsers = useCallback(async () => {
    try {
      const data = await apiFetch('/users');
      const mapped = (data || []).map((u) => {
        const userId = u.userId ?? u.user_id;
        const lastLoginAt = u.lastLoginAt ?? u.last_login_at;
        return {
          rawId: userId,
          id: `TK-${String(userId).padStart(3, '0')}`,
          name: u.fullName ?? u.full_name,
          email: u.email || 'Chưa cập nhật email',
          phone: u.phone,
          roleCode: u.roleCode ?? u.role_code,
          roleName: u.roleName ?? u.role_name,
          isActive: Boolean(u.active ?? u.isActive ?? u.is_active),
          failedAttempts: Number(u.failedLoginAttempts ?? u.failed_login_attempts ?? 0),
          lockedUntil: u.lockedUntil ?? u.locked_until,
          lastLogin: lastLoginAt ? String(lastLoginAt).replace('T', ' ').slice(0, 16) : 'Chưa đăng nhập'
        };
      });
      setUsers(mapped);
      setSelectedUserId((prev) => (prev && mapped.some((m) => m.rawId === prev) ? prev : mapped[0]?.rawId || null));
    } catch (err) {
      showToast(err.message || 'Không tải được danh sách tài khoản.');
    }
  }, []);

  useEffect(() => {
    loadUsers();
  }, [loadUsers]);

  const selectedUser = users.find((u) => u.rawId === selectedUserId) || users[0] || null;

  const filteredUsers = users.filter((u) => {
    const q = searchTerm.toLowerCase();
    const matchesSearch = u.name.toLowerCase().includes(q) ||
      u.email.toLowerCase().includes(q) ||
      u.phone.toLowerCase().includes(q);
    const matchesRole = roleFilter === 'ALL' || u.roleCode === roleFilter;
    return matchesSearch && matchesRole;
  });

  const handleToggleLock = async (userObj) => {
    try {
      const res = await apiFetch(`/users/${userObj.rawId}/toggle-active`, { method: 'PATCH' });
      showToast(res.message || 'Đã cập nhật trạng thái tài khoản!');
      await loadUsers();
    } catch (err) {
      showToast(err.message);
    }
  };

  const handleResetPassword = async (userObj) => {
    try {
      const res = await apiFetch(`/users/${userObj.rawId}/reset-password`, { method: 'POST' });
      if (res.temporaryPassword) {
        showToast(`${res.message || 'Đã đặt mật khẩu tạm.'} Mật khẩu tạm: ${res.temporaryPassword}`);
      } else {
        showToast(res.message || 'Đã đặt lại mật khẩu!');
      }
    } catch (err) {
      showToast(err.message);
    }
  };

  const handleCreateUser = async (e) => {
    e.preventDefault();
    if (!newUser.password || newUser.password.length < 8) {
      showToast('Mật khẩu phải có ít nhất 8 ký tự.');
      return;
    }
    try {
      const res = await apiFetch('/users', {
        method: 'POST',
        body: JSON.stringify({
          name: newUser.name,
          phone: newUser.phone,
          email: newUser.email,
          roleCode: newUser.roleCode,
          password: newUser.password
        })
      });
      setShowAddModal(false);
      setNewUser({ name: '', email: '', phone: '', roleCode: 'COMPANY_STAFF', password: '' });
      showToast(res.message || 'Đã tạo tài khoản thành công!');
      await loadUsers();
      if (res.userId) setSelectedUserId(res.userId);
    } catch (err) {
      showToast(err.message);
    }
  };

  const staffCount = users.filter((u) => ['ADMIN', 'SENIOR_STAFF', 'COMPANY_STAFF', 'FARM_STAFF'].includes(u.roleCode)).length;
  const shipperCount = users.filter((u) => u.roleCode === 'SHIPPER').length;
  const lockedCount = users.filter((u) => !u.isActive || u.lockedUntil).length;

  return (
    <div className="space-y-6 animate-pop">
      {toastMessage && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#0B4E3A] text-white px-5 py-3.5 rounded-2xl shadow-lg border border-emerald-400/30 flex items-center gap-3 text-xs font-bold">
          <CheckCircle size={18} className="text-emerald-300" />
          <span>{toastMessage}</span>
        </div>
      )}

      {/* 4 KPI Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-gradient-to-br from-[#0B4E3A] to-[#136B4E] text-white rounded-3xl p-5 shadow-soft flex items-center justify-between">
          <div>
            <p className="text-xs text-emerald-100 font-bold">Tổng số tài khoản</p>
            <p className="heading-friendly text-3xl font-extrabold mt-1">{users.length}</p>
            <span className="text-[11px] text-emerald-200 font-medium">Đủ 6 nhóm phân quyền thực tế</span>
          </div>
          <div className="w-12 h-12 rounded-2xl bg-white/15 flex items-center justify-center">
            <AnimatedIcon name="star" size={28} />
          </div>
        </div>

        <div className="card-friendly p-5 flex items-center justify-between">
          <div>
            <p className="text-xs text-gray-500 font-bold">Nhân sự cửa hàng &amp; trại</p>
            <p className="heading-friendly text-3xl font-extrabold text-gray-900 mt-1">{staffCount}</p>
            <span className="text-[11px] text-[#15803D] font-semibold">Phân quyền rõ ràng từng người</span>
          </div>
          <div className="w-12 h-12 rounded-2xl bg-emerald-50 flex items-center justify-center">
            <AnimatedIcon name="shield" size={28} />
          </div>
        </div>

        <div className="card-friendly p-5 flex items-center justify-between">
          <div>
            <p className="text-xs text-gray-500 font-bold">Đội tài xế giao cám</p>
            <p className="heading-friendly text-3xl font-extrabold text-gray-900 mt-1">{shipperCount}</p>
            <span className="text-[11px] text-amber-700 font-semibold">Chỉ xem đúng chuyến được giao</span>
          </div>
          <div className="w-12 h-12 rounded-2xl bg-amber-50 flex items-center justify-center">
            <AnimatedIcon name="truck" size={28} />
          </div>
        </div>

        <div className="card-friendly p-5 flex items-center justify-between">
          <div>
            <p className="text-xs text-gray-500 font-bold">Tài khoản đang khóa</p>
            <p className="heading-friendly text-3xl font-extrabold text-rose-600 mt-1">{lockedCount}</p>
            <span className="text-[11px] text-rose-600 font-medium">Tự động khóa khi sai mật khẩu 5 lần</span>
          </div>
          <div className="w-12 h-12 rounded-2xl bg-rose-50 flex items-center justify-center">
            <AnimatedIcon name="warning" size={28} />
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        <div className="lg:col-span-8 card-friendly p-5">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-5">
            <div className="flex flex-wrap items-center gap-2 flex-1">
              <div className="relative w-56">
                <Search size={15} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" />
                <input
                  type="text"
                  placeholder="Tìm tên, email, SĐT..."
                  value={searchTerm}
                  onChange={(e) => setSearchTerm(e.target.value)}
                  className="w-full pl-9 pr-4 py-2 text-xs rounded-xl border-2 border-gray-200 focus:outline-none focus:border-[#22C55E]"
                />
              </div>

              <div className="flex flex-wrap items-center gap-1 bg-[#F4FAF6] p-1 rounded-2xl border border-[#DFEDE4]">
                {[
                  { id: 'ALL', label: 'Tất cả' },
                  { id: 'ADMIN', label: 'Chủ đại lý' },
                  { id: 'SENIOR_STAFF', label: 'Cấp cao' },
                  { id: 'COMPANY_STAFF', label: 'Cửa hàng' },
                  { id: 'FARM_STAFF', label: 'Trại heo' },
                  { id: 'SHIPPER', label: 'Tài xế' },
                  { id: 'CUSTOMER', label: 'Khách' }
                ].map((r) => (
                  <button
                    key={r.id}
                    onClick={() => setRoleFilter(r.id)}
                    className={`px-2.5 py-1 text-[11px] font-bold rounded-xl transition-all cursor-pointer ${
                      roleFilter === r.id ? 'bg-[#0B4E3A] text-white shadow-sm' : 'text-gray-600 hover:text-gray-900'
                    }`}
                  >
                    {r.label}
                  </button>
                ))}
              </div>
            </div>

            <button onClick={() => setShowAddModal(true)} className="btn-duo-leaf px-4 py-2 text-xs shrink-0">
              <Plus size={16} strokeWidth={2.5} /> Cấp tài khoản mới
            </button>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-[#F6FBF8] text-gray-500 font-extrabold uppercase tracking-wider border-y border-gray-100">
                <tr>
                  <th className="py-3 px-3">Họ tên &amp; SĐT</th>
                  <th className="py-3 px-3">Vai trò</th>
                  <th className="py-3 px-3">Bảo mật</th>
                  <th className="py-3 px-3">Trạng thái</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {filteredUsers.map((u) => (
                  <tr
                    key={u.rawId}
                    onClick={() => setSelectedUserId(u.rawId)}
                    className={`cursor-pointer transition-colors ${selectedUser?.rawId === u.rawId ? 'bg-[#EEF8F2] border-l-4 border-l-[#16A34A]' : 'hover:bg-[#F8FCFA]'}`}
                  >
                    <td className="py-3.5 px-3">
                      <div className="flex items-center gap-3">
                        <div className="w-9 h-9 rounded-2xl bg-[#0B4E3A] text-white font-extrabold flex items-center justify-center text-xs shrink-0">
                          {u.name.charAt(0)}
                        </div>
                        <div>
                          <p className="font-bold text-gray-900 text-xs">{u.name}</p>
                          <p className="text-[11px] text-gray-400">{u.phone} · {u.email}</p>
                        </div>
                      </div>
                    </td>
                    <td className="py-3.5 px-3">
                      <span className={`px-2.5 py-1 rounded-full text-[10px] font-bold border ${ROLE_BADGE_CLASS[u.roleCode] || 'bg-gray-100 text-gray-700'}`}>
                        {u.roleName}
                      </span>
                    </td>
                    <td className="py-3.5 px-3">
                      {u.failedAttempts > 0 ? (
                        <span className="text-amber-700 font-bold flex items-center gap-1 text-[11px]">
                          <AlertTriangle size={13} /> Sai MK: {u.failedAttempts}/5
                        </span>
                      ) : (
                        <span className="text-[#15803D] font-semibold flex items-center gap-1 text-[11px]">
                          <CheckCircle size={13} className="text-[#16A34A]" /> An toàn
                        </span>
                      )}
                    </td>
                    <td className="py-3.5 px-3">
                      <span className={`px-2.5 py-0.5 rounded-full text-[10px] font-bold ${
                        u.isActive ? 'bg-emerald-100 text-emerald-800' : 'bg-rose-100 text-rose-800'
                      }`}>
                        {u.isActive ? 'Đang hoạt động' : 'Tạm khóa'}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        <div className="lg:col-span-4 card-friendly p-5 flex flex-col justify-between">
          {!selectedUser ? (
            <p className="text-xs text-gray-400 text-center py-8">Chọn tài khoản để xem chi tiết.</p>
          ) : (
            <>
              <div>
                <div className="flex items-center justify-between pb-3 border-b border-gray-100 mb-4">
                  <h2 className="heading-friendly text-base font-extrabold text-gray-900">Thông tin tài khoản</h2>
                  <span className="text-[11px] font-bold text-gray-400">{selectedUser.id}</span>
                </div>

                <div className="text-center py-5 bg-[#F6FBF8] rounded-3xl mb-4 border border-[#DFEDE4]">
                  <div className="w-16 h-16 rounded-2xl bg-[#0B4E3A] text-white font-extrabold text-xl flex items-center justify-center mx-auto mb-2 shadow-sm">
                    {selectedUser.name.charAt(0)}
                  </div>
                  <h3 className="heading-friendly font-extrabold text-gray-900 text-lg">{selectedUser.name}</h3>
                  <p className="text-xs text-gray-500">{selectedUser.phone} · {selectedUser.email}</p>
                  <span className="inline-block mt-2 px-3 py-0.5 rounded-full text-[11px] font-bold bg-[#EEF8F2] text-[#0B4E3A]">
                    {selectedUser.roleName}
                  </span>
                </div>

                <div className="space-y-3">
                  <div className="p-3.5 rounded-2xl border bg-emerald-50 border-emerald-200 text-emerald-900 text-xs leading-relaxed">
                    <div className="flex items-center gap-2 font-extrabold mb-1">
                      <ShieldCheck size={16} />
                      <span>Phạm vi công việc được cấp:</span>
                    </div>
                    {selectedUser.roleCode === 'ADMIN' ? (
                      <p>Chủ đại lý có toàn quyền duyệt Sổ nháp, chốt bảng lương, lập phiếu điều chỉnh và quản lý tài khoản.</p>
                    ) : selectedUser.roleCode === 'SENIOR_STAFF' ? (
                      <p>Nhân viên cấp cao quản lý kho, bán hàng và xếp chuyến xe nhưng <strong>không được vào Sổ chính</strong> và <strong>không được tự duyệt Sổ nháp</strong>.</p>
                    ) : selectedUser.roleCode === 'FARM_STAFF' ? (
                      <p>Chỉ thao tác tại các trang trại được phân công: đổ cám, báo sức khỏe đàn heo và chấm công cá nhân.</p>
                    ) : selectedUser.roleCode === 'SHIPPER' ? (
                      <p>Chỉ xem các chuyến xe được giao cho mình, cập nhật giao hàng và xem tiền chuyến.</p>
                    ) : selectedUser.roleCode === 'CUSTOMER' ? (
                      <p>Chỉ được xem đơn hàng, lịch trình giao và công nợ của riêng mình.</p>
                    ) : (
                      <p>Nhân viên cửa hàng được bán cám, lập phiếu nháp và xem tồn kho.</p>
                    )}
                  </div>

                  <div className="p-3.5 bg-[#F6FBF8] rounded-2xl border border-[#DFEDE4] text-[11px] text-gray-600 space-y-1.5">
                    <div className="flex justify-between">
                      <span className="text-gray-500">Đăng nhập gần nhất:</span>
                      <span className="font-bold text-gray-800">{selectedUser.lastLogin}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-gray-500">Mã hóa mật khẩu:</span>
                      <span className="font-bold text-[#15803D]">Băm an toàn BCrypt</span>
                    </div>
                  </div>
                </div>
              </div>

              <div className="pt-5 border-t border-gray-100 flex flex-col gap-2.5 mt-4">
                <button onClick={() => handleResetPassword(selectedUser)} className="btn-duo-soft w-full py-2.5 text-xs">
                  <Key size={15} /> Đặt lại mật khẩu tạm (ngẫu nhiên)
                </button>
                {selectedUser.roleCode !== 'ADMIN' && (
                  <button
                    onClick={() => handleToggleLock(selectedUser)}
                    className={`w-full py-2.5 rounded-2xl text-xs font-bold flex items-center justify-center gap-2 cursor-pointer transition-colors ${
                      selectedUser.isActive
                        ? 'bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200'
                        : 'bg-emerald-50 hover:bg-emerald-100 text-[#15803D] border border-emerald-200'
                    }`}
                  >
                    <Ban size={15} />
                    {selectedUser.isActive ? 'Tạm khóa tài khoản' : 'Mở khóa tài khoản'}
                  </button>
                )}
              </div>
            </>
          )}
        </div>
      </div>

      {/* Modal Thêm Tài Khoản Mới */}
      {showAddModal && (
        <div className="fixed inset-0 z-50 bg-black/40 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl border-2 border-[#D7EAE0] shadow-2xl max-w-md w-full p-6 space-y-4 animate-pop">
            <div className="flex items-center justify-between pb-3 border-b border-gray-100">
              <h3 className="heading-friendly text-lg font-extrabold text-gray-900">Cấp tài khoản mới</h3>
              <button onClick={() => setShowAddModal(false)} className="text-gray-400 hover:text-gray-600 cursor-pointer">
                <X size={18} />
              </button>
            </div>

            <form onSubmit={handleCreateUser} className="space-y-4 text-xs">
              <div>
                <label className="block font-bold text-gray-700 mb-1">Họ và tên</label>
                <input
                  type="text"
                  required
                  placeholder="Ví dụ: Lê Minh Đức"
                  value={newUser.name}
                  onChange={(e) => setNewUser({ ...newUser, name: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 focus:outline-none focus:border-[#22C55E]"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Số điện thoại (tên đăng nhập)</label>
                  <input
                    type="text"
                    required
                    placeholder="0905xxxxxx"
                    value={newUser.phone}
                    onChange={(e) => setNewUser({ ...newUser, phone: e.target.value })}
                    className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 focus:outline-none focus:border-[#22C55E]"
                  />
                </div>
                <div>
                  <label className="block font-bold text-gray-700 mb-1">Mật khẩu ban đầu</label>
                  <input
                    type="password"
                    required
                    minLength={8}
                    placeholder="Tối thiểu 8 ký tự"
                    value={newUser.password}
                    onChange={(e) => setNewUser({ ...newUser, password: e.target.value })}
                    className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 focus:outline-none focus:border-[#22C55E]"
                  />
                </div>
              </div>

              <div>
                <label className="block font-bold text-gray-700 mb-1">Email (tùy chọn)</label>
                <input
                  type="email"
                  placeholder="nhanvien@pigit.vn"
                  value={newUser.email}
                  onChange={(e) => setNewUser({ ...newUser, email: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border-2 border-gray-200 focus:outline-none focus:border-[#22C55E]"
                />
              </div>

              <div>
                <label className="block font-bold text-gray-700 mb-1">Vai trò công việc</label>
                <select
                  value={newUser.roleCode}
                  onChange={(e) => setNewUser({ ...newUser, roleCode: e.target.value })}
                  className="w-full px-3 py-2.5 rounded-xl border-2 border-gray-200 focus:outline-none focus:border-[#22C55E] bg-white font-semibold"
                >
                  {ROLE_OPTIONS.map((r) => (
                    <option key={r.code} value={r.code}>{r.label}</option>
                  ))}
                </select>
              </div>

              <div className="pt-2 flex gap-2">
                <button type="button" onClick={() => setShowAddModal(false)} className="flex-1 py-2.5 rounded-xl border border-gray-200 font-bold text-gray-600 cursor-pointer">
                  Hủy
                </button>
                <button type="submit" className="btn-duo-leaf flex-1 py-2.5 text-xs">
                  Tạo tài khoản
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default UserManagementPage;
