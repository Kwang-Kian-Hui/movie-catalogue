import { describe, expect, it } from 'vitest';
import { gatewayFailingWith, gatewayReturning } from '#lib/tests/gateway.ts';
import { load } from './+page';

describe('new movie load', () => {
	it('should return the genres for the form', async () => {
		const genres = [{ id: 'g1', name: 'Sci-Fi' }];
		const fetchFn = gatewayReturning({ genres });

		expect(await load({ fetch: fetchFn } as never)).toEqual({ genres });
	});

	it('should respond 503 when the gateway fails', async () => {
		const fetchFn = gatewayFailingWith('SERVICE_UNAVAILABLE');

		await expect(load({ fetch: fetchFn } as never)).rejects.toMatchObject({ status: 503 });
	});
});
