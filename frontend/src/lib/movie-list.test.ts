import { describe, expect, it } from 'vitest';
import { parseMovieListState, toQueryVariables, toSearchParams } from './movie-list';

const parse = (query: string) => parseMovieListState(new URLSearchParams(query));

describe('parseMovieListState', () => {
	it('should use defaults for an empty url', () => {
		expect(parse('')).toEqual({ page: 1, sort: 'newest', genreId: null, status: null });
	});

	it('should read valid values', () => {
		expect(parse('page=3&sort=title-asc&genre=g1&status=ENDED')).toEqual({
			page: 3,
			sort: 'title-asc',
			genreId: 'g1',
			status: 'ENDED'
		});
	});

	it.each(['0', '-2', 'abc', '1.5', ''])('should fall back to page 1 for page=%s', (page) => {
		expect(parse(`page=${page}`).page).toBe(1);
	});

	it('should fall back to the default for an unknown sort', () => {
		expect(parse('sort=random').sort).toBe('newest');
	});

	it('should ignore an unknown status', () => {
		expect(parse('status=DELETED').status).toBeNull();
	});

	it('should ignore a blank genre', () => {
		expect(parse('genre=%20%20').genreId).toBeNull();
	});
});

describe('toSearchParams', () => {
	it('should leave defaults out of the url', () => {
		const state = { page: 1, sort: 'newest' as const, genreId: null, status: null };
		expect(toSearchParams(state).toString()).toBe('');
	});

	it('should include every non default value', () => {
		const state = {
			page: 2,
			sort: 'title-desc' as const,
			genreId: 'g1',
			status: 'AIRING' as const
		};
		expect(toSearchParams(state).toString()).toBe('genre=g1&status=AIRING&sort=title-desc&page=2');
	});

	it('should round trip through parse', () => {
		const state = {
			page: 4,
			sort: 'added-asc' as const,
			genreId: 'g9',
			status: 'COMING_SOON' as const
		};
		expect(parseMovieListState(toSearchParams(state))).toEqual(state);
	});
});

describe('toQueryVariables', () => {
	it('should convert the page to the zero based api page', () => {
		const state = { page: 3, sort: 'newest' as const, genreId: null, status: null };
		expect(toQueryVariables(state).page).toBe(2);
	});

	it('should map the sort id to the api field and direction', () => {
		const state = { page: 1, sort: 'title-desc' as const, genreId: null, status: null };
		const variables = toQueryVariables(state);

		expect(variables.sortField).toBe('TITLE');
		expect(variables.sortDirection).toBe('DESC');
	});

	it('should pass the filters through', () => {
		const state = { page: 1, sort: 'newest' as const, genreId: 'g1', status: 'ENDED' as const };
		const variables = toQueryVariables(state);

		expect(variables.genreId).toBe('g1');
		expect(variables.status).toBe('ENDED');
	});
});
