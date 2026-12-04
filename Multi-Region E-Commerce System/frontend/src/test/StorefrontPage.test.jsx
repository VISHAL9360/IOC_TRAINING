import React from 'react';
import { render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { vi, describe, it, expect, beforeEach } from 'vitest';
import StorefrontPage from '../pages/StorefrontPage';
import { StoreProvider } from '../context/StoreContext';
import { catalogApi, regionApi } from '../services/api';

vi.mock('../services/api', () => ({
  regionApi: { list: vi.fn() },
  catalogApi: { listCategories: vi.fn(), listProducts: vi.fn() },
  cartApi: { get: vi.fn(), addItem: vi.fn() },
  authApi: { updateRegion: vi.fn() },
}));

describe('StorefrontPage', () => {
  beforeEach(() => {
    localStorage.clear();
    regionApi.list.mockResolvedValue([
      {
        regionCode: 'AP-SOUTH',
        name: 'India (AP South)',
        currencyCode: 'INR',
        currencySymbol: '₹',
        taxRatePercent: 18,
        shippingBaseFee: 99,
        estimatedDeliveryDays: 2,
        warehouseCode: 'WH-AP-BOM',
        warehouseCity: 'Mumbai, India',
      },
    ]);
    catalogApi.listCategories.mockResolvedValue([
      { id: 1, name: 'Electronics', slug: 'electronics' },
    ]);
    catalogApi.listProducts.mockResolvedValue([
      {
        id: 1,
        sku: 'GC-AUD-101',
        name: 'AeroPulse ANC Wireless Headphones',
        brand: 'SoundCore Pro',
        description: 'Studio hybrid ANC headphones',
        basePriceUsd: 199,
        categoryName: 'Electronics',
        activeRegionCode: 'AP-SOUTH',
        currencyCode: 'INR',
        currencySymbol: '₹',
        displayPrice: 15999,
        priceOverridden: true,
        regionalAvailableStock: 6,
        lowStock: true,
        warehouseCode: 'WH-AP-BOM',
        regionalAvailability: [],
      },
    ]);
  });

  it('renders regional prices and warehouse availability', async () => {
    render(
      <MemoryRouter>
        <StoreProvider>
          <StorefrontPage />
        </StoreProvider>
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByText('AeroPulse ANC Wireless Headphones')).toBeInTheDocument();
      expect(screen.getByText(/15,999\.00/)).toBeInTheDocument();
      expect(screen.getByText(/Only 6 left \(WH-AP-BOM\)/)).toBeInTheDocument();
    });
  });
});
