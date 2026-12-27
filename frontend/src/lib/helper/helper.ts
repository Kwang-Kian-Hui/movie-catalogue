import type { MovieStatus, MovieCredit } from '#lib/types/movie.ts';
import type { PersonCredit } from '#lib/types/person.ts';
import type { SearchOption, SearchResult } from '#lib/types/search.ts';

export type PaginationItem = number | 'gap';
export const SEARCH_MIN_LENGTH = 2;
export const ARTWORK_TYPES = ['image/jpeg', 'image/png', 'image/webp'] as const;
export const ARTWORK_MAX_MB = 5;

const STATUS_LABELS: Record<MovieStatus, string> = {
	COMING_SOON: 'Coming soon',
	AIRING: 'Airing',
	CANCELLED: 'Cancelled',
	ENDED: 'Ended'
};

const CAST_ROLE = 'ACTOR';

function buildPaginationItems(current: number, total: number): PaginationItem[] {
	if (total < 1) return [];

	const pages = [...new Set([1, total, current - 1, current, current + 1])]
		.filter((page) => page >= 1 && page <= total)
		.sort((a, b) => a - b);

	const items: PaginationItem[] = [];

	pages.forEach((page, index) => {
		if (index > 0) {
			const distance = page - pages[index - 1];
			if (distance === 2) items.push(page - 1);
			else if (distance > 2) items.push('gap');
		}
		items.push(page);
	});

	return items;
}

function buildSearchHref(normalizedQuery: string): string {
	return `/search?q=${encodeURIComponent(normalizedQuery)}`;
}

function buildSearchOptions(result: SearchResult, normalizedQuery: string): SearchOption[] {
	const movies: SearchOption[] = result.movies.map((movie) => ({
		id: `movie-${movie.id}`,
		group: 'movies',
		label: movie.title,
		detail: formatReleaseYear(movie.releaseDate),
		href: `/movies/${movie.id}`
	}));

	const people: SearchOption[] = result.people.map((person) => ({
		id: `person-${person.id}`,
		group: 'people',
		label: person.name,
		detail: null,
		href: `/people/${person.id}`
	}));

	const all: SearchOption = {
		id: 'all',
		group: 'all',
		label: `See all results for “${normalizedQuery}”`,
		detail: null,
		href: buildSearchHref(normalizedQuery)
	};

	return [...movies, ...people, all];
}

function formatDuration(minutes: number | null): string | null {
	if (minutes === null || minutes <= 0) return null;

	const hours = Math.floor(minutes / 60);
	const rest = minutes % 60;

	if (hours === 0) return `${rest}m`;
	return rest === 0 ? `${hours}h` : `${hours}h ${rest}m`;
}

function formatReleaseYear(date: string | null): string | null {
	const match = date?.match(/^(\d{4})-/);
	return match ? match[1] : null;
}

function formatRoleLabel(role: string): string {
	return role
		.split('_')
		.map((word) => word.charAt(0) + word.slice(1).toLowerCase())
		.join(' ');
}

function formatStatusLabel(status: MovieStatus): string {
	return STATUS_LABELS[status];
}

function getGroupedCredits(credits: MovieCredit[]) {
	const cast = credits.filter((credit) => credit.role === CAST_ROLE);

	const crewByRole = new Map<string, MovieCredit[]>();
	for (const credit of credits) {
		if (credit.role === CAST_ROLE) continue;

		const members = crewByRole.get(credit.role) ?? [];
		members.push(credit);
		crewByRole.set(credit.role, members);
	}

	const crew = [...crewByRole].map(([role, members]) => ({ role, members }));
	return { cast, crew };
}

function getScrollEdges(scrollLeft: number, clientWidth: number, scrollWidth: number) {
	const tolerance = 1;

	return {
		atStart: scrollLeft <= tolerance,
		atEnd: scrollLeft + clientWidth >= scrollWidth - tolerance
	};
}

function isSearchable(normalizedQuery: string): boolean {
	return normalizedQuery.length >= SEARCH_MIN_LENGTH;
}

function normalizeSearchQuery(raw: string): string {
	return raw.trim().replace(/\s+/g, ' ');
}

function moveActiveIndex(current: number, step: 1 | -1, count: number): number {
	if (count === 0) return -1;
	if (current === -1) return step === 1 ? 0 : count - 1;
	return (current + step + count) % count;
}

function sortCreditsNewestFirst(credits: PersonCredit[]): PersonCredit[] {
	return [...credits].sort((a, b) =>
		(b.movie.releaseDate ?? '').localeCompare(a.movie.releaseDate ?? '')
	);
}

function validateArtworkFile(file: { type: string; size: number }): string | null {
	if (!(ARTWORK_TYPES as readonly string[]).includes(file.type)) {
		return 'Artwork must be a JPEG, PNG or WebP image.';
	}
	if (file.size === 0) {
		return 'The selected file is empty.';
	}
	if (file.size > ARTWORK_MAX_MB * 1024 * 1024) {
		return `Artwork must be ${ARTWORK_MAX_MB} MB or smaller.`;
	}
	return null;
}

export const HELPER = {
	buildPaginationItems,
	buildSearchHref,
	buildSearchOptions,
	formatDuration,
	formatReleaseYear,
	formatRoleLabel,
	formatStatusLabel,
	getGroupedCredits,
	getScrollEdges,
	isSearchable,
	normalizeSearchQuery,
	moveActiveIndex,
	sortCreditsNewestFirst,
	validateArtworkFile
} as const;
