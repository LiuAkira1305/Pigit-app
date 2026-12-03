import React, { useState } from 'react';
import { Outlet } from 'react-router-dom';
import PrimarySidebar from './PrimarySidebar';
import SubSidebar from './SubSidebar';
import Header from './Header';

const AdminLayout = () => {
    const [searchQuery, setSearchQuery] = useState('');
    const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

    return (
        <div className="flex h-screen w-screen bg-[#F4FAF6] overflow-hidden font-sans">
            <PrimarySidebar />

            {/* Desktop SubSidebar */}
            <div className="hidden lg:flex h-full shrink-0">
                <SubSidebar />
            </div>

            {/* Mobile Drawer SubSidebar */}
            {mobileMenuOpen && (
                <div className="fixed inset-0 z-40 flex lg:hidden">
                    <div
                        className="fixed inset-0 bg-black/40 backdrop-blur-sm"
                        onClick={() => setMobileMenuOpen(false)}
                    />
                    <div className="relative z-50 flex h-full shadow-2xl" onClick={() => setMobileMenuOpen(false)}>
                        <SubSidebar />
                    </div>
                </div>
            )}

            <div className="flex-1 flex flex-col min-w-0 h-full overflow-hidden">
                <Header
                    searchQuery={searchQuery}
                    onSearchChange={setSearchQuery}
                    onToggleMenu={() => setMobileMenuOpen(!mobileMenuOpen)}
                />

                <main className="flex-1 overflow-x-hidden overflow-y-auto p-4 sm:p-5 lg:p-6">
                    <Outlet context={{ searchQuery }} />
                </main>
            </div>
        </div>
    );
};

export default AdminLayout;
