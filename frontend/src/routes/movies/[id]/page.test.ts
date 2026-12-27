import { describe, expect, it } from 'vitest';
import { gatewayFailingWith, gatewayReturning, gatewayUnreachable } from '#lib/tests/gateway.ts';
import { load } from './+page';

const event = (fetchFn: unknown) => ({ fetch: fetchFn, params: { id: 'm1' } }) as never;

describe('movie detail load', () => {
	it('should return the movie', async () => {
		const movie = { id: 'm1', title: 'Arrival', credits: [] };
		const fetchFn = gatewayReturning({ movie });

		expect(await load(event(fetchFn))).toEqual({ movie });
	});

	it('should respond 404 when the gateway returns no movie', async () => {
		const fetchFn = gatewayReturning({ movie: null });

		await expect(load(event(fetchFn))).rejects.toMatchObject({ status: 404 });
	});

	it.each(['NOT_FOUND', 'INVALID_INPUT'])('should respond 404 for %s', async (code) => {
		await expect(load(event(gatewayFailingWith(code)))).rejects.toMatchObject({ status: 404 });
	});

	it('should respond 503 for other gateway errors', async () => {
		const fetchFn = gatewayFailingWith('SERVICE_UNAVAILABLE');

		await expect(load(event(fetchFn))).rejects.toMatchObject({ status: 503 });
	});

	it('should respond 503 when the gateway is unreachable', async () => {
		await expect(load(event(gatewayUnreachable()))).rejects.toMatchObject({ status: 503 });
	});
});
