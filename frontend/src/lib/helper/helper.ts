import type { MovieStatus, MovieCredit } from '#lib/types/movie.ts';

export type PaginationItem = number | 'gap';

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

export const HELPER = {
	buildPaginationItems,
	formatDuration,
	formatReleaseYear,
	formatRoleLabel,
	formatStatusLabel,
	getGroupedCredits,
	getScrollEdges
} as const;
