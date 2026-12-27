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

export interface PageInfo {
	page: number;
	size: number;
	totalItems: number;
	totalPages: number;
}

export interface MoviePage {
	items: MovieSummary[];
	pageInfo: PageInfo;
}
