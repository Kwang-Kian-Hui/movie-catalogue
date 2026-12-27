import { describe, expect, it, vi } from 'vitest';
import { fetchSearchResults } from './search';

describe('fetchSearchResults', () => {
	it('should send the query and limit and return the result', async () => {
		const search = { movies: [], people: [{ id: 'p1', name: 'Amy Adams' }] };
		const fetchFn = vi.fn().mockResolvedValue(Response.json({ data: { search } }));

		const result = await fetchSearchResults('amy', fetchFn, 7);

		const sent = JSON.parse(fetchFn.mock.calls[0][1].body);
		expect(sent.variables).toEqual({ query: 'amy', limit: 7 });
		expect(result).toEqual(search);
	});

	it('should default the limit to 5', async () => {
		const fetchFn = vi
			.fn()
			.mockResolvedValue(Response.json({ data: { search: { movies: [], people: [] } } }));

		await fetchSearchResults('amy', fetchFn);

		const sent = JSON.parse(fetchFn.mock.calls[0][1].body);
		expect(sent.variables.limit).toBe(5);
	});

	it('should throw a GraphQLError when the gateway reports an error', async () => {
		const body = { errors: [{ message: 'bad', extensions: { code: 'INVALID_INPUT' } }] };
		const fetchFn = vi.fn().mockResolvedValue(Response.json(body));

		await expect(fetchSearchResults('x', fetchFn)).rejects.toMatchObject({ code: 'INVALID_INPUT' });
	});
});
