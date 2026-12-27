import { describe, expect, it } from 'vitest';
import {
	PEOPLE_PAGE_SIZE,
	parsePeopleListState,
	toPeopleQueryVariables,
	toPeopleSearchParams
} from './people-list';

describe('parsePeopleListState', () => {
	it('should return defaults for an empty query string', () => {
		expect(parsePeopleListState(new URLSearchParams())).toEqual({ page: 1, role: null });
	});

	it('should read a valid page and role', () => {
		const params = new URLSearchParams('page=3&role=DIRECTOR');

		expect(parsePeopleListState(params)).toEqual({ page: 3, role: 'DIRECTOR' });
	});

	it.each(['abc', '0', '-2', '1.5', ''])('should fall back to page 1 for page=%s', (value) => {
		const params = new URLSearchParams({ page: value });

		expect(parsePeopleListState(params).page).toBe(1);
	});

	it('should ignore an unknown role', () => {
		expect(parsePeopleListState(new URLSearchParams('role=BANANA')).role).toBeNull();
	});
});

describe('toPeopleSearchParams', () => {
	it('should omit default values', () => {
		expect(toPeopleSearchParams({ page: 1, role: null }).toString()).toBe('');
	});

	it('should include a non-default page and role', () => {
		const params = toPeopleSearchParams({ page: 2, role: 'WRITER' });

		expect(params.get('page')).toBe('2');
		expect(params.get('role')).toBe('WRITER');
	});

	it('should round trip through parse', () => {
		const state = { page: 4, role: 'ACTOR' } as const;

		expect(parsePeopleListState(toPeopleSearchParams(state))).toEqual(state);
	});
});

describe('toPeopleQueryVariables', () => {
	it('should convert the 1-based page to a 0-based page', () => {
		expect(toPeopleQueryVariables({ page: 1, role: null })).toEqual({
			page: 0,
			size: PEOPLE_PAGE_SIZE,
			role: null
		});
	});

	it('should pass the role through', () => {
		expect(toPeopleQueryVariables({ page: 3, role: 'ACTOR' })).toMatchObject({
			page: 2,
			role: 'ACTOR'
		});
	});
});
