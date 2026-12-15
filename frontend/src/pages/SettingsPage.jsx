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
    BadgeCheck,
    Save,
    Copy,
    CheckCheck,
    AlertCircle
} from 'lucide-react';
import AnimatedIcon from '../components/common/AnimatedIcon';
import { apiFetch, getCurrentUser, setAuthSession, getToken } from '../services/api';

const SettingsPage = () => {
    const { i18n } = useTranslation();
    const [activeTab, setActiveTab] = useState('profile');

    const [user, setUser] = useState({
        id: '',
        email: '',
        name: '',
        phone: '',
        role: '',
        avatarText: 'P',
        avatarBg: '#0B4E3A',
        avatarColor: '#ffffff',
        avatarImage: '',
        mfaEnabled: false,
        lastLogin: 'Đang hoạt động'
    });
    const [profileLoading, setProfileLoading] = useState(true);
    const [profileError, setProfileError] = useState('');

    const [name, setName] = useState('');
    const [email, setEmail] = useState('');
    const [phone, setPhone] = useState('');
    const [avatarText, setAvatarText] = useState('P');
    const [avatarBg, setAvatarBg] = useState('#0B4E3A');
    const [avatarImage, setAvatarImage] = useState('');

    const [currentPassword, setCurrentPassword] = useState('');
    const [newPassword, setNewPassword] = useState('');
    const [confirmPassword, setConfirmPassword] = useState('');
    const [showCurrentPassword, setShowCurrentPassword] = useState(false);
    const [showNewPassword, setShowNewPassword] = useState(false);
    const [showConfirmPassword, setShowConfirmPassword] = useState(false);

    const [saveSuccess, setSaveSuccess] = useState(false);
    const [passwordSuccess, setPasswordSuccess] = useState(false);
    const [passwordError, setPasswordError] = useState('');
    const [copiedId, setCopiedId] = useState(false);

    const avatarColorPresets = [
        { bg: '#0B4E3A', color: '#ffffff', label: 'Xanh rừng Pigit' },
        { bg: '#16A34A', color: '#ffffff', label: 'Xanh lá non' },
        { bg: '#1E40AF', color: '#ffffff', label: 'Xanh biển' },
        { bg: '#B45309', color: '#ffffff', label: 'Vàng lúa chín' },
        { bg: '#BE185D', color: '#ffffff', label: 'Hồng sen' },
        { bg: '#047857', color: '#ffffff', label: 'Ngọc bích' },
    ];

    useEffect(() => {
        const stored = getCurrentUser();
        const applyUser = (parsed) => {
            if (!parsed) return;
            const merged = {
                id: parsed.id || (parsed.userId ? `PIGIT-${String(parsed.userId).padStart(3, '0')}` : ''),
                email: parsed.email || '',
                name: parsed.name || '',
                phone: parsed.phone || '',
                role: parsed.role || '',
                avatarText: parsed.avatarText || (parsed.name ? parsed.name.charAt(0).toUpperCase() : 'P'),
                avatarBg: parsed.avatarBg || '#0B4E3A',
                avatarColor: parsed.avatarColor || '#ffffff',
                avatarImage: parsed.avatarImage || '',
                mfaEnabled: Boolean(parsed.mfaEnabled),
                lastLogin: 'Đang hoạt động'
            };
            setUser(merged);
            setName(merged.name);
            setEmail(merged.email);
            setPhone(merged.phone);
            setAvatarText(merged.avatarText);
            setAvatarBg(merged.avatarBg);
            setAvatarImage(merged.avatarImage);
        };
        applyUser(stored);
        setProfileLoading(true);
        apiFetch('/auth/me')
            .then((me) => {
                applyUser({ ...stored, ...me });
                setAuthSession(getToken(), { ...stored, ...me });
                setProfileError('');
            })
            .catch((err) => setProfileError(err.message || 'Không tải được hồ sơ từ máy chủ.'))
            .finally(() => setProfileLoading(false));
    }, []);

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

    const handleSaveProfile = async (e) => {
        e.preventDefault();
        setProfileError('');
        try {
            const res = await apiFetch('/auth/profile', {
                method: 'PUT',
                body: JSON.stringify({ name, email })
            });
            const stored = getCurrentUser() || {};
            const updated = {
                ...stored,
                ...user,
                name: res.name || name,
                email: res.email || email,
                phone: stored.phone || user.phone,
                avatarText: avatarText || name.charAt(0).toUpperCase(),
                avatarBg,
                avatarImage
            };
            setUser(updated);
            setName(updated.name);
            setEmail(updated.email);
            setAuthSession(getToken(), updated);
            setSaveSuccess(true);
            setTimeout(() => setSaveSuccess(false), 3000);
        } catch (err) {
            setProfileError(err.message || 'Không lưu được hồ sơ.');
        }
    };

    const handleChangePassword = async (e) => {
        e.preventDefault();
        setPasswordError('');
        if (!currentPassword) {
            setPasswordError('Vui lòng nhập mật khẩu hiện tại');
            return;
        }
        if (newPassword.length < 6) {
            setPasswordError('Mật khẩu mới cần có ít nhất 6 ký tự');
            return;
        }
        if (newPassword !== confirmPassword) {
            setPasswordError('Mật khẩu xác nhận chưa trùng khớp');
            return;
        }
        try {
            await apiFetch('/auth/password', {
                method: 'PUT',
                body: JSON.stringify({ currentPassword, newPassword })
            });
            setPasswordSuccess(true);
            setCurrentPassword('');
            setNewPassword('');
            setConfirmPassword('');
            setTimeout(() => setPasswordSuccess(false), 3500);
        } catch (err) {
            setPasswordError(err.message || 'Đổi mật khẩu thất bại');
        }
    };

    const handleCopyId = () => {
        navigator.clipboard.writeText(user.id);
        setCopiedId(true);
        setTimeout(() => setCopiedId(false), 2000);
    };

    const handleLanguageChange = (lang) => {
        i18n.changeLanguage(lang);
        localStorage.setItem('i18nextLng', lang);
    };

    return (
        <div className="flex flex-col gap-6 max-w-[1400px] mx-auto pb-12 animate-pop">
            {/* Header Banner */}
            <div className="card-friendly p-6 sm:p-8 flex flex-col md:flex-row md:items-center justify-between gap-6">
                <div className="flex items-center gap-5">
                    <div className="relative group shrink-0">
                        <div
                            className="w-20 h-20 rounded-3xl flex items-center justify-center font-extrabold text-2xl shadow-sm text-white overflow-hidden border-2 border-[#CBE4D5]"
                            style={{ backgroundColor: avatarBg }}
                        >
                            {avatarImage ? (
                                <img src={avatarImage} alt="Ảnh đại diện" className="w-full h-full object-cover" />
                            ) : (
                                <span>{avatarText || name.charAt(0) || 'P'}</span>
                            )}
                        </div>
                        <label
                            htmlFor="avatar-file"
                            className="absolute -bottom-1 -right-1 w-8 h-8 bg-[#16A34A] text-white rounded-xl flex items-center justify-center shadow-md cursor-pointer hover:bg-[#15803D] transition-colors"
                            title="Đổi ảnh đại diện"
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
                        <div className="flex flex-wrap items-center gap-2">
                            <h2 className="heading-friendly text-2xl font-extrabold text-gray-900">
                                {name || user.name}
                            </h2>
                            <span className="px-2.5 py-0.5 rounded-full text-xs font-bold bg-emerald-50 text-[#15803D] border border-emerald-200 flex items-center gap-1">
                                <BadgeCheck size={13} />
                                {user.role}
                            </span>
                        </div>
                        <p className="text-xs sm:text-sm text-gray-500 mt-1">
                            {email || user.email} · Mã thành viên: <span className="font-bold text-gray-700">{user.id}</span>
                        </p>
                    </div>
                </div>

                <button
                    onClick={() => setActiveTab('account')}
                    className="btn-duo-soft px-4 py-2.5 text-xs self-start md:self-auto"
                >
                    <ShieldCheck size={16} />
                    <span>Xem thẻ thành viên</span>
                </button>
            </div>

            {/* Navigation Tabs */}
            <div className="card-friendly p-2 flex flex-wrap items-center gap-1.5">
                <button
                    onClick={() => setActiveTab('profile')}
                    className={`px-4 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
                        activeTab === 'profile'
                            ? 'bg-[#0B4E3A] text-white shadow-sm'
                            : 'text-gray-600 hover:bg-[#EEF6F2]'
                    }`}
                >
                    <User size={16} />
                    <span>Hồ sơ &amp; Ảnh đại diện</span>
                </button>

                <button
                    onClick={() => setActiveTab('security')}
                    className={`px-4 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
                        activeTab === 'security'
                            ? 'bg-[#0B4E3A] text-white shadow-sm'
                            : 'text-gray-600 hover:bg-[#EEF6F2]'
                    }`}
                >
                    <Lock size={16} />
                    <span>Đổi mật khẩu</span>
                </button>

                <button
                    onClick={() => setActiveTab('account')}
                    className={`px-4 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
                        activeTab === 'account'
                            ? 'bg-[#0B4E3A] text-white shadow-sm'
                            : 'text-gray-600 hover:bg-[#EEF6F2]'
                    }`}
                >
                    <ShieldCheck size={16} />
                    <span>Thẻ thành viên</span>
                </button>

                <button
                    onClick={() => setActiveTab('preferences')}
                    className={`px-4 py-2.5 rounded-2xl text-xs font-bold flex items-center gap-2 transition-all cursor-pointer ${
                        activeTab === 'preferences'
                            ? 'bg-[#0B4E3A] text-white shadow-sm'
                            : 'text-gray-600 hover:bg-[#EEF6F2]'
                    }`}
                >
                    <Globe size={16} />
                    <span>Ngôn ngữ hiển thị</span>
                </button>
            </div>

            {/* TAB 1: PROFILE */}
            {activeTab === 'profile' && (
                <div className="card-friendly p-6 sm:p-8">
                    <div className="flex items-center justify-between pb-5 border-b border-gray-100">
                        <div>
                            <h3 className="heading-friendly text-xl font-extrabold text-gray-900">Thông tin liên hệ của bạn</h3>
                            <p className="text-xs text-gray-500 mt-0.5">Hiển thị trên phiếu xuất kho, biên nhận thu nợ và góc phải màn hình</p>
                        </div>
                        {saveSuccess && (
                            <div className="px-3.5 py-1.5 rounded-2xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-bold flex items-center gap-1.5">
                                <AnimatedIcon name="check" size={18} />
                                <span>Đã lưu thay đổi!</span>
                            </div>
                        )}
                    </div>

                    <form onSubmit={handleSaveProfile} className="mt-6 flex flex-col gap-6">
                        {profileLoading && (
                            <p className="text-xs text-gray-500 font-medium">Đang tải hồ sơ từ máy chủ…</p>
                        )}
                        {profileError && (
                            <div className="p-3.5 rounded-2xl bg-rose-50 border border-rose-200 text-rose-700 text-xs font-bold flex items-center gap-2">
                                <AlertCircle size={16} className="shrink-0" />
                                <span>{profileError}</span>
                            </div>
                        )}
                        <div className="bg-[#F6FBF8] border border-[#DFEDE4] rounded-3xl p-5">
                            <label className="text-xs font-extrabold text-gray-800 block mb-3">
                                Ảnh hoặc màu nền đại diện
                            </label>

                            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                                <div className="flex items-center gap-3.5">
                                    <div
                                        className="w-14 h-14 rounded-2xl flex items-center justify-center font-extrabold text-xl text-white shadow-sm overflow-hidden"
                                        style={{ backgroundColor: avatarBg }}
                                    >
                                        {avatarImage ? (
                                            <img src={avatarImage} alt="Ảnh đại diện" className="w-full h-full object-cover" />
                                        ) : (
                                            avatarText || 'P'
                                        )}
                                    </div>
                                    <div>
                                        <span className="text-xs font-bold text-gray-700 block">Chọn ảnh chân dung từ máy</span>
                                        <div className="flex items-center gap-2 mt-1.5">
                                            <label
                                                htmlFor="avatar-file-2"
                                                className="btn-duo-leaf px-3.5 py-1.5 text-xs"
                                            >
                                                Tải ảnh lên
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
                                                    className="px-3 py-1.5 border border-gray-200 text-gray-600 hover:text-rose-600 rounded-xl text-xs font-bold cursor-pointer"
                                                >
                                                    Gỡ ảnh
                                                </button>
                                            )}
                                        </div>
                                    </div>
                                </div>

                                {!avatarImage && (
                                    <div className="flex flex-col gap-1.5">
                                        <span className="text-[11px] font-bold text-gray-500">Chọn màu yêu thích</span>
                                        <div className="flex items-center gap-2">
                                            {avatarColorPresets.map((preset) => (
                                                <button
                                                    key={preset.bg}
                                                    type="button"
                                                    onClick={() => setAvatarBg(preset.bg)}
                                                    className={`w-8 h-8 rounded-full transition-transform flex items-center justify-center cursor-pointer ${
                                                        avatarBg === preset.bg ? 'ring-2 ring-offset-2 ring-[#16A34A] scale-110' : 'hover:scale-105'
                                                    }`}
                                                    style={{ backgroundColor: preset.bg }}
                                                    title={preset.label}
                                                >
                                                    {avatarBg === preset.bg && <Check size={13} className="text-white" />}
                                                </button>
                                            ))}
                                        </div>
                                    </div>
                                )}
                            </div>
                        </div>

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
                                        className="w-full border-2 border-gray-200 rounded-xl pl-10 pr-4 py-2.5 text-xs text-gray-800 outline-none focus:border-[#22C55E]"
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
                                        className="w-full border-2 border-gray-200 rounded-xl pl-10 pr-4 py-2.5 text-xs text-gray-800 outline-none focus:border-[#22C55E]"
                                    />
                                </div>
                            </div>

                            <div className="md:col-span-2">
                                <label className="text-xs font-bold text-gray-700 block mb-1.5">Số điện thoại (do ADMIN cấp, không đổi tại đây)</label>
                                <div className="relative">
                                    <Phone size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" />
                                    <input
                                        type="text"
                                        value={phone}
                                        readOnly
                                        className="w-full border-2 border-gray-200 rounded-xl pl-10 pr-4 py-2.5 text-xs text-gray-600 bg-gray-50 outline-none"
                                    />
                                </div>
                            </div>
                        </div>

                        <div className="flex items-center justify-end gap-3 pt-4 border-t border-gray-100">
                            <button
                                type="submit"
                                className="btn-duo-leaf px-6 py-2.5 text-xs"
                            >
                                <Save size={15} />
                                <span>Lưu hồ sơ</span>
                            </button>
                        </div>
                    </form>
                </div>
            )}

            {/* TAB 2: SECURITY */}
            {activeTab === 'security' && (
                <div className="card-friendly p-6 sm:p-8 max-w-2xl">
                    <div className="pb-5 border-b border-gray-100">
                        <h3 className="heading-friendly text-xl font-extrabold text-gray-900">Đổi mật khẩu đăng nhập</h3>
                        <p className="text-xs text-gray-500 mt-0.5">Nên đặt mật khẩu dễ nhớ với bạn nhưng khó đoán với người lạ</p>
                    </div>

                    {passwordSuccess && (
                        <div className="mt-4 p-4 rounded-2xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-bold flex items-center gap-2">
                            <AnimatedIcon name="check" size={20} />
                            <span>Đã đổi mật khẩu mới thành công!</span>
                        </div>
                    )}

                    {passwordError && (
                        <div className="mt-4 p-4 rounded-2xl bg-rose-50 border border-rose-200 text-rose-700 text-xs font-bold flex items-center gap-2">
                            <AlertCircle size={18} className="text-rose-600 shrink-0" />
                            <span>{passwordError}</span>
                        </div>
                    )}

                    <form onSubmit={handleChangePassword} className="mt-6 flex flex-col gap-5">
                        <div>
                            <label className="text-xs font-bold text-gray-700 block mb-1.5">Mật khẩu đang dùng</label>
                            <div className="relative">
                                <KeyRound size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" />
                                <input
                                    type={showCurrentPassword ? 'text' : 'password'}
                                    required
                                    placeholder="Nhập mật khẩu hiện tại"
                                    value={currentPassword}
                                    onChange={(e) => setCurrentPassword(e.target.value)}
                                    className="w-full border-2 border-gray-200 rounded-xl pl-10 pr-10 py-2.5 text-xs text-gray-800 outline-none focus:border-[#22C55E]"
                                />
                                <button
                                    type="button"
                                    onClick={() => setShowCurrentPassword(!showCurrentPassword)}
                                    className="absolute right-3.5 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600 cursor-pointer"
                                >
                                    {showCurrentPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                                </button>
                            </div>
                        </div>

                        <div>
                            <label className="text-xs font-bold text-gray-700 block mb-1.5">Mật khẩu mới</label>
                            <div className="relative">
                                <KeyRound size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" />
                                <input
                                    type={showNewPassword ? 'text' : 'password'}
                                    required
                                    placeholder="Ít nhất 6 ký tự"
                                    value={newPassword}
                                    onChange={(e) => setNewPassword(e.target.value)}
                                    className="w-full border-2 border-gray-200 rounded-xl pl-10 pr-10 py-2.5 text-xs text-gray-800 outline-none focus:border-[#22C55E]"
                                />
                                <button
                                    type="button"
                                    onClick={() => setShowNewPassword(!showNewPassword)}
                                    className="absolute right-3.5 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600 cursor-pointer"
                                >
                                    {showNewPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                                </button>
                            </div>
                        </div>

                        <div>
                            <label className="text-xs font-bold text-gray-700 block mb-1.5">Nhập lại mật khẩu mới</label>
                            <div className="relative">
                                <KeyRound size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" />
                                <input
                                    type={showConfirmPassword ? 'text' : 'password'}
                                    required
                                    placeholder="Xác nhận lại mật khẩu mới"
                                    value={confirmPassword}
                                    onChange={(e) => setConfirmPassword(e.target.value)}
                                    className="w-full border-2 border-gray-200 rounded-xl pl-10 pr-10 py-2.5 text-xs text-gray-800 outline-none focus:border-[#22C55E]"
                                />
                                <button
                                    type="button"
                                    onClick={() => setShowConfirmPassword(!showConfirmPassword)}
                                    className="absolute right-3.5 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600 cursor-pointer"
                                >
                                    {showConfirmPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                                </button>
                            </div>
                        </div>

                        <div className="pt-4 border-t border-gray-100 flex justify-end">
                            <button
                                type="submit"
                                className="btn-duo-leaf px-6 py-2.5 text-xs"
                            >
                                <KeyRound size={15} />
                                <span>Đổi mật khẩu</span>
                            </button>
                        </div>
                    </form>
                </div>
            )}

            {/* TAB 3: ACCOUNT BADGE */}
            {activeTab === 'account' && (
                <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                    <div className="lg:col-span-1 bg-gradient-to-br from-[#0B4E3A] to-[#136B4E] text-white rounded-3xl p-6 shadow-soft flex flex-col justify-between min-h-[300px]">
                        <div>
                            <div className="flex items-center justify-between">
                                <span className="text-[11px] font-bold text-emerald-200 uppercase tracking-wider">
                                    Thẻ thành viên Pigit
                                </span>
                                <AnimatedIcon name="shield" size={24} />
                            </div>

                            <div className="mt-6 flex items-center gap-4">
                                <div
                                    className="w-16 h-16 rounded-2xl flex items-center justify-center font-extrabold text-xl text-white shadow-md border-2 border-white/25 overflow-hidden"
                                    style={{ backgroundColor: user.avatarBg }}
                                >
                                    {user.avatarImage ? (
                                        <img src={user.avatarImage} alt="Ảnh đại diện" className="w-full h-full object-cover" />
                                    ) : (
                                        user.avatarText || user.name.charAt(0)
                                    )}
                                </div>
                                <div>
                                    <h3 className="heading-friendly text-xl font-extrabold text-white">{user.name}</h3>
                                    <p className="text-xs text-emerald-200 font-semibold">{user.role}</p>
                                </div>
                            </div>
                        </div>

                        <div className="pt-5 border-t border-white/15 mt-6 space-y-2 text-xs">
                            <div className="flex items-center justify-between">
                                <span className="text-emerald-200">Mã thành viên:</span>
                                <div className="flex items-center gap-2">
                                    <span className="font-bold text-white">{user.id}</span>
                                    <button
                                        onClick={handleCopyId}
                                        className="text-emerald-300 hover:text-white cursor-pointer"
                                        title="Sao chép mã"
                                    >
                                        {copiedId ? <CheckCheck size={14} /> : <Copy size={14} />}
                                    </button>
                                </div>
                            </div>
                            <div className="flex items-center justify-between">
                                <span className="text-emerald-200">Tình trạng:</span>
                                <span className="font-bold text-emerald-300 flex items-center gap-1.5">
                                    <span className="w-2 h-2 rounded-full bg-emerald-400" />
                                    Đang hoạt động
                                </span>
                            </div>
                        </div>
                    </div>

                    <div className="lg:col-span-2 card-friendly p-6 sm:p-8 flex flex-col justify-between">
                        <div>
                            <h3 className="heading-friendly text-xl font-extrabold text-gray-900 pb-4 border-b border-gray-100">
                                Chi tiết tài khoản đang đăng nhập
                            </h3>

                            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 mt-5 text-xs">
                                <div className="p-3.5 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4]">
                                    <span className="text-gray-500 block mb-1">Mã tài khoản</span>
                                    <span className="font-extrabold text-gray-900 text-sm">{user.id}</span>
                                </div>
                                <div className="p-3.5 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4]">
                                    <span className="text-gray-500 block mb-1">Email đăng nhập</span>
                                    <span className="font-extrabold text-gray-900 text-sm">{user.email}</span>
                                </div>
                                <div className="p-3.5 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4]">
                                    <span className="text-gray-500 block mb-1">Họ và tên</span>
                                    <span className="font-extrabold text-gray-900 text-sm">{user.name}</span>
                                </div>
                                <div className="p-3.5 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4]">
                                    <span className="text-gray-500 block mb-1">Số điện thoại</span>
                                    <span className="font-extrabold text-gray-900 text-sm">{user.phone}</span>
                                </div>
                                <div className="p-3.5 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4]">
                                    <span className="text-gray-500 block mb-1">Chức vụ tại cửa hàng</span>
                                    <span className="font-extrabold text-[#15803D] text-sm">{user.role}</span>
                                </div>
                                <div className="p-3.5 rounded-2xl bg-[#F6FBF8] border border-[#DFEDE4]">
                                    <span className="text-gray-500 block mb-1">Xác thực 2 lớp (MFA)</span>
                                    <span className={`font-extrabold text-sm ${user.mfaEnabled ? 'text-[#15803D]' : 'text-amber-700'}`}>
                                        {user.mfaEnabled ? 'Đã bật' : 'Chưa bật / không bắt buộc'}
                                    </span>
                                </div>
                            </div>
                        </div>

                        <div className="mt-6 pt-4 border-t border-gray-100 flex items-center justify-between text-xs text-gray-500">
                            <span>Trạng thái phiên: {user.lastLogin}</span>
                            <span className={`font-bold ${user.mfaEnabled ? 'text-[#15803D]' : 'text-gray-500'}`}>
                                {user.mfaEnabled ? 'Đã bật bảo vệ 2 lớp' : 'MFA theo vai trò ADMIN'}
                            </span>
                        </div>
                    </div>
                </div>
            )}

            {/* TAB 4: LANGUAGE */}
            {activeTab === 'preferences' && (
                <div className="card-friendly p-6 sm:p-8 max-w-2xl">
                    <div className="pb-5 border-b border-gray-100">
                        <h3 className="heading-friendly text-xl font-extrabold text-gray-900">Ngôn ngữ hiển thị</h3>
                        <p className="text-xs text-gray-500 mt-0.5">Chọn ngôn ngữ quen thuộc để thao tác sổ sách thuận tiện nhất</p>
                    </div>

                    <div className="mt-6 flex flex-col gap-4">
                        <div
                            onClick={() => handleLanguageChange('vi')}
                            className={`p-4 rounded-2xl border-2 cursor-pointer transition-all flex items-center justify-between ${
                                i18n.language === 'vi'
                                    ? 'bg-[#EEF8F2] border-[#16A34A] shadow-sm'
                                    : 'border-gray-200 hover:border-emerald-300'
                            }`}
                        >
                            <div className="flex items-center gap-3.5">
                                <div className="w-11 h-11 rounded-2xl bg-rose-600 text-amber-300 font-extrabold text-xs flex items-center justify-center shrink-0">
                                    VN
                                </div>
                                <div>
                                    <h4 className="text-sm font-extrabold text-gray-900">Tiếng Việt (Khuyên dùng)</h4>
                                    <p className="text-xs text-gray-500">Hiển thị tiền đồng (VNĐ) và ngày Âm lịch quen thuộc với bà con</p>
                                </div>
                            </div>
                            {i18n.language === 'vi' && (
                                <div className="w-6 h-6 rounded-full bg-[#16A34A] text-white flex items-center justify-center">
                                    <Check size={14} />
                                </div>
                            )}
                        </div>

                        <div
                            onClick={() => handleLanguageChange('en')}
                            className={`p-4 rounded-2xl border-2 cursor-pointer transition-all flex items-center justify-between ${
                                i18n.language === 'en'
                                    ? 'bg-[#EEF8F2] border-[#16A34A] shadow-sm'
                                    : 'border-gray-200 hover:border-emerald-300'
                            }`}
                        >
                            <div className="flex items-center gap-3.5">
                                <div className="w-11 h-11 rounded-2xl bg-blue-700 text-white font-extrabold text-xs flex items-center justify-center shrink-0">
                                    EN
                                </div>
                                <div>
                                    <h4 className="text-sm font-extrabold text-gray-900">English (Tiếng Anh)</h4>
                                    <p className="text-xs text-gray-500">Giao diện đăng nhập và tiêu đề cơ bản bằng tiếng Anh</p>
                                </div>
                            </div>
                            {i18n.language === 'en' && (
                                <div className="w-6 h-6 rounded-full bg-[#16A34A] text-white flex items-center justify-center">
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
