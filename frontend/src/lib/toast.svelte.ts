export type ToastKind = 'success' | 'error';
export type Toast = { id: number; kind: ToastKind; message: string };

export const SUCCESS_DURATION_MS = 4000;
export const ERROR_DURATION_MS = 8000;
export const MAX_TOASTS = 4;

export class ToastStore {
	items: Toast[] = $state([]);
	#nextId = 1;
	#timers = new Map<number, ReturnType<typeof setTimeout>>();

	success(message: string): number {
		return this.#show('success', message, SUCCESS_DURATION_MS);
	}

	error(message: string): number {
		return this.#show('error', message, ERROR_DURATION_MS);
	}

	dismiss(id: number): void {
		const timer = this.#timers.get(id);
		if (timer !== undefined) {
			clearTimeout(timer);
			this.#timers.delete(id);
		}
		this.items = this.items.filter((toast) => toast.id !== id);
	}

	#show(kind: ToastKind, message: string, durationMs: number): number {
		const id = this.#nextId++;
		this.items = [...this.items, { id, kind, message }];
		this.#timers.set(
			id,
			setTimeout(() => this.dismiss(id), durationMs)
		);

		while (this.items.length > MAX_TOASTS) {
			this.dismiss(this.items[0].id);
		}
		return id;
	}
}

export const toasts = new ToastStore();
