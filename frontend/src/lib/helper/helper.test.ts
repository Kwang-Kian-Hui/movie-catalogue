import { describe, expect, it } from 'vitest';
import { ARTWORK_MAX_MB, HELPER } from './helper';
import type { MovieCredit } from '#lib/types/movie.ts';
import type { SearchResult } from '#lib/types/search.ts';
import type { PersonCredit } from '#lib/types/person.ts';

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

describe('HELPER.normalizeSearchQuery', () => {
	it('should trim surrounding whitespace', () => {
		expect(HELPER.normalizeSearchQuery('  arrival ')).toBe('arrival');
	});

	it('should collapse repeated inner whitespace', () => {
		expect(HELPER.normalizeSearchQuery('blade   runner')).toBe('blade runner');
	});

	it('should return an empty string for blank input', () => {
		expect(HELPER.normalizeSearchQuery('   ')).toBe('');
	});
});

describe('HELPER.isSearchable', () => {
	it('should reject an empty query', () => {
		expect(HELPER.isSearchable('')).toBe(false);
	});

	it('should reject a query shorter than the minimum', () => {
		expect(HELPER.isSearchable('a')).toBe(false);
	});

	it('should accept a query at the minimum length', () => {
		expect(HELPER.isSearchable('ab')).toBe(true);
	});
});

describe('HELPER.buildSearchHref', () => {
	it('should encode special characters', () => {
		expect(HELPER.buildSearchHref('a&b c')).toBe('/search?q=a%26b%20c');
	});
});

describe('HELPER.moveActiveIndex', () => {
	it('should return -1 when there are no options', () => {
		expect(HELPER.moveActiveIndex(-1, 1, 0)).toBe(-1);
	});

	it('should select the first option when moving down from nothing', () => {
		expect(HELPER.moveActiveIndex(-1, 1, 3)).toBe(0);
	});

	it('should select the last option when moving up from nothing', () => {
		expect(HELPER.moveActiveIndex(-1, -1, 3)).toBe(2);
	});

	it('should wrap from the last option to the first', () => {
		expect(HELPER.moveActiveIndex(2, 1, 3)).toBe(0);
	});

	it('should wrap from the first option to the last', () => {
		expect(HELPER.moveActiveIndex(0, -1, 3)).toBe(2);
	});
});

describe('HELPER.buildSearchOptions', () => {
	const result: SearchResult = {
		movies: [{ id: 'm1', title: 'Arrival', releaseDate: '2016-11-11' }],
		people: [{ id: 'p1', name: 'Amy Adams' }]
	};

	it('should list movies, then people, then the see-all option', () => {
		const options = HELPER.buildSearchOptions(result, 'ar');

		expect(options.map((option) => option.group)).toEqual(['movies', 'people', 'all']);
	});

	it('should link to the detail pages', () => {
		const options = HELPER.buildSearchOptions(result, 'ar');

		expect(options.map((option) => option.href)).toEqual([
			'/movies/m1',
			'/people/p1',
			'/search?q=ar'
		]);
	});

	it('should give movies the release year as detail', () => {
		const [movie] = HELPER.buildSearchOptions(result, 'ar');

		expect(movie.detail).toBe(HELPER.formatReleaseYear('2016-11-11'));
	});

	it('should still offer see-all when nothing matched', () => {
		const options = HELPER.buildSearchOptions({ movies: [], people: [] }, 'zz');

		expect(options).toHaveLength(1);
		expect(options[0].group).toBe('all');
	});
});

describe('HELPER.sortCreditsNewestFirst', () => {
	function creditFor(movieId: string, releaseDate: string): PersonCredit {
		return {
			role: 'ACTOR',
			characterName: null,
			movie: { id: movieId, title: movieId, releaseDate }
		};
	}

	it('should return an empty list unchanged', () => {
		expect(HELPER.sortCreditsNewestFirst([])).toEqual([]);
	});

	it('should order credits from newest to oldest release date', () => {
		const old = creditFor('old', '1999-03-31');
		const recent = creditFor('recent', '2024-05-01');
		const middle = creditFor('middle', '2010-07-16');

		const sorted = HELPER.sortCreditsNewestFirst([old, recent, middle]);

		expect(sorted.map((credit) => credit.movie.id)).toEqual(['recent', 'middle', 'old']);
	});

	it('should not modify the original array', () => {
		const credits = [creditFor('a', '2000-01-01'), creditFor('b', '2020-01-01')];

		HELPER.sortCreditsNewestFirst(credits);

		expect(credits.map((credit) => credit.movie.id)).toEqual(['a', 'b']);
	});
});

describe('HELPER.validateArtworkFile', () => {
	it('should accept a supported image under the size limit', () => {
		expect(HELPER.validateArtworkFile({ type: 'image/png', size: 1024 })).toBeNull();
	});

	it.each(['image/jpeg', 'image/png', 'image/webp'])('should accept %s', (type) => {
		expect(HELPER.validateArtworkFile({ type, size: 10 })).toBeNull();
	});

	it('should reject an unsupported type', () => {
		expect(HELPER.validateArtworkFile({ type: 'image/gif', size: 10 })).toMatch(
			/JPEG, PNG or WebP/
		);
	});

	it('should reject a file with no type', () => {
		expect(HELPER.validateArtworkFile({ type: '', size: 10 })).not.toBeNull();
	});

	it('should reject an empty file', () => {
		expect(HELPER.validateArtworkFile({ type: 'image/png', size: 0 })).toMatch(/empty/);
	});

	it('should accept a file exactly at the size limit', () => {
		const size = ARTWORK_MAX_MB * 1024 * 1024;

		expect(HELPER.validateArtworkFile({ type: 'image/png', size })).toBeNull();
	});

	it('should reject a file one byte over the size limit', () => {
		const size = ARTWORK_MAX_MB * 1024 * 1024 + 1;

		expect(HELPER.validateArtworkFile({ type: 'image/png', size })).toMatch(/smaller/);
	});
});
