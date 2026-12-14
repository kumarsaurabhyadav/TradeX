import {
  fireEvent,
  render,
  screen,
} from '@testing-library/react';

import {
  describe,
  expect,
  it,
  vi,
} from 'vitest';


const mutationMocks = vi.hoisted(() => ({
  stockStatus: {
    isPending: false,
    mutateAsync: vi.fn(),
  },
  cancelOrder: {
    isPending: false,
    mutateAsync: vi.fn(),
  },
}));


vi.mock(
  '../features/admin/useAdminActions',
  () => ({
    useAdminStockStatusMutation:
      () => mutationMocks.stockStatus,
    useAdminOrderCancellationMutation:
      () => mutationMocks.cancelOrder,
  })
);


import AdminStockStatusDialog
  from '../features/admin/components/AdminStockStatusDialog';

import AdminOrderCancelDialog
  from '../features/admin/components/AdminOrderCancelDialog';


describe('administrative control dialogs', () => {

  it('requires a valid stock status reason', () => {

    render(
      <AdminStockStatusDialog
        stock={{
          stockId: 1,
          symbol: 'INFY',
          status: 'ACTIVE',
        }}
        onClose={vi.fn()}
      />
    );

    const confirm = screen.getByRole(
      'button',
      { name: 'Confirm Status Change' }
    );

    expect(confirm).toBeDisabled();

    fireEvent.change(
      screen.getByLabelText(
        'Administrative reason'
      ),
      { target: { value: 'Risk review completed' } }
    );

    expect(confirm).not.toBeDisabled();

  });


  it('prevents duplicate order cancellation while pending', () => {

    mutationMocks.cancelOrder.isPending = true;

    render(
      <AdminOrderCancelDialog
        order={{
          orderId: 10,
          userEmail: 'trader@example.com',
          symbol: 'INFY',
          side: 'BUY',
          quantity: 10,
          reservedAmount: 1000,
          reservedQuantity: 0,
        }}
        onClose={vi.fn()}
      />
    );

    expect(
      screen.getByRole(
        'button',
        { name: 'Cancelling...' }
      )
    ).toBeDisabled();

    mutationMocks.cancelOrder.isPending = false;

  });

});
