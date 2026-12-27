import { describe, expect, it } from 'vitest';
import {
	firstRequestVariables,
	gatewayFailingWith,
	gatewayReturning
} from '#lib/tests/gateway.ts';
import { load } from './+page';

const event = (query: string, fetchFn: unknown) =>
	({ fetch: fetchFn, url: new URL(`http://localhost/search${query}`) }) as never;

const found = { movies: [{ id: 'm1', title: 'Arrival', releaseDate: '2016-11-11' }], people: [] };

describe('search page load', () => {
	it('should not call the gateway when there is no query', async () => {
		const fetchFn = gatewayReturning({ search: found });

		const result = await load(event('', fetchFn));

		expect(result).toEqual({ query: '', result: null, loadError: null });
		expect(fetchFn).not.toHaveBeenCalled();
	});

	it('should not call the gateway when the query is too short', async () => {
		const fetchFn = gatewayReturning({ search: found });

		const result = await load(event('?q=a', fetchFn));

		expect(result).toEqual({ query: 'a', result: null, loadError: null });
		expect(fetchFn).not.toHaveBeenCalled();
	});

	it('should treat a whitespace-only query as empty', async () => {
		const fetchFn = gatewayReturning({ search: found });

		await load(event('?q=%20%20%20', fetchFn));

		expect(fetchFn).not.toHaveBeenCalled();
	});

	it('should search with the normalised query and the page limit', async () => {
		const fetchFn = gatewayReturning({ search: found });

		await load(event('?q=%20%20blade%20%20runner%20', fetchFn));

		expect(firstRequestVariables(fetchFn)).toEqual({ query: 'blade runner', limit: 20 });
	});

	it('should return the results', async () => {
		const fetchFn = gatewayReturning({ search: found });

		const result = await load(event('?q=arrival', fetchFn));

		expect(result).toEqual({ query: 'arrival', result: found, loadError: null });
	});

	it('should return the gateway error as data', async () => {
		const fetchFn = gatewayFailingWith('SERVICE_UNAVAILABLE');

		const result = await load(event('?q=arrival', fetchFn));

		expect(result).toMatchObject({
			query: 'arrival',
			result: null,
			loadError: expect.any(String)
		});
	});
});
