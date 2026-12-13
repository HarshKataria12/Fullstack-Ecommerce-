import { AxiosError } from 'axios';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { errorMessage, getCartId } from './api';

const memoryStorage = () => {
  const data = new Map<string, string>();
  return {
    getItem: (k: string) => data.get(k) ?? null,
    setItem: (k: string, v: string) => void data.set(k, v),
    removeItem: (k: string) => void data.delete(k),
  };
};

describe('errorMessage', () => {
  const axiosError = (data: unknown) =>
    new AxiosError('Request failed', 'ERR_BAD_REQUEST', undefined, undefined, {
      status: 400, statusText: 'Bad Request', headers: {}, config: {} as never, data,
    });

  it('returns the message the Spring API sends', () => {
    expect(errorMessage(axiosError({ message: 'Only 3 of PlayStation 5 left in stock' }), 'fallback'))
      .toBe('Only 3 of PlayStation 5 left in stock');
  });

  it('falls back when the response has no message or the error is not an HTTP error', () => {
    expect(errorMessage(axiosError({}), 'fallback')).toBe('fallback');
    expect(errorMessage(new Error('boom'), 'fallback')).toBe('fallback');
    expect(errorMessage(undefined, 'fallback')).toBe('fallback');
  });
});

describe('getCartId', () => {
  beforeEach(() => {
    vi.stubGlobal('localStorage', memoryStorage());
  });

  it('creates a UUID once and keeps returning it', () => {
    const first = getCartId();
    expect(first).toMatch(/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/);
    expect(getCartId()).toBe(first);
  });
});
