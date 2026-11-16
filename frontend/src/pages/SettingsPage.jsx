import React, { useState, useEffect } from 'react';
import { useTranslation } from 'react-i18next';
import { 
    User, 
    Lock, 
    Globe, 
    ShieldCheck, 
    Camera, 
    Eye, 
    EyeOff, 
    Check, 
    KeyRound, 
    Mail, 
    Phone, 
    MapPin, 
    BadgeCheck, 
    Calendar,
    Save,
    RotateCcw,
    Copy,
    CheckCheck,
    AlertCircle
} from 'lucide-react';

const SettingsPage = () => {
    const { t, i18n } = useTranslation();
    const [activeTab, setActiveTab] = useState('profile'); // profile, security, account, preferences

    // User profile state
    const [user, setUser] = useState({
        id: 'PIGIT-001',
        email: 'admin@pigit.vn',
        name: 'Nguyễn Văn Phúc',
        phone: '0905 123 456',
        address: 'Hòa Phong, Hòa Vang, TP. Đà Nẵng',
        role: 'Quản trị viên',
        roleCode: 'ADMIN',
        avatarText: 'P',
        avatarBg: '#0B4E3A',
        avatarColor: '#ffffff',
        avatarImage: '',
        createdAt: '15/01/2026',
        lastLogin: 'Hôm nay, 20:44'
    });

    // Form states
    const [name, setName] = useState('');
    const [email, setEmail] = useState('');
    const [phone, setPhone] = useState('');
    const [address, setAddress] = useState('');
    const [avatarText, setAvatarText] = useState('P');
    const [avatarBg, setAvatarBg] = useState('#0B4E3A');
    const [avatarImage, setAvatarImage] = useState('');

    // Password states
    const [currentPassword, setCurrentPassword] = useState('');
    const [newPassword, setNewPassword] = useState('');
    const [confirmPassword, setConfirmPassword] = useState('');
    const [showCurrentPassword, setShowCurrentPassword] = useState(false);
    const [showNewPassword, setShowNewPassword] = useState(false);
    const [showConfirmPassword, setShowConfirmPassword] = useState(false);

    // Feedback states
    const [saveSuccess, setSaveSuccess] = useState(false);
    const [passwordSuccess, setPasswordSuccess] = useState(false);
    const [passwordError, setPasswordError] = useState('');
    const [copiedId, setCopiedId] = useState(false);

    // Preset avatar colors
    const avatarColorPresets = [
        { bg: '#0B4E3A', color: '#ffffff', label: 'Xanh Pigit' },
        { bg: '#1E40AF', color: '#ffffff', label: 'Xanh dương' },
        { bg: '#B45309', color: '#ffffff', label: 'Hổ phách' },
        { bg: '#BE185D', color: '#ffffff', label: 'Hồng sen' },
        { bg: '#4338CA', color: '#ffffff', label: 'Chàm tím' },
        { bg: '#047857', color: '#ffffff', label: 'Ngọc bích' },
    ];

    // Load user on mount
    useEffect(() => {
        const stored = localStorage.getItem('currentUser');
        if (stored) {
            try {
                const parsed = JSON.parse(stored);
                const merged = {
                    id: parsed.id ? `PIGIT-00${parsed.id}` : 'PIGIT-001',
                    email: parsed.email || 'admin@pigit.vn',
                    name: parsed.name || 'Nguyễn Văn Phúc',
                    phone: parsed.phone || '0905 123 456',
                    address: parsed.address || 'Hòa Phong, Hòa Vang, Đà Nẵng',
                    role: parsed.role || 'Quản trị viên',
                    roleCode: parsed.roleCode || 'ADMIN',
                    avatarText: parsed.avatarText || (parsed.name ? parsed.name.charAt(0) : 'P'),
                    avatarBg: parsed.avatarBg || '#0B4E3A',
                    avatarColor: parsed.avatarColor || '#ffffff',
                    avatarImage: parsed.avatarImage || '',
                    createdAt: parsed.createdAt || '15/01/2026',
                    lastLogin: parsed.lastLogin || 'Hôm nay, 20:44'
                };
                setUser(merged);
                setName(merged.name);
                setEmail(merged.email);
                setPhone(merged.phone);
                setAddress(merged.address);
                setAvatarText(merged.avatarText);
                setAvatarBg(merged.avatarBg);
                setAvatarImage(merged.avatarImage);
            } catch (e) {
                console.error(e);
            }
        }
    }, []);

    // Handle Image Upload
    const handleImageUpload = (e) => {
        const file = e.target.files[0];
        if (file) {
            const reader = new FileReader();
            reader.onloadend = () => {
                setAvatarImage(reader.result);
            };
            reader.readAsDataURL(file);
        }
    };

    // Save profile changes
    const handleSaveProfile = (e) => {
        e.preventDefault();
        const updated = {
            ...user,
            name,
            email,
            phone,
            address,
            avatarText: avatarText || name.charAt(0).toUpperCase(),
            avatarBg,
            avatarImage
        };
        setUser(updated);
        localStorage.setItem('currentUser', JSON.stringify(updated));
        
        setSaveSuccess(true);
        setTimeout(() => setSaveSuccess(false), 3000);
    };

    // Handle change password
    const handleChangePassword = (e) => {
        e.preventDefault();
        setPasswordError('');

        if (!currentPassword) {
            setPasswordError('Vui lòng nhập mật khẩu hiện tại');
            return;
        }

        if (newPassword.length < 6) {
            setPasswordError('Mật khẩu mới phải có ít nhất 6 ký tự');
            return;
        }

        if (newPassword !== confirmPassword) {
            setPasswordError('Mật khẩu xác nhận không khớp');
            return;
        }

        // Simulate password update
        setPasswordSuccess(true);
        setCurrentPassword('');
        setNewPassword('');
        setConfirmPassword('');
        setTimeout(() => setPasswordSuccess(false), 3500);
    };

    // Copy Account ID to clipboard
    const handleCopyId = () => {
        navigator.clipboard.writeText(user.id);
        setCopiedId(true);
        setTimeout(() => setCopiedId(false), 2000);
    };

    // Change language
    const handleLanguageChange = (lang) => {
        i18n.changeLanguage(lang);
        localStorage.setItem('i18nextLng', lang);
    };

    return (
        <div className="flex flex-col gap-6 max-w-[1400px] mx-auto pb-12 animate-in fade-in duration-200">
            {/* Header Banner */}
            <div className="bg-white border border-gray-100 rounded-3xl p-6 sm:p-8 shadow-xs flex flex-col md:flex-row md:items-center justify-between gap-6">
                <div className="flex items-center gap-5">
                    {/* Live Avatar Preview */}
                    <div className="relative group shrink-0">
                        <div 
                            className="w-20 h-20 rounded-2xl flex items-center justify-center font-bold text-2xl shadow-sm text-white overflow-hidden border-2 border-emerald-500/20"
                            style={{ backgroundColor: avatarBg }}
                        >
                            {avatarImage ? (
                                <img src={avatarImage} alt="Avatar" className="w-full h-full object-cover" />
                            ) : (
                                <span>{avatarText || name.charAt(0) || 'P'}</span>
                            )}
                        </div>
                        <label 
                            htmlFor="avatar-file"
                            className="absolute -bottom-1 -right-1 w-7 h-7 bg-[#0B4E3A] text-white rounded-xl flex items-center justify-center shadow-md cursor-pointer hover:bg-emerald-800 transition-colors"
                            title="Tải ảnh mới"
                        >
                            <Camera size={14} />
                            <input 
                                id="avatar-file" 
                                type="file" 
                                accept="image/*" 
                                className="hidden" 
                                onChange={handleImageUpload}
                            />
                        </label>
                    </div>

                    <div>
                        <div className="flex items-center gap-2">
                            <h1 className="text-xl sm:text-2xl font-extrabold text-gray-900">
                                {name || user.name}
                            </h1>
                            <span className="px-2.5 py-0.5 rounded-full text-xs font-bold bg-emerald-50 text-emerald-700 border border-emerald-200 flex items-center gap-1">
                                <BadgeCheck size={13} />
                                {user.role}
                            </span>
                        </div>
                        <p className="text-xs sm:text-sm text-gray-400 mt-1">
                            {email || user.email} · ID: <span className="font-mono text-gray-600">{user.id}</span>
                        </p>
                    </div>
                </div>

                {/* Quick Account Summary */}
                <div className="flex items-center gap-3">
                    <button
                        onClick={() => setActiveTab('account')}
                        className="px-4 py-2.5 rounded-xl border border-gray-200 hover:border-[#0B4E3A] hover:bg-[#EEF7F2] text-xs font-bold text-gray-700 hover:text-[#0B4E3A] transition-all flex items-center gap-2"
                    >
                        <ShieldCheck size={16} />
                        <span>Xem chi tiết tài khoản</span>
                    </button>
                </div>
            </div>

            {/* Navigation Tabs */}
            <div className="flex items-center gap-2 overflow-x-auto pb-1 border-b border-gray-200/80">
                <button
                    onClick={() => setActiveTab('profile')}
                    className={`px-4 py-2.5 rounded-xl text-xs font-bold flex items-center gap-2 transition-all whitespace-nowrap ${
                        activeTab === 'profile'
                            ? 'bg-[#0B4E3A] text-white shadow-xs'
                            : 'text-gray-600 hover:text-gray-900 hover:bg-white'
                    }`}
                >
                    <User size={16} />
                    <span>Thông tin cá nhân & Ảnh đại diện</span>
                </button>

                <button
                    onClick={() => setActiveTab('security')}
                    className={`px-4 py-2.5 rounded-xl text-xs font-bold flex items-center gap-2 transition-all whitespace-nowrap ${
                        activeTab === 'security'
                            ? 'bg-[#0B4E3A] text-white shadow-xs'
                            : 'text-gray-600 hover:text-gray-900 hover:bg-white'
                    }`}
                >
                    <Lock size={16} />
                    <span>Đổi mật khẩu & Bảo mật</span>
                </button>

                <button
                    onClick={() => setActiveTab('account')}
                    className={`px-4 py-2.5 rounded-xl text-xs font-bold flex items-center gap-2 transition-all whitespace-nowrap ${
                        activeTab === 'account'
                            ? 'bg-[#0B4E3A] text-white shadow-xs'
                            : 'text-gray-600 hover:text-gray-900 hover:bg-white'
                    }`}
                >
                    <ShieldCheck size={16} />
                    <span>Chi tiết tài khoản (ID, Vai trò)</span>
                </button>

                <button
                    onClick={() => setActiveTab('preferences')}
                    className={`px-4 py-2.5 rounded-xl text-xs font-bold flex items-center gap-2 transition-all whitespace-nowrap ${
                        activeTab === 'preferences'
                            ? 'bg-[#0B4E3A] text-white shadow-xs'
                            : 'text-gray-600 hover:text-gray-900 hover:bg-white'
                    }`}
                >
                    <Globe size={16} />
                    <span>Ngôn ngữ & Tùy chọn</span>
                </button>
            </div>

            {/* TAB 1: THÔNG TIN CÁ NHÂN & AVATAR */}
            {activeTab === 'profile' && (
                <div className="bg-white rounded-3xl p-6 sm:p-8 border border-gray-100 shadow-xs animate-in fade-in duration-200">
                    <div className="flex items-center justify-between pb-5 border-b border-gray-100">
                        <div>
                            <h2 className="text-lg font-bold text-gray-900">Chỉnh sửa hồ sơ cá nhân</h2>
                            <p className="text-xs text-gray-400 mt-0.5">Cập nhật thông tin đại diện hiển thị trên toàn bộ hệ thống Pigit</p>
                        </div>
                        {saveSuccess && (
                            <div className="px-3 py-1.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-bold flex items-center gap-1.5 animate-in fade-in">
                                <Check size={14} className="text-emerald-600" />
                                <span>Đã lưu thành công!</span>
                            </div>
                        )}
                    </div>

                    <form onSubmit={handleSaveProfile} className="mt-6 flex flex-col gap-6">
                        {/* Section: Chọn màu & ký tự Avatar */}
                        <div className="bg-[#FAFBFA] border border-gray-100 rounded-2xl p-5">
                            <label className="text-xs font-bold text-gray-800 block mb-3">
                                Tùy chỉnh Avatar đại diện
                            </label>
                            
                            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                                <div className="flex items-center gap-3">
                                    <div 
                                        className="w-14 h-14 rounded-2xl flex items-center justify-center font-bold text-xl text-white shadow-xs overflow-hidden"
                                        style={{ backgroundColor: avatarBg }}
                                    >
                                        {avatarImage ? (
                                            <img src={avatarImage} alt="Avatar" className="w-full h-full object-cover" />
                                        ) : (
                                            avatarText || 'P'
                                        )}
                                    </div>
                                    <div className="flex flex-col">
                                        <span className="text-xs font-semibold text-gray-700">Tải ảnh từ máy tính</span>
                                        <div className="flex items-center gap-2 mt-1">
                                            <label 
                                                htmlFor="avatar-file-2"
                                                className="px-3 py-1.5 bg-[#0B4E3A] hover:bg-emerald-800 text-white rounded-lg text-xs font-bold cursor-pointer transition-colors shadow-2xs"
                                            >
                                                Chọn ảnh
                                                <input 
                                                    id="avatar-file-2" 
                                                    type="file" 
                                                    accept="image/*" 
                                                    className="hidden" 
                                                    onChange={handleImageUpload}
                                                />
                                            </label>
                                            {avatarImage && (
                                                <button
                                                    type="button"
                                                    onClick={() => setAvatarImage('')}
                                                    className="px-3 py-1.5 border border-gray-200 text-gray-600 hover:text-rose-600 rounded-lg text-xs font-semibold transition-colors"
                                                >
                                                    Gỡ ảnh
                                                </button>
                                            )}
                                        </div>
                                    </div>
                                </div>

                                {/* Preset Background Colors */}
                                {!avatarImage && (
                                    <div className="flex flex-col gap-1.5">
                                        <span className="text-[11px] font-semibold text-gray-400">Chọn gam màu đại diện</span>
                                        <div className="flex items-center gap-2">
                                            {avatarColorPresets.map((preset) => (
                                                <button
                                                    key={preset.bg}
                                                    type="button"
                                                    onClick={() => setAvatarBg(preset.bg)}
                                                    className={`w-7 h-7 rounded-full transition-transform flex items-center justify-center ${
                                                        avatarBg === preset.bg ? 'ring-2 ring-offset-2 ring-[#0B4E3A] scale-110' : 'hover:scale-105'
                                                    }`}
                                                    style={{ backgroundColor: preset.bg }}
                                                    title={preset.label}
                                                >
                                                    {avatarBg === preset.bg && <Check size={12} className="text-white" />}
                                                </button>
                                            ))}
                                        </div>
                                    </div>
                                )}
                            </div>
                        </div>

                        {/* Form Inputs Grid */}
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
                            <div>
                                <label className="text-xs font-bold text-gray-700 block mb-1.5">Họ và tên</label>
                                <div className="relative">
                                    <User size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" />
                                    <input
                                        type="text"
                                        required
                                        value={name}
                                        onChange={(e) => setName(e.target.value)}
                                        placeholder="Nhập họ và tên..."
                                        className="w-full border border-gray-200 rounded-xl pl-10 pr-4 py-2.5 text-xs text-gray-800 outline-none focus:border-[#0B4E3A] focus:ring-1 focus:ring-[#0B4E3A] transition-all"
                                    />
                                </div>
                            </div>

                            <div>
                                <label className="text-xs font-bold text-gray-700 block mb-1.5">Địa chỉ Email</label>
                                <div className="relative">
                                    <Mail size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" />
                                    <input
                                        type="email"
                                        required
                                        value={email}
                                        onChange={(e) => setEmail(e.target.value)}
                                        placeholder="email@example.com"
                                        className="w-full border border-gray-200 rounded-xl pl-10 pr-4 py-2.5 text-xs text-gray-800 outline-none focus:border-[#0B4E3A] focus:ring-1 focus:ring-[#0B4E3A] transition-all"
                                    />
                                </div>
                            </div>

                            <div>
                                <label className="text-xs font-bold text-gray-700 block mb-1.5">Số điện thoại liên hệ</label>
                                <div className="relative">
                                    <Phone size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" />
                                    <input
                                        type="text"
                                        value={phone}
                                        onChange={(e) => setPhone(e.target.value)}
                                        placeholder="090x xxx xxx"
                                        className="w-full border border-gray-200 rounded-xl pl-10 pr-4 py-2.5 text-xs text-gray-800 outline-none focus:border-[#0B4E3A] focus:ring-1 focus:ring-[#0B4E3A] transition-all"
                                    />
                                </div>
                            </div>

                            <div>
                                <label className="text-xs font-bold text-gray-700 block mb-1.5">Địa chỉ / Trang trại phụ trách</label>
                                <div className="relative">
                                    <MapPin size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" />
                                    <input
                                        type="text"
                                        value={address}
                                        onChange={(e) => setAddress(e.target.value)}
                                        placeholder="Thôn/Xã, Huyện, Tỉnh"
                                        className="w-full border border-gray-200 rounded-xl pl-10 pr-4 py-2.5 text-xs text-gray-800 outline-none focus:border-[#0B4E3A] focus:ring-1 focus:ring-[#0B4E3A] transition-all"
                                    />
                                </div>
                            </div>
                        </div>

                        {/* Submit Button */}
                        <div className="flex items-center justify-end gap-3 pt-5 border-t border-gray-100">
                            <button
                                type="submit"
                                className="px-6 py-2.5 bg-[#0B4E3A] hover:bg-[#083b2c] text-white rounded-xl text-xs font-bold flex items-center gap-2 shadow-sm transition-all"
                            >
                                <Save size={15} />
                                <span>Lưu thông tin</span>
                            </button>
                        </div>
                    </form>
                </div>
            )}

            {/* TAB 2: ĐỔI MẬT KHẨU & BẢO MẬT */}
            {activeTab === 'security' && (
                <div className="bg-white rounded-3xl p-6 sm:p-8 border border-gray-100 shadow-xs max-w-2xl animate-in fade-in duration-200">
                    <div className="pb-5 border-b border-gray-100">
                        <h2 className="text-lg font-bold text-gray-900">Thay đổi mật khẩu</h2>
                        <p className="text-xs text-gray-400 mt-0.5">Mật khẩu an toàn giúp bảo vệ tài khoản và dữ liệu sổ sách của bạn</p>
                    </div>

                    {passwordSuccess && (
                        <div className="mt-4 p-4 rounded-2xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-semibold flex items-center gap-2">
                            <Check size={18} className="text-emerald-600 shrink-0" />
                            <span>Mật khẩu của bạn đã được cập nhật thành công!</span>
                        </div>
                    )}

                    {passwordError && (
                        <div className="mt-4 p-4 rounded-2xl bg-rose-50 border border-rose-200 text-rose-700 text-xs font-semibold flex items-center gap-2">
                            <AlertCircle size={18} className="text-rose-600 shrink-0" />
                            <span>{passwordError}</span>
                        </div>
                    )}

                    <form onSubmit={handleChangePassword} className="mt-6 flex flex-col gap-5">
                        {/* Current Password */}
                        <div>
                            <label className="text-xs font-bold text-gray-700 block mb-1.5">Mật khẩu hiện tại</label>
                            <div className="relative">
                                <KeyRound size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" />
                                <input
                                    type={showCurrentPassword ? "text" : "password"}
                                    required
                                    placeholder="Nhập mật khẩu hiện tại"
                                    value={currentPassword}
                                    onChange={(e) => setCurrentPassword(e.target.value)}
                                    className="w-full border border-gray-200 rounded-xl pl-10 pr-10 py-2.5 text-xs text-gray-800 outline-none focus:border-[#0B4E3A]"
                                />
                                <button
                                    type="button"
                                    onClick={() => setShowCurrentPassword(!showCurrentPassword)}
                                    className="absolute right-3.5 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600"
                                >
                                    {showCurrentPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                                </button>
                            </div>
                        </div>

                        {/* New Password */}
                        <div>
                            <label className="text-xs font-bold text-gray-700 block mb-1.5">Mật khẩu mới</label>
                            <div className="relative">
                                <KeyRound size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" />
                                <input
                                    type={showNewPassword ? "text" : "password"}
                                    required
                                    placeholder="Tối thiểu 6 ký tự"
                                    value={newPassword}
                                    onChange={(e) => setNewPassword(e.target.value)}
                                    className="w-full border border-gray-200 rounded-xl pl-10 pr-10 py-2.5 text-xs text-gray-800 outline-none focus:border-[#0B4E3A]"
                                />
                                <button
                                    type="button"
                                    onClick={() => setShowNewPassword(!showNewPassword)}
                                    className="absolute right-3.5 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600"
                                >
                                    {showNewPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                                </button>
                            </div>
                        </div>

                        {/* Confirm Password */}
                        <div>
                            <label className="text-xs font-bold text-gray-700 block mb-1.5">Xác nhận mật khẩu mới</label>
                            <div className="relative">
                                <KeyRound size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" />
                                <input
                                    type={showConfirmPassword ? "text" : "password"}
                                    required
                                    placeholder="Nhập lại mật khẩu mới"
                                    value={confirmPassword}
                                    onChange={(e) => setConfirmPassword(e.target.value)}
                                    className="w-full border border-gray-200 rounded-xl pl-10 pr-10 py-2.5 text-xs text-gray-800 outline-none focus:border-[#0B4E3A]"
                                />
                                <button
                                    type="button"
                                    onClick={() => setShowConfirmPassword(!showConfirmPassword)}
                                    className="absolute right-3.5 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600"
                                >
                                    {showConfirmPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                                </button>
                            </div>
                        </div>

                        <div className="pt-4 border-t border-gray-100 flex justify-end">
                            <button
                                type="submit"
                                className="px-6 py-2.5 bg-[#0B4E3A] hover:bg-[#083b2c] text-white rounded-xl text-xs font-bold flex items-center gap-2 shadow-sm transition-all"
                            >
                                <KeyRound size={15} />
                                <span>Cập nhật mật khẩu</span>
                            </button>
                        </div>
                    </form>
                </div>
            )}

            {/* TAB 3: CHI TIẾT THÔNG TIN TÀI KHOẢN (SHOW INFO) */}
            {activeTab === 'account' && (
                <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 animate-in fade-in duration-200">
                    {/* Official ID Badge Card */}
                    <div className="lg:col-span-1 bg-gradient-to-br from-[#0B4E3A] to-[#124233] text-white rounded-3xl p-6 shadow-sm flex flex-col justify-between min-h-[320px]">
                        <div>
                            <div className="flex items-center justify-between">
                                <span className="text-[11px] font-bold text-emerald-200 uppercase tracking-widest">
                                    Thẻ Căn Cước Hệ Thống
                                </span>
                                <span className="px-2.5 py-0.5 rounded-full bg-white/20 text-white text-[11px] font-bold">
                                    {user.roleCode}
                                </span>
                            </div>

                            <div className="mt-6 flex items-center gap-4">
                                <div 
                                    className="w-16 h-16 rounded-2xl flex items-center justify-center font-bold text-xl text-white shadow-md border-2 border-white/20 overflow-hidden"
                                    style={{ backgroundColor: user.avatarBg }}
                                >
                                    {user.avatarImage ? (
                                        <img src={user.avatarImage} alt="Avatar" className="w-full h-full object-cover" />
                                    ) : (
                                        user.avatarText || user.name.charAt(0)
                                    )}
                                </div>
                                <div>
                                    <h3 className="text-lg font-bold text-white">{user.name}</h3>
                                    <p className="text-xs text-emerald-200">{user.role}</p>
                                </div>
                            </div>
                        </div>

                        <div className="pt-6 border-t border-white/10 mt-6">
                            <div className="flex items-center justify-between text-xs">
                                <span className="text-emerald-200/80">Mã định danh (ID):</span>
                                <div className="flex items-center gap-2">
                                    <span className="font-mono font-bold text-white">{user.id}</span>
                                    <button 
                                        onClick={handleCopyId}
                                        className="text-emerald-300 hover:text-white"
                                        title="Sao chép ID"
                                    >
                                        {copiedId ? <CheckCheck size={14} /> : <Copy size={14} />}
                                    </button>
                                </div>
                            </div>
                            <div className="flex items-center justify-between text-xs mt-2">
                                <span className="text-emerald-200/80">Trạng thái:</span>
                                <span className="font-semibold text-emerald-300 flex items-center gap-1">
                                    <span className="w-2 h-2 rounded-full bg-emerald-400 animate-pulse"></span>
                                    Đang hoạt động
                                </span>
                            </div>
                        </div>
                    </div>

                    {/* Detailed Account Attributes Table */}
                    <div className="lg:col-span-2 bg-white rounded-3xl p-6 sm:p-8 border border-gray-100 shadow-xs flex flex-col justify-between">
                        <div>
                            <h2 className="text-lg font-bold text-gray-900 pb-4 border-b border-gray-100">
                                Hồ sơ chi tiết tài khoản
                            </h2>

                            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 mt-5 text-xs">
                                <div className="p-3.5 rounded-2xl bg-gray-50 border border-gray-100">
                                    <span className="text-gray-400 block mb-1">Mã ID Tài khoản</span>
                                    <div className="flex items-center justify-between">
                                        <span className="font-mono font-bold text-gray-900 text-sm">{user.id}</span>
                                        <button 
                                            onClick={handleCopyId}
                                            className="text-gray-500 hover:text-[#0B4E3A]"
                                        >
                                            {copiedId ? <Check size={14} className="text-emerald-600" /> : <Copy size={14} />}
                                        </button>
                                    </div>
                                </div>

                                <div className="p-3.5 rounded-2xl bg-gray-50 border border-gray-100">
                                    <span className="text-gray-400 block mb-1">Tên đăng nhập / Email</span>
                                    <span className="font-bold text-gray-900 text-sm">{user.email}</span>
                                </div>

                                <div className="p-3.5 rounded-2xl bg-gray-50 border border-gray-100">
                                    <span className="text-gray-400 block mb-1">Họ và tên người dùng</span>
                                    <span className="font-bold text-gray-900 text-sm">{user.name}</span>
                                </div>

                                <div className="p-3.5 rounded-2xl bg-gray-50 border border-gray-100">
                                    <span className="text-gray-400 block mb-1">Số điện thoại</span>
                                    <span className="font-bold text-gray-900 text-sm">{user.phone}</span>
                                </div>

                                <div className="p-3.5 rounded-2xl bg-gray-50 border border-gray-100">
                                    <span className="text-gray-400 block mb-1">Phân quyền chức vụ</span>
                                    <span className="font-bold text-emerald-800 text-sm">{user.role} ({user.roleCode})</span>
                                </div>

                                <div className="p-3.5 rounded-2xl bg-gray-50 border border-gray-100">
                                    <span className="text-gray-400 block mb-1">Ngày tạo tài khoản</span>
                                    <span className="font-bold text-gray-900 text-sm">{user.createdAt}</span>
                                </div>
                            </div>
                        </div>

                        <div className="mt-6 pt-4 border-t border-gray-100 flex items-center justify-between text-xs text-gray-400">
                            <span>Lần đăng nhập gần nhất: {user.lastLogin}</span>
                            <span className="text-emerald-700 font-semibold">Bảo mật 2 lớp: Đã kích hoạt</span>
                        </div>
                    </div>
                </div>
            )}

            {/* TAB 4: CÀI ĐẶT NGÔN NGỮ & GIAO DIỆN */}
            {activeTab === 'preferences' && (
                <div className="bg-white rounded-3xl p-6 sm:p-8 border border-gray-100 shadow-xs max-w-2xl animate-in fade-in duration-200">
                    <div className="pb-5 border-b border-gray-100">
                        <h2 className="text-lg font-bold text-gray-900">Cài đặt ngôn ngữ hệ thống</h2>
                        <p className="text-xs text-gray-400 mt-0.5">Lựa chọn ngôn ngữ hiển thị giao diện cho các biểu mẫu và báo cáo</p>
                    </div>

                    <div className="mt-6 flex flex-col gap-4">
                        {/* Option 1: Tiếng Việt */}
                        <div 
                            onClick={() => handleLanguageChange('vi')}
                            className={`p-4 rounded-2xl border cursor-pointer transition-all flex items-center justify-between ${
                                i18n.language === 'vi'
                                    ? 'bg-[#EEF7F2] border-[#0B4E3A] shadow-xs'
                                    : 'border-gray-200 hover:border-gray-300'
                            }`}
                        >
                            <div className="flex items-center gap-3">
                                <span className="text-2xl">🇻🇳</span>
                                <div>
                                    <h4 className="text-sm font-bold text-gray-900">Tiếng Việt (Mặc định)</h4>
                                    <p className="text-xs text-gray-500">Giao diện, sổ sách và tiền tệ theo chuẩn Việt Nam (VNĐ, Âm lịch)</p>
                                </div>
                            </div>
                            {i18n.language === 'vi' && (
                                <div className="w-6 h-6 rounded-full bg-[#0B4E3A] text-white flex items-center justify-center">
                                    <Check size={14} />
                                </div>
                            )}
                        </div>

                        {/* Option 2: English */}
                        <div 
                            onClick={() => handleLanguageChange('en')}
                            className={`p-4 rounded-2xl border cursor-pointer transition-all flex items-center justify-between ${
                                i18n.language === 'en'
                                    ? 'bg-[#EEF7F2] border-[#0B4E3A] shadow-xs'
                                    : 'border-gray-200 hover:border-gray-300'
                            }`}
                        >
                            <div className="flex items-center gap-3">
                                <span className="text-2xl">🇬🇧</span>
                                <div>
                                    <h4 className="text-sm font-bold text-gray-900">English (Tiếng Anh)</h4>
                                    <p className="text-xs text-gray-500">English labels, international date formatting and currency</p>
                                </div>
                            </div>
                            {i18n.language === 'en' && (
                                <div className="w-6 h-6 rounded-full bg-[#0B4E3A] text-white flex items-center justify-center">
                                    <Check size={14} />
                                </div>
                            )}
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
};

export default SettingsPage;

