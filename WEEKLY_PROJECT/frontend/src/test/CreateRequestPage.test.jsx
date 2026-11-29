import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { CreateRequestPage } from '@/pages/requests/CreateRequestPage';
import { categoryApi, requestApi } from '@/services/srmsApi';

const mockNavigate = vi.fn();

vi.mock('react-router-dom', async () => {
  const actual = await vi.importActual('react-router-dom');
  return { ...actual, useNavigate: () => mockNavigate };
});

vi.mock('@/services/srmsApi', () => ({
  categoryApi: { list: vi.fn() },
  requestApi: { create: vi.fn(), uploadAttachment: vi.fn() },
}));

describe('CreateRequestPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    categoryApi.list.mockResolvedValue([
      {
        id: 1,
        name: 'IT & Infrastructure',
        defaultSlaPriority: 'HIGH',
        subcategories: [{ id: 10, name: 'VPN & Remote Access', active: true }],
      },
    ]);
  });

  it('validates required title, category, and description before calling API', async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <CreateRequestPage />
      </MemoryRouter>
    );

    await user.click(screen.getByRole('button', { name: /submit request/i }));

    expect(await screen.findByText(/title must be at least 5 characters/i)).toBeInTheDocument();
    expect(await screen.findByText(/please select a category/i)).toBeInTheDocument();
    expect(await screen.findByText(/please provide at least 10 characters/i)).toBeInTheDocument();
    expect(requestApi.create).not.toHaveBeenCalled();
  });

  it('submits valid request payload and redirects to detail page', async () => {
    const user = userEvent.setup();
    requestApi.create.mockResolvedValueOnce({ id: 42 });

    render(
      <MemoryRouter>
        <CreateRequestPage />
      </MemoryRouter>
    );

    await screen.findByRole('option', { name: 'IT & Infrastructure' });

    await user.type(screen.getByLabelText(/request title/i), 'VPN drops every 5 minutes');
    await user.selectOptions(screen.getByLabelText(/^category \*/i), '1');
    await user.selectOptions(screen.getByLabelText(/subcategory/i), '10');
    await user.type(
      screen.getByLabelText(/detailed description/i),
      'My corporate VPN client disconnects repeatedly after authenticating.'
    );

    await user.click(screen.getByRole('button', { name: /submit request/i }));

    await waitFor(() => {
      expect(requestApi.create).toHaveBeenCalledWith(
        expect.objectContaining({
          title: 'VPN drops every 5 minutes',
          categoryId: 1,
          subcategoryId: 10,
          priority: 'HIGH',
        })
      );
      expect(mockNavigate).toHaveBeenCalledWith('/requests/42');
    });
  });
});
