import { describe, expect, it } from 'vitest';
import { toSearchParams, type MovieListState } from '#lib/movie-list.ts';
import { gatewayFailingWith, gatewayWith, sentRequests } from '#lib/tests/gateway.ts';
import { load } from './+page';

const genres = [{ id: 'g1', name: 'Sci-Fi' }];
const movies = {
	items: [{ id: 'm1', title: 'Arrival' }],
	pageInfo: { page: 0, size: 12, totalItems: 1, totalPages: 1 }
};

// The movies query has a `page` variable and the genres query has none.
function fakeGateway() {
	return gatewayWith(({ variables }) =>
		'page' in variables ? { data: { movies } } : { data: { genres } }
	);
}

function eventFor(state: MovieListState, fetchFn: unknown) {
	const url = new URL(`http://localhost/movies?${toSearchParams(state)}`);
	return { fetch: fetchFn, url } as never;
}

const baseState: MovieListState = { page: 1, sort: 'newest', genreId: null, status: null };

function moviesRequest(fetchFn: ReturnType<typeof fakeGateway>) {
	return sentRequests(fetchFn).find((request) => 'page' in request.variables);
}

describe('movie listing load', () => {
	it('should return the movies', async () => {
		const result = await load(eventFor(baseState, fakeGateway()));

		expect(result).toMatchObject({ movies });
	});

	it('should pass a known genre to the movies query', async () => {
		const fetchFn = fakeGateway();

		await load(eventFor({ ...baseState, genreId: 'g1' }, fetchFn));

		expect(moviesRequest(fetchFn)?.variables.genreId).toBe('g1');
	});

	it('should drop a genre that is not in the genre list', async () => {
		const fetchFn = fakeGateway();

		await load(eventFor({ ...baseState, genreId: 'unknown-genre' }, fetchFn));

		expect(moviesRequest(fetchFn)?.variables.genreId).toBeNull();
	});

	it('should convert the 1-based page to a 0-based page', async () => {
		const fetchFn = fakeGateway();

		await load(eventFor({ ...baseState, page: 3 }, fetchFn));

		expect(moviesRequest(fetchFn)?.variables.page).toBe(2);
	});

	it('should respond 503 when the gateway fails', async () => {
		const fetchFn = gatewayFailingWith('SERVICE_UNAVAILABLE');

		await expect(load(eventFor(baseState, fetchFn))).rejects.toMatchObject({ status: 503 });
	});
});
