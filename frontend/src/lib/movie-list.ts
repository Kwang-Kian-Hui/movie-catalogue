import type { MovieStatus } from '#lib/types/movie.ts';

export const SORT_OPTIONS = [
	{ id: 'newest', label: 'Newest releases', sortField: 'RELEASE_DATE', sortDirection: 'DESC' },
	{ id: 'oldest', label: 'Oldest releases', sortField: 'RELEASE_DATE', sortDirection: 'ASC' },
	{ id: 'title-asc', label: 'Title A to Z', sortField: 'TITLE', sortDirection: 'ASC' },
	{ id: 'title-desc', label: 'Title Z to A', sortField: 'TITLE', sortDirection: 'DESC' },
	{ id: 'added-desc', label: 'Recently added', sortField: 'CREATED_AT', sortDirection: 'DESC' },
	{ id: 'added-asc', label: 'Oldest added', sortField: 'CREATED_AT', sortDirection: 'ASC' }
] as const;

export type SortId = (typeof SORT_OPTIONS)[number]['id'];

export const DEFAULT_SORT: SortId = 'newest';

export const STATUS_OPTIONS: { value: MovieStatus; label: string }[] = [
	{ value: 'COMING_SOON', label: 'Coming soon' },
	{ value: 'AIRING', label: 'Airing' },
	{ value: 'ENDED', label: 'Ended' },
	{ value: 'CANCELLED', label: 'Cancelled' }
];

export interface MovieListState {
	page: number;
	sort: SortId;
	genreId: string | null;
	status: MovieStatus | null;
}

const SORT_IDS = new Set<string>(SORT_OPTIONS.map((option) => option.id));
const STATUSES = new Set<string>(STATUS_OPTIONS.map((option) => option.value));

export function parseMovieListState(params: URLSearchParams): MovieListState {
	const page = Number(params.get('page'));
	const sort = params.get('sort');
	const status = params.get('status');
	const genre = params.get('genre')?.trim();

	return {
		page: Number.isInteger(page) && page >= 1 ? page : 1,
		sort: sort !== null && SORT_IDS.has(sort) ? (sort as SortId) : DEFAULT_SORT,
		genreId: genre ? genre : null,
		status: status !== null && STATUSES.has(status) ? (status as MovieStatus) : null
	};
}

export function toSearchParams(state: MovieListState): URLSearchParams {
	const params = new URLSearchParams();

	if (state.genreId) params.set('genre', state.genreId);
	if (state.status) params.set('status', state.status);
	if (state.sort !== DEFAULT_SORT) params.set('sort', state.sort);
	if (state.page > 1) params.set('page', String(state.page));

	return params;
}

export function toQueryVariables(state: MovieListState) {
	const option = SORT_OPTIONS.find((candidate) => candidate.id === state.sort) ?? SORT_OPTIONS[0];

	return {
		page: state.page - 1,
		sortField: option.sortField,
		sortDirection: option.sortDirection,
		genreId: state.genreId,
		status: state.status
	};
}
