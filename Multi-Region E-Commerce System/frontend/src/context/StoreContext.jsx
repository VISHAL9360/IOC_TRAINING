import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { authApi, cartApi, regionApi } from '../services/api';

const StoreContext = createContext(null);

export function StoreProvider({ children }) {
  const [user, setUser] = useState(() => {
    const raw = localStorage.getItem('gc_user');
    return raw ? JSON.parse(raw) : null;
  });
  const [regions, setRegions] = useState([]);
  const [activeRegionCode, setActiveRegionCode] = useState(
    () => localStorage.getItem('gc_region') || 'US-EAST'
  );
  const [cart, setCart] = useState(null);
  const [toast, setToast] = useState(null);

  const showToast = useCallback((message, type = 'success') => {
    setToast({ message, type, id: Date.now() });
    setTimeout(() => {
      setToast((prev) => (prev && Date.now() - prev.id >= 3400 ? null : prev));
    }, 3500);
  }, []);

  const refreshRegions = useCallback(async () => {
    try {
      const list = await regionApi.list(true);
      setRegions(list);
      if (list.length > 0 && !list.some((r) => r.regionCode === activeRegionCode)) {
        setActiveRegionCode(list[0].regionCode);
      }
    } catch {
      // handled gracefully when API unavailable
    }
  }, [activeRegionCode]);

  const refreshCart = useCallback(
    async (regionOverride) => {
      const token = localStorage.getItem('gc_token');
      if (!token) {
        setCart(null);
        return;
      }
      try {
        const data = await cartApi.get(regionOverride || activeRegionCode);
        setCart(data);
      } catch {
        setCart(null);
      }
    },
    [activeRegionCode]
  );

  useEffect(() => {
    refreshRegions();
  }, [refreshRegions]);

  useEffect(() => {
    refreshCart(activeRegionCode);
  }, [activeRegionCode, user, refreshCart]);

  const selectRegion = async (regionCode) => {
    setActiveRegionCode(regionCode);
    localStorage.setItem('gc_region', regionCode);
    if (localStorage.getItem('gc_token')) {
      try {
        const updated = await authApi.updateRegion(regionCode);
        setUser(updated);
        localStorage.setItem('gc_user', JSON.stringify(updated));
      } catch {
        // Ignore preference persistence error
      }
    }
  };

  const loginSuccess = (authData) => {
    localStorage.setItem('gc_token', authData.accessToken);
    localStorage.setItem('gc_user', JSON.stringify(authData.user));
    setUser(authData.user);
    if (authData.user?.preferredRegionCode) {
      setActiveRegionCode(authData.user.preferredRegionCode);
      localStorage.setItem('gc_region', authData.user.preferredRegionCode);
    }
  };

  const logout = () => {
    localStorage.removeItem('gc_token');
    localStorage.removeItem('gc_user');
    setUser(null);
    setCart(null);
    showToast('Signed out successfully', 'info');
  };

  const activeRegion =
    regions.find((r) => r.regionCode === activeRegionCode) ||
    regions[0] || {
      regionCode: activeRegionCode,
      currencyCode: 'USD',
      currencySymbol: '$',
      warehouseCode: 'WH-US-IAD',
      taxRatePercent: 8.25,
    };

  const isStaff = user?.role === 'ADMIN' || user?.role === 'REGIONAL_MANAGER';

  return (
    <StoreContext.Provider
      value={{
        user,
        isStaff,
        regions,
        activeRegion,
        activeRegionCode,
        selectRegion,
        refreshRegions,
        cart,
        setCart,
        refreshCart,
        loginSuccess,
        logout,
        toast,
        showToast,
      }}
    >
      {children}
    </StoreContext.Provider>
  );
}

export function useStore() {
  return useContext(StoreContext);
}
