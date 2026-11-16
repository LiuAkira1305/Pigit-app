import React, { useState } from 'react';
import { 
  Users, 
  ShieldAlert, 
  Plus, 
  Search, 
  CheckCircle, 
  Ban, 
  Key, 
  AlertTriangle,
  Mail,
  Phone,
  ShieldCheck,
  UserCheck,
  Filter,
  X
} from 'lucide-react';

const initialUsers = [
  { id: 'US-001', name: 'Nguyễn Văn Phúc', email: 'phuc.admin@pigit.vn', role: 'Admin', phone: '0905 214 387', status: 'Active', ssod: 'Compliant', lastLogin: '10 phút trước', dept: 'Ban Điều Hành' },
  { id: 'US-002', name: 'Trần Thị Mai', email: 'mai.sales@pigit.vn', role: 'Staff', phone: '0912 345 678', status: 'Active', ssod: 'Compliant', lastLogin: 'Hôm nay, 08:12', dept: 'Bán Hàng & Kho' },
  { id: 'US-003', name: 'Võ Minh Tuấn', email: 'tuan.farm@pigit.vn', role: 'Worker', phone: '0987 654 321', status: 'Active', ssod: 'Compliant', lastLogin: 'Hôm qua, 17:30', dept: 'Trang Trại Khu A' },
  { id: 'US-004', name: 'Nguyễn Thành Long', email: 'long.driver@pigit.vn', role: 'Shipper', phone: '0933 445 566', status: 'Active', ssod: 'Compliant', lastLogin: '04/11/2026', dept: 'Đội Vận Tải' },
  { id: 'US-005', name: 'Lê Văn Hùng', email: 'hung.farm@pigit.vn', role: 'Customer', phone: '0905 214 387', status: 'Active', ssod: 'Compliant', lastLogin: '26/09 ÂL', dept: 'Đại Lý Thôn 3' },
  { id: 'US-006', name: 'Đặng Quốc Huy', email: 'huy.test@pigit.vn', role: 'Staff', phone: '0944 556 677', status: 'Locked', ssod: 'Conflict', lastLogin: '3 ngày trước', dept: 'Kế Toán Kho' },
];

