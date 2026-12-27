import { describe, expect, it } from 'vitest';
import { HELPER } from './helper';
import type { MovieCredit } from '#lib/types/movie.ts';

function creditOf(id: string, role: string, personName = 'Person'): MovieCredit {
	return { id, role, characterName: null, person: { id: `p-${id}`, name: personName } };
}

describe('HELPER.buildPaginationItems', () => {
	it('should return nothing when there are no pages', () => {
		expect(HELPER.buildPaginationItems(1, 0)).toEqual([]);
	});

	it('should return a single page', () => {
		expect(HELPER.buildPaginationItems(1, 1)).toEqual([1]);
	});

	it('should list every page when there are few', () => {
		expect(HELPER.buildPaginationItems(3, 5)).toEqual([1, 2, 3, 4, 5]);
	});

	it('should show the number instead of a gap that hides one page', () => {
		expect(HELPER.buildPaginationItems(3, 6)).toEqual([1, 2, 3, 4, 5, 6]);
	});

	it('should collapse the far end when on the first page', () => {
		expect(HELPER.buildPaginationItems(1, 10)).toEqual([1, 2, 'gap', 10]);
	});

	it('should collapse both sides in the middle', () => {
		expect(HELPER.buildPaginationItems(5, 10)).toEqual([1, 'gap', 4, 5, 6, 'gap', 10]);
	});

	it('should collapse the near end when on the last page', () => {
		expect(HELPER.buildPaginationItems(10, 10)).toEqual([1, 'gap', 9, 10]);
	});

	it('should ignore pages beyond the total', () => {
		expect(HELPER.buildPaginationItems(99, 2)).toEqual([1, 2]);
	});
});

describe('HELPER.formatDuration', () => {
	it.each([
		[45, '45m'],
		[60, '1h'],
		[90, '1h 30m'],
		[125, '2h 5m']
	])('should format %i minutes as %s', (minutes, expected) => {
		expect(HELPER.formatDuration(minutes)).toBe(expected);
	});

	it('should return null for missing or non positive durations', () => {
		expect(HELPER.formatDuration(null)).toBeNull();
		expect(HELPER.formatDuration(0)).toBeNull();
		expect(HELPER.formatDuration(-5)).toBeNull();
	});
});

describe('HELPER.formatReleaseYear', () => {
	it('should take the year of an iso date', () => {
		expect(HELPER.formatReleaseYear('2016-11-11')).toBe('2016');
	});

	it('should return null for a missing or malformed date', () => {
		expect(HELPER.formatReleaseYear(null)).toBeNull();
		expect(HELPER.formatReleaseYear('soon')).toBeNull();
	});
});

describe('HELPER.formatRoleLabel', () => {
	it('should capitalise a single word role', () => {
		expect(HELPER.formatRoleLabel('DIRECTOR')).toBe('Director');
	});

	it('should split and capitalise a role with underscores', () => {
		expect(HELPER.formatRoleLabel('EXECUTIVE_PRODUCER')).toBe('Executive Producer');
	});
});

describe('HELPER.formatStatusLabel', () => {
	it('should return a readable label', () => {
		expect(HELPER.formatStatusLabel('COMING_SOON')).toBe('Coming soon');
	});
});

describe('HELPER.getScrollEdges', () => {
	it('should be at the start when not scrolled', () => {
		expect(HELPER.getScrollEdges(0, 300, 900)).toEqual({ atStart: true, atEnd: false });
	});

	it('should be in the middle when scrolled part way', () => {
		expect(HELPER.getScrollEdges(300, 300, 900)).toEqual({ atStart: false, atEnd: false });
	});

	it('should be at the end when fully scrolled', () => {
		expect(HELPER.getScrollEdges(600, 300, 900)).toEqual({ atStart: false, atEnd: true });
	});

	it('should treat a fractional position near the end as the end', () => {
		expect(HELPER.getScrollEdges(599.5, 300, 900).atEnd).toBe(true);
	});

	it('should be at both edges when the content fits', () => {
		expect(HELPER.getScrollEdges(0, 900, 600)).toEqual({ atStart: true, atEnd: true });
	});
});

describe('HELPER.getGroupedCredits', () => {
	it('should return empty groups when there are no credits', () => {
		expect(HELPER.getGroupedCredits([])).toEqual({ cast: [], crew: [] });
	});

	it('should put actors in cast and everyone else in crew', () => {
		const actor = creditOf('1', 'ACTOR');
		const director = creditOf('2', 'DIRECTOR');

		const result = HELPER.getGroupedCredits([actor, director]);

		expect(result.cast).toEqual([actor]);
		expect(result.crew).toEqual([{ role: 'DIRECTOR', members: [director] }]);
	});

	it('should group several people under the same crew role in order', () => {
		const first = creditOf('1', 'WRITER', 'Ann');
		const second = creditOf('2', 'WRITER', 'Bob');

		const result = HELPER.getGroupedCredits([first, second]);

		expect(result.crew).toEqual([{ role: 'WRITER', members: [first, second] }]);
	});

	it('should keep crew roles in first-seen order', () => {
		const result = HELPER.getGroupedCredits([
			creditOf('1', 'PRODUCER'),
			creditOf('2', 'DIRECTOR'),
			creditOf('3', 'PRODUCER')
		]);

		expect(result.crew.map((group) => group.role)).toEqual(['PRODUCER', 'DIRECTOR']);
	});

	it('should have no crew when everyone is cast', () => {
		const result = HELPER.getGroupedCredits([creditOf('1', 'ACTOR'), creditOf('2', 'ACTOR')]);

		expect(result.cast).toHaveLength(2);
		expect(result.crew).toEqual([]);
	});
});
