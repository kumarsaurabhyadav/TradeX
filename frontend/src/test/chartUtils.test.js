import {
  describe,
  expect,
  it,
} from 'vitest';

import {
  formatTickAge,
} from '../features/trading/chartUtils';


describe('chart tick age formatting', () => {

  it('formats sub-second and second ages', () => {

    expect(formatTickAge(250)).toBe('250ms');
    expect(formatTickAge(1500)).toBe('1.5s');

  });


  it('rejects invalid ages', () => {

    expect(formatTickAge(-1)).toBeNull();
    expect(formatTickAge(Number.NaN)).toBeNull();

  });

});
