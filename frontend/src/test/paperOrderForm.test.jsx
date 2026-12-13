import {
  fireEvent,
  render,
  screen,
} from '@testing-library/react';

import {
  afterEach,
  beforeEach,
  describe,
  expect,
  it,
  vi,
} from 'vitest';


vi.mock(
  '../features/papertrading/usePaperTrading',
  () => ({
    usePaperWallet: () => ({
      data: {
        availableBalance: 100000,
        lockedBalance: 0,
      },
      isPending: false,
    }),
    usePlacePaperOrder: () => ({
      isPending: false,
      mutateAsync: vi.fn(),
    }),
  })
);


vi.mock('sonner', () => ({
  toast: {
    success: vi.fn(),
    info: vi.fn(),
    error: vi.fn(),
  },
}));


import PaperOrderForm
  from '../features/papertrading/PaperOrderForm';


describe('PaperOrderForm market quote validation', () => {

  beforeEach(() => {

    vi.useFakeTimers();

    vi.setSystemTime(
      new Date('2026-01-05T10:00:00+05:30')
    );

  });


  afterEach(() => {

    vi.useRealTimers();

  });


  it('does not allow market orders with stale quotes', () => {

    render(
      <PaperOrderForm
        symbol="INFY"
        marketPrice={100}
        quoteStale={true}
      />
    );

    expect(
      screen.getByRole(
        'button',
        { name: 'BUY INFY' }
      )
    ).toBeDisabled();

  });


  it('preserves limit order behavior when quote is stale', () => {

    render(
      <PaperOrderForm
        symbol="INFY"
        marketPrice={100}
        quoteStale={true}
      />
    );

    fireEvent.click(
      screen.getByRole(
        'button',
        { name: 'LIMIT' }
      )
    );

    expect(
      screen.getByRole(
        'button',
        { name: 'BUY INFY' }
      )
    ).not.toBeDisabled();

  });

});
