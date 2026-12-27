import type { MovieStatus } from '#lib/types/movie.ts';

export type PaginationItem = number | 'gap';

const STATUS_LABELS: Record<MovieStatus, string> = {
	COMING_SOON: 'Coming soon',
	AIRING: 'Airing',
	CANCELLED: 'Cancelled',
	ENDED: 'Ended'
};

function formatStatusLabel(status: MovieStatus): string {
	return STATUS_LABELS[status];
}

function formatReleaseYear(date: string | null): string | null {
	const match = date?.match(/^(\d{4})-/);
	return match ? match[1] : null;
}

function formatDuration(minutes: number | null): string | null {
	if (minutes === null || minutes <= 0) return null;

	const hours = Math.floor(minutes / 60);
	const rest = minutes % 60;

	if (hours === 0) return `${rest}m`;
	return rest === 0 ? `${hours}h` : `${hours}h ${rest}m`;
}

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

function getScrollEdges(scrollLeft: number, clientWidth: number, scrollWidth: number) {
	const tolerance = 1;

	return {
		atStart: scrollLeft <= tolerance,
		atEnd: scrollLeft + clientWidth >= scrollWidth - tolerance
	};
}

export const HELPER = {
	formatStatusLabel,
	formatReleaseYear,
	formatDuration,
	buildPaginationItems,
	getScrollEdges,
} as const;
