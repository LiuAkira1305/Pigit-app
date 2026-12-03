import React from 'react';
import { Navigate, useLocation, Link } from 'react-router-dom';
import { Lock, ArrowLeft } from 'lucide-react';
import { getCurrentUser, getToken } from '../../services/api';
import AnimatedIcon from './AnimatedIcon';

const ProtectedRoute = ({ allowedRoles, children }) => {
  const location = useLocation();
  const token = getToken();
  const user = getCurrentUser();

  if (!token || !user || !user.roleCode) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }

  if (allowedRoles && !allowedRoles.includes(user.roleCode)) {
    return (
      <div className="min-h-[65vh] flex items-center justify-center p-6 animate-pop">
        <div className="card-friendly max-w-md w-full p-8 text-center space-y-4">
          <div className="w-16 h-16 rounded-3xl bg-rose-50 border-2 border-rose-200 flex items-center justify-center mx-auto">
            <AnimatedIcon name="shield" size={34} />
          </div>
          <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-rose-100 text-rose-700 text-xs font-extrabold">
            <Lock size={12} /> Không có quyền truy cập
          </span>
          <h2 className="heading-friendly text-2xl font-extrabold text-gray-900">
            Khu vực này dành cho vai trò khác
          </h2>
          <p className="text-xs text-gray-600 leading-relaxed">
            Tài khoản <strong>{user.name}</strong> ({user.role}) chỉ được phân quyền thao tác đúng khu vực công việc của mình để đảm bảo an toàn sổ sách.
          </p>
          <div className="pt-2">
            <Link
              to={user.defaultRoute || '/admin/settings'}
              className="btn-duo-leaf px-5 py-2.5 text-xs"
            >
              <ArrowLeft size={15} /> Quay về trang làm việc của tôi
            </Link>
          </div>
        </div>
      </div>
    );
  }

  return children;
};

export default ProtectedRoute;
