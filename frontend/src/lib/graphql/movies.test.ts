import { describe, expect, it, vi } from 'vitest';
import {
	fetchGenres,
	fetchMovies,
	fetchAiringMovies,
	fetchMovieDetail,
	deleteMovie
} from './movies';

const state = { page: 2, sort: 'title-asc' as const, genreId: 'g1', status: 'ENDED' as const };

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

describe('fetchMovieDetail', () => {
	it('should send the id and return the movie', async () => {
		const movie = { id: 'm1', title: 'Arrival', credits: [] };
		const fetchFn = vi.fn().mockResolvedValue(Response.json({ data: { movie } }));

		const result = await fetchMovieDetail('m1', fetchFn);

		const sent = JSON.parse(fetchFn.mock.calls[0][1].body);
		expect(sent.variables).toEqual({ id: 'm1' });
		expect(result).toEqual(movie);
	});

	it('should return null when the movie does not exist', async () => {
		const fetchFn = vi.fn().mockResolvedValue(Response.json({ data: { movie: null } }));

		expect(await fetchMovieDetail('missing', fetchFn)).toBeNull();
	});

	it('should throw a GraphQLError when the gateway reports NOT_FOUND', async () => {
		const body = { errors: [{ message: 'nope', extensions: { code: 'NOT_FOUND' } }] };
		const fetchFn = vi.fn().mockResolvedValue(Response.json(body));

		await expect(fetchMovieDetail('missing', fetchFn)).rejects.toMatchObject({ code: 'NOT_FOUND' });
	});
});

describe('deleteMovie', () => {
	it('should send the id and report the movie as deleted', async () => {
		const fetchFn = vi.fn().mockResolvedValue(Response.json({ data: { deleteMovie: 'm1' } }));

		const outcome = await deleteMovie('m1', fetchFn);

		const sent = JSON.parse(fetchFn.mock.calls[0][1].body);
		expect(sent.variables).toEqual({ id: 'm1' });
		expect(outcome).toBe('deleted');
	});

	it('should treat NOT_FOUND as already deleted', async () => {
		const body = { errors: [{ message: 'gone', extensions: { code: 'NOT_FOUND' } }] };
		const fetchFn = vi.fn().mockResolvedValue(Response.json(body));

		expect(await deleteMovie('m1', fetchFn)).toBe('already-gone');
	});

	it('should rethrow other gateway errors', async () => {
		const body = { errors: [{ message: 'down', extensions: { code: 'SERVICE_UNAVAILABLE' } }] };
		const fetchFn = vi.fn().mockResolvedValue(Response.json(body));

		await expect(deleteMovie('m1', fetchFn)).rejects.toMatchObject({ code: 'SERVICE_UNAVAILABLE' });
	});

	it('should rethrow a network failure', async () => {
		const fetchFn = vi.fn().mockRejectedValue(new TypeError('Failed to fetch'));

		await expect(deleteMovie('m1', fetchFn)).rejects.toMatchObject({ code: 'NETWORK_ERROR' });
	});
});
