import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ERROR_DURATION_MS, MAX_TOASTS, SUCCESS_DURATION_MS, ToastStore } from './toast.svelte';

describe('ToastStore', () => {
	beforeEach(() => {
		vi.useFakeTimers();
	});

	afterEach(() => {
		vi.useRealTimers();
	});

	it('should add a success toast with its message', () => {
		const store = new ToastStore();

		store.success('Saved');

		expect(store.items).toMatchObject([{ kind: 'success', message: 'Saved' }]);
	});

	it('should add an error toast with its own kind', () => {
		const store = new ToastStore();

		store.error('Failed');

		expect(store.items[0].kind).toBe('error');
	});

	it('should give every toast a unique id', () => {
		const store = new ToastStore();

		const first = store.success('One');
		const second = store.success('Two');

		expect(first).not.toBe(second);
	});

	it('should dismiss a success toast after its duration', () => {
		const store = new ToastStore();
		store.success('Saved');

		vi.advanceTimersByTime(SUCCESS_DURATION_MS - 1);
		expect(store.items).toHaveLength(1);

		vi.advanceTimersByTime(1);
		expect(store.items).toHaveLength(0);
	});

	it('should keep error toasts on screen longer than success toasts', () => {
		const store = new ToastStore();
		store.error('Failed');

		vi.advanceTimersByTime(SUCCESS_DURATION_MS);
		expect(store.items).toHaveLength(1);

		vi.advanceTimersByTime(ERROR_DURATION_MS - SUCCESS_DURATION_MS);
		expect(store.items).toHaveLength(0);
	});

	it('should dismiss only the chosen toast', () => {
		const store = new ToastStore();
		const first = store.success('One');
		store.success('Two');

		store.dismiss(first);

		expect(store.items.map((toast) => toast.message)).toEqual(['Two']);
	});

	it('should ignore dismissing an unknown id', () => {
		const store = new ToastStore();
		store.success('One');

		store.dismiss(999);

		expect(store.items).toHaveLength(1);
	});

	it('should cancel the timer when dismissed by hand', () => {
		const store = new ToastStore();
		const id = store.success('One');
		store.dismiss(id);
		store.success('Two');

		vi.advanceTimersByTime(SUCCESS_DURATION_MS - 1);

		expect(store.items.map((toast) => toast.message)).toEqual(['Two']);
	});

	it('should drop the oldest toast when there are too many', () => {
		const store = new ToastStore();

		for (let i = 1; i <= MAX_TOASTS + 1; i++) store.success(`Toast ${i}`);

		expect(store.items).toHaveLength(MAX_TOASTS);
		expect(store.items[0].message).toBe('Toast 2');
	});
});