const UserManagementPage = () => {
  const [users, setUsers] = useState(initialUsers);
  const [selectedUser, setSelectedUser] = useState(initialUsers[0]);
  const [searchTerm, setSearchTerm] = useState('');
  const [roleFilter, setRoleFilter] = useState('ALL');
  const [showAddModal, setShowAddModal] = useState(false);
  const [toastMessage, setToastMessage] = useState('');

  const [newUser, setNewUser] = useState({
    name: '',
    email: '',
    phone: '',
    role: 'Staff',
    dept: 'Bán Hàng & Kho'
  });

  const showToast = (msg) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(''), 3000);
  };

  const filteredUsers = users.filter((u) => {
    const matchesSearch = u.name.toLowerCase().includes(searchTerm.toLowerCase()) ||
                          u.email.toLowerCase().includes(searchTerm.toLowerCase()) ||
                          u.phone.includes(searchTerm);
    const matchesRole = roleFilter === 'ALL' || u.role === roleFilter;
    return matchesSearch && matchesRole;
  });

  const handleToggleLock = (id) => {
    setUsers(users.map(u => {
      if (u.id === id) {
        const nextStatus = u.status === 'Active' ? 'Locked' : 'Active';
        const updated = { ...u, status: nextStatus };
        if (selectedUser.id === id) setSelectedUser(updated);
        showToast(`Đã ${nextStatus === 'Active' ? 'mở khóa' : 'khóa'} tài khoản ${u.name}`);
        return updated;
      }
      return u;
    }));
  };

  const handleCreateUser = (e) => {
    e.preventDefault();
    if (!newUser.name || !newUser.email) return;
    const created = {
      id: `US-00${users.length + 1}`,
      name: newUser.name,
      email: newUser.email,
      phone: newUser.phone || '0900 000 000',
      role: newUser.role,
      status: 'Active',
      ssod: newUser.role === 'Staff' ? 'Compliant' : 'Compliant',
      lastLogin: 'Chưa đăng nhập',
      dept: newUser.dept
    };
    setUsers([created, ...users]);
    setSelectedUser(created);
    setShowAddModal(false);
    setNewUser({ name: '', email: '', phone: '', role: 'Staff', dept: 'Bán Hàng & Kho' });
    showToast(`Đã tạo tài khoản cho ${created.name}`);
  };

  return (
    <div className="space-y-6">
      {/* Toast Notification */}
      {toastMessage && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#0B4E3A] text-white px-5 py-3 rounded-2xl shadow-lg border border-emerald-400/30 flex items-center gap-3 animate-fade-in text-xs font-bold">
          <CheckCircle size={18} className="text-emerald-300" />
          <span>{toastMessage}</span>
        </div>
      )}

      {/* 4 Thẻ KPI Header */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-[#0B4E3A] text-white rounded-2xl p-5 shadow-xs flex items-center justify-between">
          <div>
            <p className="text-xs text-emerald-200/90 font-semibold uppercase tracking-wider">Tổng người dùng</p>
            <p className="text-2xl font-black mt-1">142</p>
            <span className="text-[11px] text-emerald-300 font-medium">Bao gồm 5 Actor hệ thống</span>
          </div>
          <div className="w-12 h-12 rounded-xl bg-white/10 flex items-center justify-center">
            <Users size={24} />
          </div>
        </div>

        <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-xs flex items-center justify-between">
          <div>
            <p className="text-xs text-gray-400 font-semibold uppercase tracking-wider">Nhân sự nội bộ</p>
            <p className="text-2xl font-black text-gray-900 mt-1">18</p>
            <span className="text-[11px] text-emerald-600 font-semibold">100% tuân thủ SSoD</span>
          </div>
          <div className="w-12 h-12 rounded-xl bg-emerald-50 text-[#0B4E3A] flex items-center justify-center">
            <ShieldCheck size={24} />
          </div>
        </div>

        <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-xs flex items-center justify-between">
          <div>
            <p className="text-xs text-gray-400 font-semibold uppercase tracking-wider">Đội ngũ Shipper</p>
            <p className="text-2xl font-black text-gray-900 mt-1">8</p>
            <span className="text-[11px] text-amber-600 font-medium">6 đang chạy tuyến giao</span>
          </div>
          <div className="w-12 h-12 rounded-xl bg-amber-50 text-amber-700 flex items-center justify-center">
            <UserCheck size={24} />
          </div>
        </div>

        <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-xs flex items-center justify-between">
          <div>
            <p className="text-xs text-gray-400 font-semibold uppercase tracking-wider">Tài khoản bị khóa</p>
            <p className="text-2xl font-black text-rose-600 mt-1">1</p>
            <span className="text-[11px] text-rose-500 font-medium">Do nhập sai pass 5 lần</span>
          </div>
          <div className="w-12 h-12 rounded-xl bg-rose-50 text-rose-600 flex items-center justify-center">
            <ShieldAlert size={24} />
          </div>
        </div>
      </div>

      {/* Main Content: Table Danh sách (65%) + Panel Chi tiết / Phân quyền SSoD (35%) */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        {/* Table View */}
        <div className="lg:col-span-8 bg-white rounded-2xl border border-gray-100 shadow-xs p-5">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-5">
            <div className="flex items-center gap-2 flex-1 max-w-md">
              <div className="relative flex-1">
                <Search size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" />
                <input
                  type="text"
                  placeholder="Tìm theo tên, email, SĐT..."
                  value={searchTerm}
                  onChange={(e) => setSearchTerm(e.target.value)}
                  className="w-full pl-9 pr-4 py-2 text-xs rounded-xl border border-gray-200 focus:outline-none focus:border-[#0B4E3A]"
                />
              </div>

              {/* Role Filter */}
              <div className="flex items-center gap-1 bg-[#F7FAF8] p-1 rounded-xl border border-gray-200">
                {['ALL', 'Admin', 'Staff', 'Worker', 'Shipper'].map((r) => (
                  <button
                    key={r}
                    onClick={() => setRoleFilter(r)}
                    className={`px-2.5 py-1 text-[11px] font-bold rounded-lg transition-all ${
                      roleFilter === r
                        ? 'bg-[#0B4E3A] text-white shadow-xs'
                        : 'text-gray-600 hover:text-gray-900'
                    }`}
                  >
                    {r === 'ALL' ? 'Tất cả' : r}
                  </button>
                ))}
              </div>
            </div>

            <button
              onClick={() => setShowAddModal(true)}
              className="px-4 py-2 bg-[#0B4E3A] hover:bg-[#18684F] text-white text-xs font-bold rounded-xl flex items-center justify-center gap-2 shadow-xs transition-colors shrink-0"
            >
              <Plus size={16} /> Thêm tài khoản
            </button>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-[#F7FAF8] text-gray-500 font-bold uppercase tracking-wider border-y border-gray-100">
                <tr>
                  <th className="py-3 px-3">Tài khoản & Họ tên</th>
                  <th className="py-3 px-3">Vai trò (Role)</th>
                  <th className="py-3 px-3">Tuân thủ SSoD</th>
                  <th className="py-3 px-3">Trạng thái</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {filteredUsers.map((u) => (
                  <tr
                    key={u.id}
                    onClick={() => setSelectedUser(u)}
                    className={`cursor-pointer transition-colors ${selectedUser.id === u.id ? 'bg-[#EEF6F2]/70 font-medium' : 'hover:bg-gray-50'}`}
                  >
                    <td className="py-3.5 px-3">
                      <div className="flex items-center gap-3">
                        <div className="w-9 h-9 rounded-full bg-[#0B4E3A] text-white font-bold flex items-center justify-center text-xs shrink-0 shadow-xs">
                          {u.name.charAt(0)}
                        </div>
                        <div>
                          <p className="font-bold text-gray-900 text-xs">{u.name}</p>
                          <p className="text-[11px] text-gray-400">{u.email}</p>
                        </div>
                      </div>
                    </td>
                    <td className="py-3.5 px-3">
                      <span className={`px-2.5 py-1 rounded-full text-[10px] font-bold border ${
                        u.role === 'Admin' ? 'bg-rose-50 text-rose-700 border-rose-200' :
                        u.role === 'Staff' ? 'bg-teal-50 text-[#0F766E] border-teal-200' :
                        u.role === 'Worker' ? 'bg-emerald-50 text-emerald-700 border-emerald-200' :
                        u.role === 'Shipper' ? 'bg-amber-50 text-amber-700 border-amber-200' :
                        'bg-sky-50 text-sky-700 border-sky-200'
                      }`}>
                        {u.role}
                      </span>
                    </td>
                    <td className="py-3.5 px-3">
                      {u.ssod === 'Compliant' ? (
                        <span className="text-emerald-700 font-semibold flex items-center gap-1.5 text-[11px]">
                          <CheckCircle size={14} className="text-emerald-600" /> Chuẩn SSoD
                        </span>
                      ) : (
                        <span className="text-rose-700 font-bold flex items-center gap-1.5 text-[11px]">
                          <AlertTriangle size={14} className="text-rose-600" /> Xung đột quyền
                        </span>
                      )}
                    </td>
                    <td className="py-3.5 px-3">
                      <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                        u.status === 'Active' ? 'bg-emerald-100 text-emerald-800' : 'bg-rose-100 text-rose-800'
                      }`}>
                        {u.status === 'Active' ? 'Hoạt động' : 'Đã khóa'}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        {/* Panel Chi tiết & Quản trị Quyền (35%) */}
        <div className="lg:col-span-4 bg-white rounded-2xl border border-gray-100 shadow-xs p-5 flex flex-col justify-between">
          <div>
            <div className="flex items-center justify-between pb-3 border-b border-gray-100 mb-4">
              <h2 className="text-sm font-bold text-gray-900">Chi tiết tài khoản & SSoD</h2>
              <span className="text-[11px] font-bold text-gray-400">{selectedUser.id}</span>
            </div>

            <div className="text-center py-4 bg-[#F7FAF8] rounded-2xl mb-4 border border-gray-100">
              <div className="w-16 h-16 rounded-full bg-[#0B4E3A] text-white font-black text-xl flex items-center justify-center mx-auto mb-2 shadow-xs">
                {selectedUser.name.charAt(0)}
              </div>
              <h3 className="font-bold text-gray-900 text-sm">{selectedUser.name}</h3>
              <p className="text-xs text-gray-500">{selectedUser.email}</p>
              <div className="flex items-center justify-center gap-4 mt-2 text-[11px] text-gray-400">
                <span>SĐT: {selectedUser.phone}</span>
                <span>•</span>
                <span>{selectedUser.dept}</span>
              </div>
            </div>

            {/* SSoD Validation Rule Box */}
            <div className="space-y-3">
              <div className={`p-3.5 rounded-xl border text-xs leading-relaxed ${
                selectedUser.ssod === 'Compliant'
                  ? 'bg-emerald-50 border-emerald-200 text-emerald-800'
                  : 'bg-rose-50 border-rose-200 text-rose-800'
              }`}>
                <div className="flex items-center gap-2 font-bold mb-1">
                  {selectedUser.ssod === 'Compliant' ? <ShieldCheck size={16} /> : <AlertTriangle size={16} />}
                  <span>Quy tắc Tách biệt Nhiệm vụ (SSoD):</span>
                </div>
                {selectedUser.role === 'Staff' ? (
                  <p>Nhân viên có quyền tạo Đơn bán hàng nháp (Draft Sales Order) nhưng <strong>không được phép</strong> duyệt Cam kết vào Sổ chính (Commit Main Ledger).</p>
                ) : selectedUser.role === 'Admin' ? (
                  <p>Quản trị viên có toàn quyền thẩm duyệt sổ sách và ghi nhận bút toán điều chỉnh.</p>
                ) : (
                  <p>Tài khoản chỉ có quyền truy cập vào phân hệ tác nghiệp được chỉ định.</p>
                )}
              </div>

              <div className="p-3 bg-[#EEF6F2] rounded-xl border border-[#D9E9DF] text-[11px] text-gray-600 space-y-1">
                <div className="flex justify-between">
                  <span className="text-gray-400">Lần đăng nhập gần nhất:</span>
                  <span className="font-semibold text-gray-700">{selectedUser.lastLogin}</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-gray-400">Xác thực 2 bước (2FA):</span>
                  <span className="font-semibold text-emerald-700">Đã kích hoạt</span>
                </div>
              </div>
            </div>
          </div>

          <div className="pt-5 border-t border-gray-100 flex flex-col gap-2.5 mt-4">
            <button
              onClick={() => showToast(`Đã gửi email cấp lại mật khẩu cho ${selectedUser.email}`)}
              className="w-full py-2.5 rounded-xl border border-gray-200 text-gray-700 hover:bg-gray-50 text-xs font-bold flex items-center justify-center gap-2 cursor-pointer transition-colors"
            >
              <Key size={15} /> Cấp lại mật khẩu mặc định
            </button>
            <button
              onClick={() => handleToggleLock(selectedUser.id)}
              className={`w-full py-2.5 rounded-xl text-xs font-bold flex items-center justify-center gap-2 cursor-pointer transition-colors ${
                selectedUser.status === 'Active'
                  ? 'bg-rose-50 hover:bg-rose-100 text-rose-700'
                  : 'bg-emerald-50 hover:bg-emerald-100 text-emerald-700'
              }`}
            >
              <Ban size={15} />
              {selectedUser.status === 'Active' ? 'Khóa quyền truy cập' : 'Mở khóa tài khoản'}
            </button>
          </div>
        </div>
      </div>

      {/* Modal Thêm Tài Khoản Mới */}
      {showAddModal && (
        <div className="fixed inset-0 z-50 bg-black/40 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl border border-gray-100 shadow-2xl max-w-md w-full p-6 space-y-4">
            <div className="flex items-center justify-between pb-3 border-b border-gray-100">
              <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                <Users size={18} className="text-[#0B4E3A]" /> Thêm tài khoản người dùng
              </h3>
              <button onClick={() => setShowAddModal(false)} className="text-gray-400 hover:text-gray-600">
                <X size={18} />
              </button>
            </div>

            <form onSubmit={handleCreateUser} className="space-y-4">
              <div>
                <label className="block text-xs font-bold text-gray-700 mb-1">Họ và tên</label>
                <input
                  type="text"
                  required
                  placeholder="Ví dụ: Lê Hoàng Nam"
                  value={newUser.name}
                  onChange={(e) => setNewUser({ ...newUser, name: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-gray-200 text-xs focus:outline-none focus:border-[#0B4E3A]"
                />
              </div>

              <div>
                <label className="block text-xs font-bold text-gray-700 mb-1">Email đăng nhập</label>
                <input
                  type="email"
                  required
                  placeholder="nam.sales@pigit.vn"
                  value={newUser.email}
                  onChange={(e) => setNewUser({ ...newUser, email: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-gray-200 text-xs focus:outline-none focus:border-[#0B4E3A]"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-bold text-gray-700 mb-1">Số điện thoại</label>
                  <input
                    type="text"
                    placeholder="0905 xxx xxx"
                    value={newUser.phone}
                    onChange={(e) => setNewUser({ ...newUser, phone: e.target.value })}
                    className="w-full px-3.5 py-2.5 rounded-xl border border-gray-200 text-xs focus:outline-none focus:border-[#0B4E3A]"
                  />
                </div>

                <div>
                  <label className="block text-xs font-bold text-gray-700 mb-1">Vai trò (Role)</label>
                  <select
                    value={newUser.role}
                    onChange={(e) => setNewUser({ ...newUser, role: e.target.value })}
                    className="w-full px-3 py-2.5 rounded-xl border border-gray-200 text-xs focus:outline-none focus:border-[#0B4E3A] bg-white font-semibold"
                  >
                    <option value="Staff">Staff (Bán hàng)</option>
                    <option value="Worker">Worker (Trang trại)</option>
                    <option value="Shipper">Shipper (Giao vận)</option>
                    <option value="Customer">Customer (Khách hàng)</option>
                    <option value="Admin">Admin (Quản trị)</option>
                  </select>
                </div>
              </div>

              <div className="pt-3 flex gap-2">
                <button
                  type="button"
                  onClick={() => setShowAddModal(false)}
                  className="flex-1 py-2.5 rounded-xl border border-gray-200 text-xs font-bold text-gray-600 hover:bg-gray-50"
                >
                  Hủy bỏ
                </button>
                <button
                  type="submit"
                  className="flex-1 py-2.5 rounded-xl bg-[#0B4E3A] hover:bg-[#18684F] text-white text-xs font-bold shadow-xs"
                >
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

