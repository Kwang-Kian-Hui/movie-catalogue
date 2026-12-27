import { gql } from '#lib/graphql/client.ts';
import { toQueryVariables, type MovieListState } from '#lib/movie-list.ts';
import type { Genre, MoviePage } from '#lib/types.ts';

const GENRES_QUERY = `
	query Genres {
		genres { id name }
	}
`;

const MOVIES_QUERY = `
	query Movies(
		$page: Int!
		$sortField: MovieSortField!
		$sortDirection: SortDirection!
		$genreId: ID
		$status: MovieStatus
	) {
		movies(
			page: $page
			sortField: $sortField
			sortDirection: $sortDirection
			genreId: $genreId
			status: $status
		) {
			items { id title status releaseDate duration artUrl genres { id name } }
			pageInfo { page size totalItems totalPages }
		}
	}
`;

export async function fetchGenres(fetchFn: typeof fetch): Promise<Genre[]> {
	const data = await gql<{ genres: Genre[] }>(GENRES_QUERY, {}, fetchFn);
	return data.genres;
}

export async function fetchMovies(
	state: MovieListState,
	fetchFn: typeof fetch
): Promise<MoviePage> {
	const data = await gql<{ movies: MoviePage }>(MOVIES_QUERY, toQueryVariables(state), fetchFn);
	return data.movies;
}
