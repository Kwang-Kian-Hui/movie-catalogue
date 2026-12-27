import type { PageInfo } from './common';

export type MovieStatus = 'COMING_SOON' | 'AIRING' | 'CANCELLED' | 'ENDED';

export interface Genre {
	id: string;
	name: string;
}

export interface MovieSummary {
	id: string;
	title: string;
	status: MovieStatus;
	releaseDate: string | null;
	duration: number | null;
	artUrl: string | null;
	genres: Genre[];
}

export interface MoviePage {
	items: MovieSummary[];
	pageInfo: PageInfo;
}

export type MovieCredit = {
	id: string;
	role: string;
	characterName: string | null;
	person: { id: string; name: string };
};

export type MovieDetail = MovieSummary & {
	description: string | null;
	movieArtId: string | null;
	credits: MovieCredit[];
};

export type MovieInput = {
	title: string;
	description: string | null;
	releaseDate: string;
	duration: number;
	status: string;
	genreIds: string[];
	movieArtId: string | null;
};
