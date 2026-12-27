import { describe, expect, it } from 'vitest';
import {
	firstRequestVariables,
	gatewayFailingWith,
	gatewayReturning
} from '#lib/tests/gateway.ts';
import { load } from './+page';

const event = (query: string, fetchFn: unknown) =>
	({ fetch: fetchFn, url: new URL(`http://localhost/people${query}`) }) as never;

const people = {
	items: [{ id: 'p1', name: 'Amy Adams' }],
	pageInfo: { page: 0, size: 24, totalItems: 1, totalPages: 1 }
};

describe('people listing load', () => {
	it('should return the list state and the people', async () => {
		const fetchFn = gatewayReturning({ people });

		const result = await load(event('', fetchFn));

		expect(result).toEqual({ listState: { page: 1, role: null }, people });
	});

	it('should convert the 1-based page and pass the role to the gateway', async () => {
		const fetchFn = gatewayReturning({ people });

		await load(event('?page=3&role=DIRECTOR', fetchFn));

		expect(firstRequestVariables(fetchFn)).toMatchObject({ page: 2, role: 'DIRECTOR' });
	});

	it('should fall back to defaults for garbage parameters', async () => {
		const fetchFn = gatewayReturning({ people });

		const result = await load(event('?page=abc&role=BANANA', fetchFn));

		expect(result).toMatchObject({ listState: { page: 1, role: null } });
	});

	it('should respond 503 when the gateway fails', async () => {
		const fetchFn = gatewayFailingWith('SERVICE_UNAVAILABLE');

		await expect(load(event('', fetchFn))).rejects.toMatchObject({ status: 503 });
	});
});
