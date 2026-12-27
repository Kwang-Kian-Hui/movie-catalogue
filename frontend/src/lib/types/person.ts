import type { PageInfo } from '#lib/types/common.ts';
import type { MovieSummary } from '#lib/types/movie.ts';

export type PersonSummary = { id: string; name: string };

export type PersonCredit = {
	role: string;
	characterName: string | null;
	movie: Pick<MovieSummary, 'id' | 'title' | 'releaseDate'>;
};

export type PersonDetail = PersonSummary & {
	description: string | null;
	credits: PersonCredit[];
};

export type PersonPage = {
	items: PersonSummary[];
	pageInfo: PageInfo;
};

export type PersonInput = {
	name: string;
	description: string | null;
};
