import type { MovieSummary } from '#lib/types/movie.ts';

export type SearchMovie = Pick<MovieSummary, 'id' | 'title' | 'releaseDate'>;

export type SearchPerson = { id: string; name: string };

export type SearchResult = {
	movies: SearchMovie[];
	people: SearchPerson[];
};

export type SearchOptionGroup = 'movies' | 'people' | 'all';

export type SearchOption = {
	id: string;
	group: SearchOptionGroup;
	label: string;
	detail: string | null;
	href: string;
};
