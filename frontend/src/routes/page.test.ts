import { describe, expect, it } from 'vitest';
import { gatewayFailingWith, gatewayReturning, gatewayUnreachable } from '#lib/tests/gateway.ts';
import { load } from './+page';

const pageInfo = { page: 0, size: 10, totalItems: 1, totalPages: 1 };

describe('landing page load', () => {
	it('should return the airing movies', async () => {
		const items = [{ id: 'm1', title: 'Arrival' }];
		const fetchFn = gatewayReturning({ movies: { items, pageInfo } });

		const result = await load({ fetch: fetchFn } as never);

		expect(result).toEqual({ airing: items, loadError: null });
	});

	it('should return an empty list when nothing is airing', async () => {
		const fetchFn = gatewayReturning({ movies: { items: [], pageInfo } });

		const result = await load({ fetch: fetchFn } as never);

		expect(result).toEqual({ airing: [], loadError: null });
	});

	it('should return the gateway error as data instead of failing the page', async () => {
		const fetchFn = gatewayFailingWith('SERVICE_UNAVAILABLE');

		const result = await load({ fetch: fetchFn } as never);

		expect(result).toMatchObject({ airing: [], loadError: expect.any(String) });
	});

	it('should soft-fail when the gateway is unreachable', async () => {
		const result = await load({ fetch: gatewayUnreachable() } as never);

		expect(result).toMatchObject({ airing: [], loadError: expect.any(String) });
	});
});
