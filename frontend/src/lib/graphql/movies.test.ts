import { describe, expect, it, vi } from 'vitest';
import { fetchGenres, fetchMovies, fetchAiringMovies } from './movies';

const state = { page: 2, sort: 'title-asc' as const, genreId: 'g1', status: 'ENDED' as const };

describe('fetchGenres', () => {
	it('should return the genres', async () => {
		const fetchFn = vi
			.fn()
			.mockResolvedValue(Response.json({ data: { genres: [{ id: 'g1', name: 'Drama' }] } }));

		expect(await fetchGenres(fetchFn)).toEqual([{ id: 'g1', name: 'Drama' }]);
	});
});

describe('fetchMovies', () => {
	it('should send the zero based page and mapped sort', async () => {
		const page = { items: [], pageInfo: { page: 1, size: 10, totalItems: 0, totalPages: 0 } };
		const fetchFn = vi.fn().mockResolvedValue(Response.json({ data: { movies: page } }));

		const result = await fetchMovies(state, fetchFn);

		const sent = JSON.parse(fetchFn.mock.calls[0][1].body);
		expect(sent.variables).toEqual({
			page: 1,
			sortField: 'TITLE',
			sortDirection: 'ASC',
			genreId: 'g1',
			status: 'ENDED'
		});
		expect(result).toEqual(page);
	});
});

describe('fetchAiringMovies', () => {
	it('should request the newest airing movies and return the items', async () => {
		const items = [{ id: 'm1', title: 'Arrival' }];
		const page = { items, pageInfo: { page: 0, size: 10, totalItems: 1, totalPages: 1 } };
		const fetchFn = vi.fn().mockResolvedValue(Response.json({ data: { movies: page } }));

		const result = await fetchAiringMovies(fetchFn);

		const sent = JSON.parse(fetchFn.mock.calls[0][1].body);
		expect(sent.variables).toMatchObject({
			page: 0,
			status: 'AIRING',
			sortField: 'RELEASE_DATE',
			sortDirection: 'DESC',
			genreId: null
		});
		expect(result).toEqual(items);
	});
});
