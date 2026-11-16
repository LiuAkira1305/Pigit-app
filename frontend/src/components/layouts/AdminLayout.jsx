import React, { useState } from 'react';
import { Outlet } from 'react-router-dom';
import PrimarySidebar from './PrimarySidebar';
import SubSidebar from './SubSidebar';
import Header from './Header';

const AdminLayout = () => {
    const [searchQuery, setSearchQuery] = useState('');

    return (
        <div className="flex h-screen w-screen bg-[#F7FAF8] overflow-hidden font-['Plus_Jakarta_Sans',sans-serif]">
            {/* Primary Leftmost Rail */}
            <PrimarySidebar />

            {/* Secondary Sub Sidebar */}
            <SubSidebar />

            {/* Main Application Area */}
            <div className="flex-1 flex flex-col min-w-0 h-full overflow-hidden">
                <Header searchQuery={searchQuery} onSearchChange={setSearchQuery} />

                {/* Main Content Area */}
                <main className="flex-1 overflow-x-hidden overflow-y-auto p-5 lg:p-6">
                    <Outlet context={{ searchQuery }} />
                </main>
            </div>
        </div>
    );
};

export default AdminLayout;
